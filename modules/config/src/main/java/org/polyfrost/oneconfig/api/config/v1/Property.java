/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by the Free Software Foundation, AND
 * under the Additional Terms Applicable to OneConfig, as published by Polyfrost,
 * either version 1.0 of the Additional Terms, or (at your option) any later
 * version.
 *
 *   This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.api.config.v1;

import kotlin.OverloadResolutionByLambdaReturnType;
import kotlin.reflect.KMutableProperty0;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer;
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.Adapter;
import org.polyfrost.oneconfig.utils.v1.MHUtils;
import org.polyfrost.oneconfig.utils.v1.OverwriteMergeable;
import org.polyfrost.oneconfig.utils.v1.WrappingUtils;

import java.io.Serializable;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Class which represents a property in a tree
 * <br>
 * <b>to actually create a property see the {@link Properties} class</b>
 */
// public members are used by mods outside OneConfig
@SuppressWarnings({"unused", "serial"})
public abstract class Property<T> extends Node implements Serializable {
    /**
     * This is the type of the property and is used for casting
     * <br><b>Note that this is not {@code Class<T>} because it holds the unwrapped type of the stored value</b>
     */
    @NotNull
    public transient final Class<?> type;
    protected transient List<@NotNull Predicate<@Nullable T>> callbacks = null;
    private transient Consumer<Display> displayCallback = null;
    private transient List<Consumer<Display>> displayListeners = null;
    private transient Display display = Display.SHOWN;
    private transient List<Supplier<Display>> conditions = null;
    private transient boolean conditionFailed = false;
    private transient List<WeakReference<Property<?>>> dependents = null;
    private transient Object unappliedStored = null;
    private transient Object unappliedFallback = null;

    protected Property(@Nullable String id, @Nullable Object title, @Nullable Object description, @NotNull Class<T> type) {
        super(id, title, description);
        this.type = WrappingUtils.getUnwrapped(type);
    }

    // the option's value type is only known at runtime
    @SuppressWarnings("unchecked")
    public static <T> Property<T> recast(@NotNull Property<?> prop) {
        return (Property<T>) prop;
    }

    /**
     * This is used by the frontend to know if this property is able to be displayed which is controlled by {@link #conditions}
     *
     * @see #addDisplayCondition(Supplier)
     */
    public final boolean canDisplay() {
        return display == Display.SHOWN;
    }

    /**
     * Return the current display state of this property which is controlled by {@link #conditions}
     *
     * @see #addDisplayCondition(Supplier)
     */
    @NotNull
    public final Display getDisplay() {
        return display;
    }

    public void onDisplayChange(Consumer<Display> callback) {
        this.displayCallback = callback;
        if (callback != null && display != Display.SHOWN) callback.accept(display);
    }

    /**
     * Add a listener which is called whenever the display state of this property changes
     * <br>
     * Unlike {@link #onDisplayChange(Consumer)} any amount of listeners can be registered at once
     * <br>
     * Remember to {@link #removeDisplayListener(Consumer) remove} the listener when it is no longer needed
     */
    public final void addDisplayListener(@NotNull Consumer<Display> listener) {
        if (displayListeners == null) displayListeners = new ArrayList<>(2);
        displayListeners.add(listener);
        if (display != Display.SHOWN) listener.accept(display);
    }

    public final boolean removeDisplayListener(@NotNull Consumer<Display> listener) {
        if (displayListeners == null) return false;
        return displayListeners.remove(listener);
    }

    public final Property<T> addDisplayCondition(@NotNull Supplier<Display> condition) {
        if (conditions == null) conditions = new ArrayList<>(3);
        conditions.add(condition);
        revaluateDisplay();
        return this;
    }

    public final Property<T> addDisplayCondition(@NotNull Property<Boolean> condition, boolean hides) {
        // asm: weak ref to avoid a potential memory leak if we are discarded for any reason
        WeakReference<Property<T>> ref = new WeakReference<>(this);
        condition.addCallback(t -> {
            Property<T> self = ref.get();
            if (self == null) return false;
            else self.revaluateDisplay();
            return false;
        });
        if (hides) {
            this.addDisplayCondition(() -> Boolean.FALSE.equals(condition.get()) ? Display.HIDDEN : Display.SHOWN);
        } else {
            this.addDisplayCondition(() -> Boolean.FALSE.equals(condition.get()) ? Display.DISABLED : Display.SHOWN);
        }
        return this;
    }

