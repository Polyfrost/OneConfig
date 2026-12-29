package org.polyfrost.oneconfig.internal.compat

//? if yacl_compat {
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshots
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.backend.Backend
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.ScreenOpenEvent
import java.util.function.BiConsumer

class YACLCompatTest {

    @AfterEach
    fun forgetMod() {
        CompatLoader.nativeLoadedConfigs.remove(MOD_ID)
        show(null)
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

        pressButton()
        assertEquals(true, option.saved)
        assertEquals(false, edited.saved)
        assertEquals(true, needsSaving())
    }

    @Test
    fun aValueSetAfterAButtonReturnsIsApplied() {
        val option = BoundOption(false)
        var confirm = {}
        open(FakeYacl("Settings", option, PresetButton { confirm = { option.requestSet(true) } }))

        pressButton()
        show(Any())
        confirm()
        assertEquals(true, option.saved)
        assertEquals(true, needsSaving())
    }

    @Test
    fun anOptionSetByAnotherIsApplied() {
        val child = BoundOption(false, "Child")
        val parent = BoundOption(false, "Parent")
        parent.addListener { _, value -> child.requestSet(checkNotNull(value)) }
        open(FakeYacl("Settings", parent, child))

        @Suppress("UNCHECKED_CAST") // both options hold a boolean
        val property = tree().map.values.single { (it as? Property<*>)?.title == "Parent" } as Property<Boolean>
        property.setAsReferential(true)
        assertEquals(listOf<Any>(true, true), listOf(parent.saved, child.saved))
    }

    @Test
    fun anOptionSetByAnotherIsAppliedWithAProfile() {
        val child = BoundOption(false, "Child")
        val parent = BoundOption(false, "Parent")
        parent.addListener { _, value -> child.requestSet(checkNotNull(value)) }
        open(FakeYacl("Settings", parent, child))
        parent.requestSet(true)
        assertEquals(listOf<Any>(true, true), listOf(parent.saved, child.saved))

        val profile = ConfigManager.activeProfile()
        CompatSnapshots.INSTANCE.onProfileChanged("yacl-test")
        val inOther = listOf(parent.saved, child.saved)
        CompatSnapshots.INSTANCE.onProfileChanged(profile)
        assertEquals(listOf(listOf<Any>(false, false), listOf(true, true)), listOf(inOther, listOf(parent.saved, child.saved)))
    }

    @Test
    fun anEventWithoutANewValueKeepsWhatTheModStored() {
        val option = BoundOption(70)
        open(FakeYacl("Settings", option, BoundOption(false, "Other")))

        option.saved = 25
        option.requestSet(70)
        assertEquals(25, option.saved)
    }

    @Test
    fun anOptionInTwoPlacesIsRefreshedInBoth() {
        val option = BoundOption(false)
        open(FakeYacl("Settings", option, option))
        val refreshed = ArrayList<String?>()
        for (property in tree().map.values.filterIsInstance<Property<*>>()) {
            property.addCallback { _ ->
                refreshed.add(property.id)
                false
            }
        }

        option.requestSet(true)
        assertEquals(2, refreshed.distinct().size)
    }

    @Test
    fun aValueTheModLimitsShowsWhatItKept() {
        val option = BoundOption(50, limit = { (it as Int).coerceAtMost(100) })
        open(FakeYacl("Settings", option))

        option.requestSet(120)
        assertEquals(listOf<Any?>(100, 100), listOf(option.saved, option<Int>().get()))
    }

    @Test
    fun anOptionOneConfigCannotShowIsAppliedAndSaved() {
        val hidden = BoundOption(Any())
        val value = Any()
        open(FakeYacl("Settings", hidden, PresetButton { hidden.requestSet(value) }))

        pressButton()
        assertEquals(value, hidden.saved)
        assertEquals(true, needsSaving())
    }

    @Test
    fun editsUnderAScreenOnTopOfTheYaclScreenStayPending() {
        val option = BoundOption(false)
        val modMenu = Any()
        val yacl = FakeYacl("Settings", option)
        open(yacl)

        show(YACLScreen(yacl, modMenu))
        show(Any())
        option.requestSet(true)
        assertEquals(false, option.saved)

        option.requestSet(false)
        show(YACLScreen(yacl, modMenu))
        show(modMenu)
        option.requestSet(true)
        assertEquals(true, option.saved)
    }

    @Test
    fun theYaclScreenOfAnotherConfigDoesNotHoldBackAValue() {
        val option = BoundOption(false)
        open(FakeYacl("Settings", option))

        show(YACLScreen(FakeYacl("Other"), null))
        option.requestSet(true)
        assertEquals(true, option.saved)
    }

    @Test
    fun eventsOnTheYaclScreenDoNotAskForASave() {
        val hidden = BoundOption(Any())
        val yacl = FakeYacl("Settings", hidden, BoundOption(false))
        open(yacl)

        show(YACLScreen(yacl, null))
        hidden.requestSet(hidden.saved)
        assertEquals(null, needsSaving())
    }

    private fun show(screen: Any?) = EventManager.INSTANCE.post(ScreenOpenEvent(screen))

    private fun pressButton() = tree().map.values.firstNotNullOf { it.getMetadata<Runnable>("runnable") }.run()

    private fun needsSaving(): Boolean? = tree().getMetadata<Boolean>(Backend.CUSTOM_SAVE_DIRTY_METADATA)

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

    open class FakeOption(private var value: Any, name: String = "Enabled") : Named(name) {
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

    class BoundOption(var saved: Any, name: String = "Enabled", private val limit: (Any) -> Any = { it }) : FakeOption(saved, name) {
        fun changed() = pendingValue() != saved
        fun applyValue(): Boolean {
            if (!changed()) return false
            saved = limit(pendingValue())
            return true
        }
        fun forgetPendingValue() = requestSet(saved)
    }

    class YACLScreen(val config: Any, private val parent: Any?) {
        override fun toString() = "YACL screen over $parent"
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
