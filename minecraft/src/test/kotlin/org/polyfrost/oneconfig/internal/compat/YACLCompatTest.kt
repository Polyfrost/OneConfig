package org.polyfrost.oneconfig.internal.compat

//? if yacl_compat {
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshotStore
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshots
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import java.util.function.BiConsumer

class YACLCompatTest {

    @BeforeEach
    fun skipSavedValues() {
        CompatSnapshots.setDispatcher {}
    }

    @AfterEach
    fun forgetMod() {
        CompatLoader.nativeLoadedConfigs.remove(MOD_ID)
        CompatSnapshots.setDispatcher(null)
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
    fun aValueTheModSetsItselfIsRead() {
        val option = BoundOption(false)
        open(FakeYacl("Settings", option))

        option.saved = true
        assertEquals(true, enabled().get())
    }

    @Test
    fun anOptionChangedByAnotherOneIsApplied() {
        val child = BoundOption(false)
        val master = BoundOption(false)
        master.addListener { _, value -> child.requestSet(checkNotNull(value)) }
        open(FakeYacl("Settings", master, child))

        options<Boolean>().first().setAsReferential(true)
        assertEquals(listOf<Any>(true, true), listOf(master.saved, child.saved))
        assertEquals(listOf<Boolean?>(true, true), options<Boolean>().map { it.get() })
    }

    @Test
    fun aStaleValueIsNeverApplied() {
        val trigger = BoundOption(false)
        val source = BoundOption(false)
        val copy = BoundOption(false)
        trigger.addListener { _, _ -> copy.requestSet(source.pendingValue()) }
        open(FakeYacl("Settings", trigger, source, copy))

        source.saved = true
        options<Boolean>().first().setAsReferential(true)
        assertEquals(listOf<Any>(true, true, true), listOf(trigger.saved, source.saved, copy.saved))
    }

    @Test
    fun aLinkedOptionFollowsAValueSetElsewhere() {
        val master = BoundOption(false)
        val child = BoundOption(false)
        master.addListener { _, value -> child.requestSet(checkNotNull(value)) }
        open(FakeYacl("Settings", master, child))

        master.saved = true
        child.saved = true
        options<Boolean>().first().setAsReferential(false)
        assertEquals(listOf<Any>(false, false), listOf(master.saved, child.saved))
    }

    @Test
    fun forgettingAStaleValueLeavesNoLinkedOptionPending() {
        val source = BoundOption(false)
        val linked = Array(4) { BoundOption(false) }
        source.addListener { _, value -> linked.forEach { it.requestSet(checkNotNull(value)) } }
        open(FakeYacl("Settings", BoundOption(false), source, *linked))

        source.saved = true
        options<Boolean>().first().setAsReferential(true)
        assertEquals(List<Any>(linked.size) { false }, linked.map { it.pendingValue() })
    }

    @Test
    fun anInstantOptionKeepsItsValue() {
        val instant = InstantOption(false)
        open(FakeYacl("Settings", BoundOption(false), instant))

        instant.requestSet(true)
        options<Boolean>().first().setAsReferential(true)
        assertEquals(true, instant.saved)
    }

    @Test
    fun forgettingAStaleValueDoesNotWriteALinkedInstantOption() {
        val master = BoundOption(false)
        val child = InstantOption(false)
        master.addListener { _, value -> child.requestSet(checkNotNull(value)) }
        open(FakeYacl("Settings", BoundOption(false), master, child))

        master.saved = true
        options<Boolean>().first().setAsReferential(true)
        assertEquals(listOf<Any>(true, false), listOf(master.saved, child.saved))
    }

    @Test
    fun aProfileKeepsItsOwnValueForALinkedOption() {
        val master = BoundOption(false)
        val child = BoundOption(false)
        master.addListener { _, value -> child.requestSet(checkNotNull(value)) }
        open(FakeYacl("Settings", master, child))
        options<Boolean>().forEach { it.setAsReferential(false) }

        val snapshots = CompatSnapshots::class.java
        val store = snapshots.getDeclaredField("store").also { it.isAccessible = true }.get(CompatSnapshots.INSTANCE) as CompatSnapshotStore
        val profile = ConfigManager.activeProfile()
        options<Boolean>().forEach { store.putValue(profile, MOD_ID, "path:${it.id}", true) }
        snapshots.getDeclaredMethod("applyProfile", Tree::class.java, String::class.java, Boolean::class.java)
            .also { it.isAccessible = true }.invoke(CompatSnapshots.INSTANCE, tree(), profile, true)

        assertEquals(listOf<Any>(true, true), listOf(master.saved, child.saved))
    }

    @Test
    fun anOptionChangedByAButtonIsApplied() {
        val option = BoundOption(false)
        open(FakeYacl("Settings", option, ButtonOption { option.requestSet(true) }))

        checkNotNull(options<Any>().last().getMetadata<Runnable>("runnable")).run()
        assertEquals(true, option.saved)
        assertEquals(true, options<Boolean>().first().get())
    }

    private fun open(yacl: FakeYacl) = CompatLoader.withForcedModId(MOD_ID) { YACLCompat.parseYACL(yacl) }

    private fun tree(): Tree = checkNotNull(ConfigManager.active().get(MOD_ID))

    private fun enabled() = option<Boolean>()

    private fun <T> option() = options<T>().single()

    @Suppress("UNCHECKED_CAST") // each test knows what its fake options hold
    private fun <T> options() = tree().map.values.filter { it is Property<*> } as List<Property<T>>

    /**
     * Has the methods that OneConfig calls by name on YACL's own classes.
     */
    class FakeYacl(private val title: String, val option: FakeOption = FakeOption(false), private vararg val others: FakeOption) {
        var saves = 0

        fun title() = title
        fun categories() = listOf(FakeCategory(listOf(option, *others)))
        fun saveFunction() = Runnable { saves++ }
    }

    open class Named(private val name: String) {
        fun name() = name
    }

    class FakeCategory(private val options: List<FakeOption>) : Named("General") {
        fun groups() = listOf(FakeGroup(options))
    }

    class FakeGroup(private val options: List<FakeOption>) : Named("Group") {
        fun options() = options
    }

    open class FakeOption(private var value: Any) : Named("Enabled") {
        private val listeners = ArrayList<BiConsumer<Any?, Any?>>()

        fun pendingValue() = value
        open fun requestSet(value: Any) {
            if (this.value == value) return
            this.value = value
            listeners.forEach { it.accept(this, value) }
        }
        fun addListener(listener: BiConsumer<Any?, Any?>) {
            listeners.add(listener)
        }
    }

    open class BoundOption(var saved: Any) : FakeOption(saved) {
        fun binding() = FakeBinding(this)
        open fun changed() = saved != pendingValue()
        open fun forgetPendingValue() = requestSet(saved)
        fun applyValue(): Boolean {
            val changed = changed()
            saved = pendingValue()
            return changed
        }
    }

    class InstantOption(private val initial: Any) : BoundOption(initial) {
        private var requiresSave = false

        override fun requestSet(value: Any) {
            saved = value
            requiresSave = value != initial
            super.requestSet(value)
        }
        override fun changed() = requiresSave
        override fun forgetPendingValue() = requestSet(initial)
    }

    class ButtonOption(private val press: () -> Unit) : FakeOption(false) {
        fun action() = BiConsumer<Any?, Any?> { _, _ -> press() }
    }

    class FakeBinding(private val option: BoundOption, private val default: Any = false) {
        fun getValue() = option.saved
        fun defaultValue() = default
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