    @SafeVarargs
    public final Property<T> addDisplayCondition(@NotNull Supplier<Display>... conditions) {
        return addDisplayCondition(Arrays.asList(conditions));
    }

    public final Property<T> addDisplayCondition(@NotNull Collection<Supplier<Display>> conditions) {
        if (this.conditions == null) this.conditions = new ArrayList<>(conditions);
        else {
            this.conditions.addAll(conditions);
        }
        revaluateDisplay();
        return this;
    }

    public void revaluateDisplay() {
        Display d = Display.SHOWN;
        if (conditions != null) {
            for (Supplier<Display> s : conditions) {
                Display out;
                try {
                    out = s.get();
                } catch (Throwable t) {
                    if (!conditionFailed) {
                        conditionFailed = true;
                        LOGGER.error("display condition {} of property {} failed, ignoring it", s, this.getID(), t);
                    }
                    continue;
                }
                if (out == Display.HIDDEN) {
                    d = Display.HIDDEN;
                    break;
                }
                if (out == Display.DISABLED) {
                    d = Display.DISABLED;
                }
            }
        }
        if (d != display) {
            // asm: assign before dispatching so listeners which read canDisplay()/getDisplay() see the new state
            display = d;
            if (displayCallback != null) displayCallback.accept(d);
            if (displayListeners != null) {
                for (Consumer<Display> l : new ArrayList<>(displayListeners)) l.accept(d);
            }
        }
    }

    @ApiStatus.Experimental
    // dependents are tracked by identity
    @SuppressWarnings("ReferenceEquality")
    public final void addDependent(@NotNull Property<?> dependent) {
        if (dependents == null) dependents = new ArrayList<>(2);
        for (WeakReference<Property<?>> ref : dependents) {
            if (ref.get() == dependent) return;
        }
        dependents.add(new WeakReference<>(dependent));
    }

    @ApiStatus.Experimental
    // dependents are tracked by identity
    @SuppressWarnings("ReferenceEquality")
    public final boolean removeDependent(@NotNull Property<?> dependent) {
        return dependents != null && dependents.removeIf(ref -> {
            Property<?> p = ref.get();
            return p == null || p == dependent;
        });
    }

    private void notifyDependents() {
        if (dependents == null) return;
        for (WeakReference<Property<?>> ref : new ArrayList<>(dependents)) {
            Property<?> p = ref.get();
            if (p == null) dependents.remove(ref);
            else p.revaluateDisplay();
        }
    }

    protected final void clearDisplayConditions() {
        conditions = null;
        display = Display.SHOWN;
    }

    /**
     * Add a callback to this property which is called when the value changes
     *
     * @param callback the callback to add
     *                 <br>
     *                 The new value is passed to the callback
     *                 <br>
     *                 Return true if you wish to cancel the setting of the property
     */
    @OverloadResolutionByLambdaReturnType
    public final Property<T> addCallback(@NotNull Predicate<T> callback) {
        if (callbacks == null) callbacks = new ArrayList<>(2);
        callbacks.add(callback);
        return this;
    }

    @SafeVarargs
    @OverloadResolutionByLambdaReturnType
    public final Property<T> addCallback(@NotNull Predicate<T>... callbacks) {
        return addCallback(Arrays.asList(callbacks));
    }

    @OverloadResolutionByLambdaReturnType
    public final Property<T> addCallback(@NotNull Collection<Predicate<T>> callbacks) {
        if (this.callbacks == null) this.callbacks = new ArrayList<>(callbacks);
        else this.callbacks.addAll(callbacks);
        return this;
    }

    public final boolean removeCallback(@NotNull Predicate<T> callback) {
        if (callbacks != null) {
            return callbacks.remove(callback);
        }
        return false;
    }

    @ApiStatus.Experimental
    public final boolean removeCallbackIf(@NotNull Predicate<? super Predicate<T>> filter) {
        return callbacks != null && callbacks.removeIf(filter);
    }

