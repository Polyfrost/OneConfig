package org.polyfrost.oneconfig.internal.compat

//? if yacl_compat {
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree

class YACLCompatTest {

    @AfterEach
    fun forgetMod() {
        CompatLoader.nativeLoadedConfigs.remove(MOD_ID)
    }

    @Test
    fun aNewerScreenTakesOverValuesAndSaving() {
        val first = FakeYacl("Settings")
        val second = FakeYacl("Settings")
        open(first)
        open(second)

        second.option.requestSet(true)
        assertEquals(true, enabled().get())

        enabled().setAsReferential(false)
        checkNotNull(tree().getMetadata<Runnable>("custom_save")).run()
        assertEquals(false, second.option.pendingValue())
        assertEquals(listOf(0, 1), listOf(first.saves, second.saves))
    }

    @Test
    fun anotherScreenOfTheModIsLeftAlone() {
        val settings = FakeYacl("Settings")
        open(settings)
        open(FakeYacl("Waypoint").apply { option.requestSet(true) })

        assertEquals(false, enabled().get())
    }

    @Test
    fun aReplacedModIsExtractedAgain() {
        open(FakeYacl("Settings"))
        val old = tree()
        forgetMod()
        open(FakeYacl("Settings"))

        assertEquals(false, old === tree())
    }

    private fun open(yacl: FakeYacl) = CompatLoader.withForcedModId(MOD_ID) { YACLCompat.parseYACL(yacl) }

    private fun tree(): Tree = checkNotNull(ConfigManager.active().get(MOD_ID))

    @Suppress("UNCHECKED_CAST") // the fake option holds a boolean
    private fun enabled() = tree().map.values.single { it is Property<*> } as Property<Boolean>

    /**
     * Has the methods that OneConfig calls by name on YACL's own classes.
     */
    class FakeYacl(private val title: String) {
        val option = FakeOption()
        var saves = 0

        fun title() = title
        fun categories() = listOf(FakeCategory(option))
        fun saveFunction() = Runnable { saves++ }
    }

    class FakeCategory(private val option: FakeOption) {
        fun name() = "General"
        fun groups() = listOf(FakeGroup(option))
    }

    class FakeGroup(private val option: FakeOption) {
        fun name() = ""
        fun isRoot() = true
        fun options() = listOf(option)
    }

    class FakeOption {
        private var value = false

        fun name() = "Enabled"
        fun pendingValue() = value
        fun requestSet(value: Boolean) {
            this.value = value
        }
        fun applyValue() = true
    }

    private companion object {
        const val MOD_ID = "fabricloader"
    }
}
//?}
