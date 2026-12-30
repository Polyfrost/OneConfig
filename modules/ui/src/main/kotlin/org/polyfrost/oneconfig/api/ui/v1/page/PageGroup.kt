package org.polyfrost.oneconfig.api.ui.v1.page

import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi

@ExperimentalOneConfigUiApi
public class PageGroup internal constructor(public val id: String, public val title: PageText, public val order: Int) {
    override fun equals(other: Any?): Boolean = this === other || (other is PageGroup && other.id == id)

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "PageGroup(id=$id, order=$order)"

    public companion object {
        @JvmField
        public val MODS_AND_OPTIONS: PageGroup =
            PageGroup("oneconfig:mods_and_options", PageText.translatable("oneconfig.pagegroup.mods_and_options", "Mods & Options"), 100)

        @JvmField
        public val PERSONALIZATION: PageGroup =
            PageGroup("oneconfig:personalization", PageText.translatable("oneconfig.pagegroup.personalization", "Personalization"), 200)

        @JvmField
        public val ONECONFIG: PageGroup =
            PageGroup("oneconfig:oneconfig", PageText.translatable("oneconfig.pagegroup.oneconfig", "OneConfig"), 300)

        /**
         * Pages of Settings, which the cog at the bottom of the sidebar opens
         *
         * They are listed under "Extras" unless they have an [OneConfigPage.order] above 0. Searching in Settings covers
         * OneConfig's and OneClient's options, and shows what it found in place of the open page
         */
        @JvmField
        public val SETTINGS: PageGroup =
            PageGroup("oneconfig:settings", PageText.translatable("oneconfig.pagegroup.settings", "Settings"), 400)

        /** The first page of this group opens from the player head at the bottom of the sidebar */
        @JvmField
        public val ACCOUNT: PageGroup =
            PageGroup("oneconfig:account", PageText.translatable("oneconfig.pagegroup.account", "Account"), 500)

        @JvmStatic
        public fun create(id: String, title: PageText, order: Int): PageGroup {
            OneConfigPages.requireNamespacedId(id)
            return PageGroup(id, title, order)
        }
    }
}