    @ApiStatus.Experimental
    public final boolean removeDisplayConditionIf(@NotNull Predicate<? super Supplier<Display>> filter) {
        if (conditions == null || !conditions.removeIf(filter)) return false;
        revaluateDisplay();
        return true;
    }

    @Override
    // the other node is an option of the same type, so its callbacks fit
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void overwrite(Node with, boolean preserveMissingOptions, boolean skipOverwritten, @Nullable Tree root) {
        if (!(with instanceof Property<?> that)) throw new IllegalArgumentException("Cannot overwrite a property with a non-property");
        if (!Objects.equals(this.getID(), with.getID())) throw new IllegalArgumentException("ID should be the same for overwrite");
        if (skipOverwritten && root == null) {
            throw new IllegalArgumentException("Cannot mark overwritten without a root tree!");
        }
        Node overwritten = null;
        if (root != null) {
            overwritten = root.get("reserved:overwritten");
        }
        if (skipOverwritten && overwritten instanceof Tree && !Objects.equals(((Tree) overwritten).get(with.getID()), null)) {
            return;
        }
        this.addMetadata(that.getMetadata());
        Object in = that.get();
        if (in != null) {
            in = coerceLegacy(in);
            Object current = this.get();
            if (current instanceof OverwriteMergeable mergeable) {
                in = mergeable.mergeOverwrite(in);
            }
            this.setAsReferential(in);
        }
        if (that.conditions != null) this.addDisplayCondition(that.conditions);
        if (that.callbacks != null) addCallback((Collection) that.callbacks);
        if (that.dependents != null) {
            for (WeakReference<Property<?>> ref : that.dependents) {
                Property<?> p = ref.get();
                if (p != null) addDependent(p);
            }
        }
        if (root != null) {
            overwritten = root.getOrPutChild("reserved:overwritten");
            ((Tree) overwritten).put(new Tree(that.getID(), null, null, null));
        }
    }

    // legacy values are coerced to whatever type this property has
    @SuppressWarnings({"unchecked", "rawtypes"})
    private Object coerceLegacy(Object in) {
        if (WrappingUtils.getWrapped(type).isInstance(in)) return in;
        if ((in instanceof String || in instanceof Number) && Enum.class.isAssignableFrom(type)) {
            Object[] constants = (type.isEnum() ? type : type.getSuperclass()).getEnumConstants();
            if (constants == null) return in;
            if (in instanceof Number number) {
                double ordinal = number.doubleValue();
                return ordinal >= 0 && ordinal < constants.length && ordinal == Math.rint(ordinal) ? constants[(int) ordinal] : in;
            }
            Object loose = null;
            for (Object constant : constants) {
                String name = ((Enum<?>) constant).name();
                if (name.equals(in)) return constant;
                if (loose == null && name.equalsIgnoreCase((String) in)) loose = constant;
            }
            return loose != null ? loose : in;
        }
        if (in instanceof Number || in instanceof String) {
            Adapter adapter = ObjectSerializer.INSTANCE.getAdapter(type);
            if (adapter != null) {
                try {
                    Object out = adapter.deserialize(WrappingUtils.richCast(in, adapter.getOutputClass()));
                    if (out != null) return out;
                } catch (RuntimeException e) {
                    LOGGER.debug("failed to coerce legacy value {} for property {}", in, this.getID(), e);
                }
            }
        }
        return in;
    }

    protected final void clearCallbacks() {
        callbacks = null;
    }

    /**
     * Set the value of this property and call all callbacks
     * <br>
     * The value is only set and the callbacks only called if the value differs from the previous value using {@link Objects#equals(Object)}
     */
    public final boolean set(@Nullable T value) {
        if (Objects.equals(this.get(), value)) return false;
        return setReferential(value);
    }

