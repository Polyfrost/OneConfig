package org.polyfrost.oneconfig.api.ui.v1

@ExperimentalOneConfigUiApi
public class OneConfigScreenOptions private constructor(
    public val sidebar: Boolean,
    public val branding: Boolean,
    public val ambience: Boolean,
    public val minecraftTheme: Boolean,
) {
    public class Builder internal constructor() {
        private var sidebar = true
        private var branding = true
        private var ambience = true
        private var minecraftTheme = false

        public fun sidebar(sidebar: Boolean): Builder = apply { this.sidebar = sidebar }

        public fun branding(branding: Boolean): Builder = apply { this.branding = branding }

        public fun ambience(ambience: Boolean): Builder = apply { this.ambience = ambience }

        public fun minecraftTheme(minecraftTheme: Boolean): Builder = apply { this.minecraftTheme = minecraftTheme }

        public fun build(): OneConfigScreenOptions = OneConfigScreenOptions(sidebar, branding, ambience, minecraftTheme)
    }

    public companion object {
        @JvmField
        public val FULL: OneConfigScreenOptions = builder().build()

        @JvmField
        public val MINIMAL: OneConfigScreenOptions =
            builder().sidebar(false).branding(false).ambience(false).minecraftTheme(true).build()

        @JvmStatic
        public fun builder(): Builder = Builder()
    }
}
