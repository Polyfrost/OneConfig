package org.polyfrost.oneconfig.internal.compat

//? if yacl_compat {
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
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
    fun aValueTheModSavedItselfShowsAfterARefresh() {
        val option = SavedOption(false)
        open(FakeYacl("Settings", option))

        option.saved = true
        YACLCompat.refresh(MOD_ID)
        assertEquals(true, enabled().get())
    }

    private fun open(yacl: FakeYacl) = CompatLoader.withForcedModId(MOD_ID) { YACLCompat.parseYACL(yacl) }

    private fun tree(): Tree = checkNotNull(ConfigManager.active().get(MOD_ID))

    private fun enabled() = option<Boolean>()

    @Suppress("UNCHECKED_CAST") // each test knows what its fake option holds
    private fun <T> option() = tree().map.values.single { it is Property<*> } as Property<T>

    /**
     * Has the methods that OneConfig calls by name on YACL's own classes.
     */
    class FakeYacl(private val title: String, val option: FakeOption = FakeOption(false)) {
        var saves = 0

        fun title() = title
        fun categories() = listOf(FakeCategory(option))
        fun saveFunction() = Runnable { saves++ }
    }

    open class Named(private val name: String) {
        fun name() = name
    }

    class FakeCategory(private val option: FakeOption) : Named("General") {
        fun groups() = listOf(FakeGroup(option))
    }

    class FakeGroup(private val option: FakeOption) : Named("Group") {
        fun options() = listOf(option)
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

    class SavedOption(var saved: Any) : FakeOption(saved) {
        fun binding() = FakeBinding(this)
    }

    class FakeBinding(private val option: SavedOption) {
        fun getValue() = option.saved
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