    /**
     * Set the value of this property and call all callbacks
     * <br>
     * Unlike {@link #set(Object)} <b>this will always set the value</b> even if it is the same as the previous value
     * <br>
     * Use this method with caution
     */
    public boolean setReferential(@Nullable T value) {
        boolean cancelled = false;
        if (callbacks != null) {
            T prev = get();
            set0(value);
            for (Predicate<T> p : callbacks) {
                try {
                    if (p.test(value)) {
                        LOGGER.info("property {} set cancelled by {}", this.getID(), p);
                        set0(prev);
                        cancelled = true;
                        break;
                    }
                } catch (Throwable t) {
                    LOGGER.error("failed to call cancellable callback {} on property {}", p, this.getID(), t);
                }
            }
        } else set0(value);
        if (!cancelled) {
            unappliedStored = null;
            unappliedFallback = null;
        }
        notifyDependents();
        return cancelled;
    }

    protected abstract void set0(@Nullable T value);

    @ApiStatus.Internal
    @Nullable
    public final Object getUnappliedStoredValue() {
        if (unappliedStored != null && !Objects.deepEquals(get(), unappliedFallback)) {
            unappliedStored = null;
            unappliedFallback = null;
        }
        return unappliedStored;
    }

    final boolean keepUnappliedStoredValue(@NotNull Node stored) {
        if (!(stored instanceof Property<?> storedProperty) || !isImmutableScalar(type)) return false;
        Object raw = storedProperty.get();
        if (raw == null || !isImmutableScalar(raw.getClass())) return false;
        unappliedStored = raw;
        unappliedFallback = get();
        return true;
    }

    private static boolean isImmutableScalar(Class<?> c) {
        return c.isEnum() || c.isPrimitive() || c == String.class || c == Boolean.class || c == Character.class
                || c == Byte.class || c == Short.class || c == Integer.class || c == Long.class || c == Float.class || c == Double.class;
    }

    @Override
    public final String toString() {
        return getID() + ": " + get();
    }

    @Nullable
    public abstract T get();

    /**
     * Get the value of this property cast to the specified type
     * <br>
     * This method is unsafe and will throw a {@link ClassCastException} if the value is not of the correct type
     */
    // callers name the type they know the property holds
    @SuppressWarnings({"unchecked", "TypeParameterUnusedInFormals"})
    public final <V> V getAs() {
        return (V) get();
    }

    /**
     * Set the value of this property and call all callbacks
     * <br>
     * This method is unsafe and will throw a {@link ClassCastException} if the value is not of the correct type
     */
    // richCast converts the value to this property's type
    @SuppressWarnings("unchecked")
    public final <V> boolean setAs(V value) {
        return set((T) WrappingUtils.richCast(value, type));
    }

    /**
     * Set the value of this property and call all callbacks
     * <br>
     * Unlike {@link #setAs(Object)} <b>this will always set the value</b> even if it is the same as the previous value
     * <br>
     * Use this method with caution
     */
    // richCast converts the value to this property's type
    @SuppressWarnings("unchecked")
    public final <V> boolean setAsReferential(V value) {
        return setReferential((T) WrappingUtils.richCast(value, type));
    }

    // richCast converts the value to this property's type
    @SuppressWarnings("unchecked")
    public final <V> void setAsSilently(V value) {
        set0((T) WrappingUtils.richCast(value, type));
    }

    /**
     * Deep equals for a property meaning it checks {@link #equals(Object)} and the value of this property against the given obj
     * <br>
     * In pretty much every case you should use {@link #equals(Object)} instead
     * <br>
     * This is used for testing
     * <br>
     * Note that primitive arrays are not checked
     */
    @Override
    public boolean deepEquals(Object obj) {
        if (!equals(obj)) return false;
        if (!this.isArray() || this.isPrimitive()) return false;
        Property<?> that = (Property<?>) obj;
        return Arrays.equals((Object[]) this.get(), (Object[]) that.get());
    }

    @Override
    public final boolean equals(Object obj) {
        if (obj == null) return false;
        if (obj == this) return true;
        if (!(obj instanceof Property<?> that)) return false;
        if (this.type != WrappingUtils.getUnwrapped(that.type)) return false;
        return Objects.equals(this.getID(), that.getID()) && Objects.equals(this.get(), that.get());
    }

    /**
     * Returns whether the value is a primitive or a primitive array.
     */
    public final boolean isPrimitive() {
        return type.isPrimitive() || (type.isArray() && type.getComponentType().isPrimitive());
    }

