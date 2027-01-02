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
 *   You should have received annotation copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received annotation copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.api.config.v1.collect.impl

import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.Node.strv
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.SliderBounds
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.ValueFormatter
import org.polyfrost.oneconfig.api.config.v1.annotations.Accordion
import org.polyfrost.oneconfig.api.config.v1.annotations.Button
import org.polyfrost.oneconfig.api.config.v1.annotations.Color
import org.polyfrost.oneconfig.api.config.v1.annotations.ColorList
import org.polyfrost.oneconfig.api.config.v1.annotations.DependsOn
import org.polyfrost.oneconfig.api.config.v1.annotations.EffectList
import org.polyfrost.oneconfig.api.config.v1.annotations.Include
import org.polyfrost.oneconfig.api.config.v1.annotations.ItemList
import org.polyfrost.oneconfig.api.config.v1.annotations.MasterToggle
import org.polyfrost.oneconfig.api.config.v1.annotations.Option
import org.polyfrost.oneconfig.api.config.v1.annotations.PreviousNames
import org.polyfrost.oneconfig.api.config.v1.annotations.Primary
import org.polyfrost.oneconfig.api.config.v1.annotations.RangeNumber
import org.polyfrost.oneconfig.api.config.v1.annotations.RangeNumberList
import org.polyfrost.oneconfig.api.config.v1.annotations.RangeSlider
import org.polyfrost.oneconfig.api.config.v1.annotations.RangeSliderList
import org.polyfrost.oneconfig.api.config.v1.annotations.Slider
import org.polyfrost.oneconfig.api.config.v1.annotations.SliderList
import org.polyfrost.oneconfig.api.config.v1.annotations.Submenu
import org.polyfrost.oneconfig.api.config.v1.annotations.Text
import org.polyfrost.oneconfig.api.config.v1.annotations.TranslatedDefault
import org.polyfrost.oneconfig.utils.v1.MHUtils
import org.polyfrost.oneconfig.utils.v1.MHUtils.setAccessible
import java.lang.reflect.Array
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.util.ArrayDeque
import java.util.Deque
import kotlin.Unit

/**
 * Collects properties from an object using reflection and from its inner classes
 *
 * Ignores fields without an annotation with the [Option] annotation
 */
public open class OneConfigCollector : ReflectiveCollector(4) {

    override fun collect(src: Any): Tree? {
        if (src !is Config) return null
        val tree = super.collect(src) ?: return null
        wireConditions(tree, ArrayDeque<Tree>())
        return tree
    }

    /**
     * Resolves each option's conditions against its own tree, then every enclosing tree up to the root
     */
    private fun wireConditions(tree: Tree, enclosing: Deque<Tree>) {
        enclosing.push(tree)
        tree.onAll { _, node ->
            if (node is Tree) {
                wireConditions(node, enclosing)
            } else if (node is Property<*>) {
                val conditions = node.consumeMetadata<kotlin.Array<String>>("conditions") ?: return@onAll
                for (cond in conditions) {
                    var condition: Property<*>? = null
                    for (scope in enclosing) {
                        condition = scope.getProp(cond)
                        if (condition == null && cond.indexOf('.') >= 0) condition = scope.getProp(*cond.split('.').toTypedArray())
                        if (condition != null) break
                    }
                    requireNotNull(condition) { "Property " + node.id + " is dependant on property " + cond + ", but that property does not exist" }
                    require(condition.type === Boolean::class.java) { "Property " + node.id + " is dependant on property " + cond + ", but it is not a boolean property" }
                    node.addDisplayCondition(Property.recast<Boolean>(condition), false)
                }
            }
        }
        enclosing.pop()
    }

    override fun handleField(f: Field, src: Any, tree: Tree) {
        require(!f.isAnnotationPresent(Primary::class.java) || hasOptionAnnotation(f)) { "@Primary field '${f.name}' needs an option annotation such as @Switch" }
        if (f.isAnnotationPresent(MasterToggle::class.java)) {
            val fieldType = f.type
            require(fieldType === Boolean::class.java || fieldType === Boolean::class.javaObjectType) { "@MasterToggle field '${f.name}' must be a boolean, but was ${fieldType.typeName}." }
            val p = Properties.field<Any?>(null, null, f, src)
            p.addMetadata("hidden", true)
            p.addMetadata("masterToggle", true)
            tree.put(p)
            return
        }
        for (a in f.declaredAnnotations) {
            if (collectOption(tree, a, f, src)) break
        }
    }

