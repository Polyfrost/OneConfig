package org.polyfrost.oneconfig.internal.compat

//? if yacl_compat {
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.backend.Backend
import java.util.function.BiConsumer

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

    @Test
    fun aChangedCyclingOptionReportsItsIndex() {
        val yacl = FakeYacl("Zoom", CyclingOption(4, listOf(1, 2, 4)))
        open(yacl)
        val reported = ArrayList<Any?>()
        option<Any>().addCallback {
            reported.add(it)
            false
        }

        yacl.option.requestSet(1)
        assertEquals(listOf<Any?>(0), reported)
    }

    @Test
    fun valuesAButtonSetsAreApplied() {
        val option = BoundOption(false)
        val edited = BoundOption(false).apply { requestSet(true) }
        open(FakeYacl("Settings", option, edited, PresetButton { option.requestSet(true) }))
        val button = tree().map.values.single { it.getMetadata<Runnable>("runnable") != null }

        checkNotNull(button.getMetadata<Runnable>("runnable")).run()
        assertEquals(true, option.saved)
        assertEquals(false, edited.saved)
        assertEquals(true, tree().getMetadata<Boolean>(Backend.CUSTOM_SAVE_DIRTY_METADATA))
    }

    private fun open(yacl: FakeYacl) = CompatLoader.withForcedModId(MOD_ID) { YACLCompat.parseYACL(yacl) }

    private fun tree(): Tree = checkNotNull(ConfigManager.active().get(MOD_ID))

    private fun enabled() = option<Boolean>()

    @Suppress("UNCHECKED_CAST") // each test knows what its fake option holds
    private fun <T> option() = tree().map.values.single { it is Property<*> } as Property<T>

    /**
     * Has the methods that OneConfig calls by name on YACL's own classes.
     */
    class FakeYacl(private val title: String, val option: FakeOption = FakeOption(false), private vararg val others: Named) {
        var saves = 0

        fun title() = title
        fun categories() = listOf(FakeCategory(listOf(option, *others)))
        fun saveFunction() = Runnable { saves++ }
    }

    open class Named(private val name: String) {
        fun name() = name
    }

    class FakeCategory(private val options: List<Named>) : Named("General") {
        fun groups() = listOf(FakeGroup(options))
    }

    class FakeGroup(private val options: List<Named>) : Named("Group") {
        fun options() = options
    }

    open class FakeOption(private var value: Any) : Named("Enabled") {
        private val listeners = ArrayList<BiConsumer<Any?, Any?>>()

        fun pendingValue() = value
        fun requestSet(value: Any) {
            this.value = value
            listeners.forEach { it.accept(this, value) }
        }
        fun addListener(listener: BiConsumer<Any?, Any?>) {
            listeners.add(listener)
        }
    }

    class BoundOption(var saved: Any) : FakeOption(saved) {
        fun changed() = pendingValue() != saved
        fun applyValue(): Boolean {
            if (!changed()) return false
            saved = pendingValue()
            return true
        }
    }

    interface ButtonOption

    class PresetButton(private val onClick: () -> Unit) : Named("Preset"), ButtonOption {
        fun action() = BiConsumer<Any?, Any?> { _, _ -> onClick() }
    }

    class CyclingOption(value: Any, private val values: List<Any>) : FakeOption(value) {
        fun controller() = CyclingController(values)
    }

    interface ICyclingController

    class CyclingController(val values: List<Any>) : ICyclingController

    private companion object {
        const val MOD_ID = "fabricloader"
    }
}
//?}