    public final boolean isArray() {
        return type.isArray();
    }

    public enum Display {
        SHOWN,
        DISABLED,
        HIDDEN
    }

    // classes are package-private so that NO internal implementation details are leaked to the user
    // they can only see the Property<T> type
    static final class Simple<T> extends Property<T> {
        private T value;

        // getClass() drops the type argument
        @SuppressWarnings("unchecked")
        Simple(@Nullable String id, @Nullable Object title, @Nullable Object description, @Nullable T value, @Nullable Class<T> type) {
            super(id, title, description, type == null ? (Class<T>) Objects.requireNonNull(value).getClass() : type);
            this.value = value;
        }

        @Override
        protected void set0(@Nullable T value) {
            this.value = value;
        }

        @Override
        public @Nullable T get() {
            return value;
        }
    }

    static final class Functional<T> extends Property<T> {
        private final Consumer<T> setter;
        private final Supplier<T> getter;

        // getClass() drops the type argument
        @SuppressWarnings("unchecked")
        Functional(@Nullable String id, @Nullable Object title, @Nullable Object description, @NotNull Consumer<T> setter, @NotNull Supplier<T> getter, @Nullable Class<T> type) {
            super(id, title, description, type == null ? (Class<T>) getter.get().getClass() : type);
            this.setter = setter;
            this.getter = getter;
        }

        @Override
        protected void set0(@Nullable T value) {
            setter.accept(value);
        }

        @Override
        public @Nullable T get() {
            return getter.get();
        }
    }

    // the field's declared type is T, which Field.getType() can't say
    @SuppressWarnings("unchecked")
    static final class Field<T> extends Property<T> {
        private final java.lang.reflect.Field field;
        private final Object owner;
        private final boolean complex;

        Field(@Nullable String title, @Nullable String description, @NotNull java.lang.reflect.Field field, @Nullable Object owner) {
            super(field.getName(), title, description, (Class<T>) field.getType());
            this.field = field;
            this.owner = owner;
            MHUtils.setAccessible(field);
            this.complex = !WrappingUtils.isSimpleClass(type);
        }

        @Override
        public void set0(@Nullable T value) {
            try {
                T it = get();
                if (it instanceof OverwriteMergeable && value != null) {
                    field.set(owner, ((OverwriteMergeable) it).mergeOverwrite(value));
                    return;
                }
                if (it != null && complex && !ObjectSerializer.isImmutable(it.getClass())) {
                    try {
                        ObjectSerializer.overwrite(it, value);
                    } catch (Throwable ignored) {
                        field.set(owner, value);
                    }
                } else field.set(owner, value);
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }

        @Override
        public @Nullable T get() {
            try {
                return (T) field.get(owner);
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }
    }

    @Deprecated
    // OneConfig still creates it for mods that call ktProperty
    @SuppressWarnings("DeprecatedIsStillUsed")
    public static final class KtProperty<T> extends Property<T> {
        private final KMutableProperty0<T> ref;

        public KtProperty(@Nullable String title, @Nullable String description, @NotNull KMutableProperty0<T> ref, Class<T> type) {
            super(ref.getName(), title, description, type);
            this.ref = ref;
        }

        @Override
        public @Nullable T get() {
            return ref.get();
        }

        @Override
        protected void set0(@Nullable T value) {
            ref.set(value);
        }
    }

    static final class Dummy extends Property<Void> {
        private static final AtomicInteger r = new AtomicInteger(0);

        Dummy(@Nullable String id, @Nullable String title, @Nullable String description) {
            super(id == null ? "dummy$" + r.incrementAndGet() : id, title, description, void.class);
        }

        @Override
        @Deprecated
        // a dummy has no value, so these stay plain overrides
        @SuppressWarnings("InlineMeSuggester")
        public @Nullable Void get() {
            return null;
        }

        @Override
        @Deprecated
        // a dummy has no value, so these stay plain overrides
        @SuppressWarnings("InlineMeSuggester")
        public boolean setReferential(@Nullable Void value) {
            return false;
        }

        @Override
        protected void set0(@Nullable Void value) {
        }
    }
}