    // returns whether the annotation made the field an option, as a field only becomes one
    private fun collectOption(tree: Tree, a: Annotation, f: Field, src: Any): Boolean {
        val type = a.annotationClass.java
        if (type === Include::class.java) {
            val p = Properties.field<Any?>(null, null, f, src)
            p.addMetadata("hidden", true)
            tree.put(p)
            return false
        }
        if (type === Accordion::class.java) {
            val t = Tree.tree(f.name)
            try {
                t.addMetadata(MHUtils.getAnnotationValues(a).getOrThrow())
                handle(t, f.setAccessible().get(src) ?: MHUtils.instantiate(f.type, true).getOrThrow(), maxDepth)
            } catch (e: Throwable) {
                throw IllegalStateException("Failed to collect accordion-type field " + f.name, e)
            }
            requireSinglePrimary(t)
            tree.put(t)
            return false
        }
        val opt = type.getDeclaredAnnotation(Option::class.java) ?: return false
        try {
            val p = Properties.field<Any?>(null, null, f, src)
            handleMetadata(tree, p, a, opt, f)
            if (f.isAnnotationPresent(Primary::class.java)) p.addMetadata("primary", true)
            tree.put(p)
        } catch (e: Throwable) {
            throw IllegalStateException("Failed to create setter for field " + f.name + "; ensure it is not static final", e)
        }
        return true
    }

    override fun handleMethod(m: Method, src: Any, tree: Tree) {
        val b = m.getDeclaredAnnotation(Button::class.java)
        val primary = m.isAnnotationPresent(Primary::class.java)
        if (b == null) {
            require(!primary) { "@Primary method '${m.name}' needs @Button" }
            return
        }
        require(m.parameterCount == 0) { "Button method " + m.name + " must have no parameters" }
        val p = Properties.dummy(m.name, b.title, b.description)
        val mh = MHUtils.getMethodHandle(m, src).getOrThrow()
        val methodString = m.toString()
        p.addMetadata("runnable", Runnable {
            try {
                mh.invokeExact()
            } catch (e: Throwable) {
                LOGGER.error("Failed to invoke method for button {}", methodString, e)
            }
        })
        p.addMetadata("visualizer", b.annotationClass.java.getDeclaredAnnotation(Option::class.java).display.java)
        p.addMetadata("text", strv(b.text))
        p.addMetadata("icon", strv(b.icon))
        p.addMetadata("category", b.category)
        p.addMetadata("subcategory", b.subcategory)
        if (primary) p.addMetadata("primary", true)
        tree.put(p)
    }

    override fun handleInnerClass(c: Class<*>, src: Any, depth: Int, tree: Tree) {
        val a = c.getDeclaredAnnotation(Accordion::class.java)
        val s = c.getDeclaredAnnotation(Submenu::class.java)
        if (a == null && s == null) return
        require(a == null || s == null) { "${c.name} cannot be both an @Accordion and a @Submenu" }
        val t = Tree.tree(c.simpleName)
        try {
            t.addMetadata(MHUtils.getAnnotationValues(if (a != null) a else s).getOrThrow())
            if (s != null) t.addMetadata("submenu", true)
            handle(t, MHUtils.instantiate(c, false).getOrThrow(), if (s != null) depth else maxDepth)
        } catch (e: Exception) {
            throw IllegalStateException(e)
        }
        requireSinglePrimary(t)
        tree.put(t)
    }

    private fun hasOptionAnnotation(f: Field): Boolean {
        for (a in f.declaredAnnotations) {
            if (a.annotationClass.java.isAnnotationPresent(Option::class.java)) return true
        }
        return false
    }

    private fun requireSinglePrimary(tree: Tree) {
        val primaries = tree.map.values.stream()
                .filter { n -> n is Property<*> && n.getMetadata<Any>("primary") != null }
                .count()
        require(primaries <= 1) { "'${tree.id}' has $primaries @Primary options but only one is allowed" }
    }

