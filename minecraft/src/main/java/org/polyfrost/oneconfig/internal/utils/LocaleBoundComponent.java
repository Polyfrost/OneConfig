package org.polyfrost.oneconfig.internal.utils;

//? if > 1.8.9 {
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.apache.logging.log4j.LogManager;

public final class LocaleBoundComponent implements Component {
    private final Supplier<?> locale;
    private final Supplier<Component> build;
    private Object builtFor;
    private Component built;

    public LocaleBoundComponent(Supplier<?> locale, Supplier<Component> build) {
        this.locale = locale;
        this.build = build;
        this.builtFor = locale.get();
        this.built = build.get();
    }

    private synchronized Component current() {
        Object key = locale.get();
        if (!Objects.equals(key, builtFor)) {
            builtFor = key;
            try {
                built = build.get();
            } catch (RuntimeException e) {
                LogManager.getLogger("OneConfig/Chat").warn("Failed to re-render a chat message for locale {}", key, e);
            }
        }
        return built;
    }

    @Override
    public Style getStyle() {
        return current().getStyle();
    }

    @Override
    public ComponentContents getContents() {
        return current().getContents();
    }

    @Override
    public List<Component> getSiblings() {
        return current().getSiblings();
    }

    @Override
    public FormattedCharSequence getVisualOrderText() {
        return current().getVisualOrderText();
    }

    //? if < 1.21.4 {
    /*@Override
    public net.kyori.adventure.text.Component asComponent() {
        return current().asComponent();
    }
    *///?}

    @Override
    public boolean equals(Object obj) {
        return obj == this || current().equals(obj instanceof LocaleBoundComponent other ? other.current() : obj);
    }

    @Override
    public int hashCode() {
        return current().hashCode();
    }

    @Override
    public String toString() {
        return current().toString();
    }
}
//?}