    protected open fun handleMetadata(tree: Tree, property: Property<*>, annotation: Annotation, option: Option, field: Field) {
        property.addMetadata("visualizer", option.display.java)
        val metadata = MHUtils.getAnnotationValues(annotation).getOrNull()
        if (metadata != null) {
            val tempData = HashMap<String, Any>(metadata)

            metadata.forEach { key, value ->
                val translationKey = key + "Translation"
                if (metadata.containsKey(translationKey) && metadata[translationKey] is Boolean && (metadata[translationKey] as Boolean) == true) {
                    tempData[key + "Key"] = value
                } else if (isIsDefaultTranslation(annotation, key, value)) {
                    tempData[key + "Key"] = value
                }
            }

            val formatter = tempData.remove("formatter")
            if (formatter is Class<*> && formatter !== ValueFormatter::class.java) {
                tempData["formatter"] = MHUtils.instantiate(formatter, false).getOrThrow()
            }
            val bounds = tempData.remove("bounds")
            if (bounds is Class<*> && bounds !== SliderBounds::class.java) {
                tempData["bounds"] = MHUtils.instantiate(bounds, false).getOrThrow()
            }

            property.addMetadata(tempData)
        }
        val dependsOn = field.getDeclaredAnnotation(DependsOn::class.java)
        if (dependsOn != null) property.addMetadata("conditions", dependsOn.value)

        when (annotation) {
            is Slider -> {
                val range = annotation.max - annotation.min
                require(stepFits(annotation.step, range)) { "@Slider field '${field.name}' has step (${annotation.step}) larger than its range (${annotation.min} to ${annotation.max}, range=$range). The slider will not function correctly." }
            }
            is RangeSlider -> {
                val range = annotation.max - annotation.min
                require(stepFits(annotation.step, range)) { "@RangeSlider field '${field.name}' has step (${annotation.step}) larger than its range (${annotation.min} to ${annotation.max}, range=$range). The slider will not function correctly." }
                validateRangeField(field, property, "@RangeSlider")
            }
            is RangeNumber -> validateRangeField(field, property, "@RangeNumber")
            is SliderList -> {
                val range = annotation.max - annotation.min
                require(stepFits(annotation.step, range)) { "@SliderList field '${field.name}' has step (${annotation.step}) larger than its range (${annotation.min} to ${annotation.max}, range=$range). The sliders will not function correctly." }
            }
            is RangeSliderList -> {
                val range = annotation.max - annotation.min
                require(stepFits(annotation.step, range)) { "@RangeSliderList field '${field.name}' has step (${annotation.step}) larger than its range (${annotation.min} to ${annotation.max}, range=$range). The sliders will not function correctly." }
                validateRangeListField(field, property, "@RangeSliderList")
            }
            is RangeNumberList -> validateRangeListField(field, property, "@RangeNumberList")
            is Color -> {
                if (!annotation.alpha) property.addMetadata("noAlpha", Unit)
                if (annotation.gradient) property.addMetadata("gradient", Unit)
            }
            is ColorList -> {
                if (!annotation.alpha) property.addMetadata("noAlpha", Unit)
            }
            is Text -> {
                require(annotation.secureShowLast >= 0) { "@Text field '${field.name}' has a negative secureShowLast value (${annotation.secureShowLast})." }
            }
            is ItemList -> validateIdListField(field, "@ItemList", annotation.maxEntries)
            is EffectList -> validateIdListField(field, "@EffectList", annotation.maxEntries)
            else -> {}
        }

        val previousName = field.getDeclaredAnnotation(PreviousNames::class.java)
        if (previousName != null) {
            val names = previousName.value
            val len = names.size
            val map = tree.getOrPutMetadata("migrationMap") { HashMap<String, String>(len) }
            property.id?.let { id -> names.forEach { map[it] = id } }
        }
    }

    // NaN bounds pass, as a SliderBounds provider can fill them in later
    private fun stepFits(step: Float, range: Float): Boolean = !(step > 0f && step > range)

    /**
     * A single range needs exactly a start and end, anything else shows min to max and the first write resizes it
     */
    private fun validateRangeField(field: Field, property: Property<*>, annotationName: String) {
        val size = rangeFieldSize(field, property, annotationName)
        require(size < 0 || size == 2) { "$annotationName field '${field.name}' holds $size values but needs exactly a start and an end." }
    }

    private fun validateRangeListField(field: Field, property: Property<*>, annotationName: String) {
        val size = rangeFieldSize(field, property, annotationName)
        require(size < 0 || size % 2 == 0) { "$annotationName field '${field.name}' holds $size values but needs a start and end for every range, so an even count." }
    }

    /**
     * The number of values a range field holds or -1 while it is null
     */
    private fun rangeFieldSize(field: Field, property: Property<*>, annotationName: String): Int {
        val value = property.get() ?: return -1
        if (value.javaClass.isArray) return Array.getLength(value)
        if (value is Collection<*>) return value.size
        throw IllegalArgumentException("$annotationName field '${field.name}' must be a numeric array or List, but was ${field.genericType.typeName}.")
    }

    private fun validateIdListField(field: Field, annotation: String, maxEntries: Int) {
        val type = field.type
        val stringArray = type.isArray && type.componentType === String::class.java
        val stringList = List::class.java.isAssignableFrom(type) && hasStringListElements(field.genericType)
        require(stringArray || stringList) { "$annotation field '${field.name}' must be a String[] or List<String>, but was ${field.genericType.typeName}." }
        require(maxEntries >= 0) { "$annotation field '${field.name}' has a negative maxEntries value ($maxEntries)." }
    }

    private fun hasStringListElements(type: Type): Boolean {
        if (type !is ParameterizedType) return false
        val arguments = type.actualTypeArguments
        return arguments.size == 1 && arguments[0] === String::class.java
    }

    private fun isIsDefaultTranslation(annotation: Annotation, key: String, value: Any): Boolean {
        try {
            val method = annotation.annotationClass.java.getMethod(key)
            if (method.isAnnotationPresent(TranslatedDefault::class.java)) {
                val translated = method.getAnnotation(TranslatedDefault::class.java)
                if (translated != null) {
                    return translated.value == value
                }
            }
        } catch (e: NoSuchMethodException) {
            LOGGER.debug("No annotation method {} on {}", key, annotation.annotationClass.java, e)
        }
        return false
    }
}
