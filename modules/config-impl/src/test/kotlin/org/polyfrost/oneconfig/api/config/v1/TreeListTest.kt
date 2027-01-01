package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer
import java.awt.Color
import java.util.concurrent.atomic.AtomicInteger

class TreeListTest {
    open class Layer {
        var width: Float = 2f
    }

    private var layers: List<Layer> = ArrayList<TreeListTest.Layer>(listOf(Layer()))

    private fun list(min: Int, max: Int): TreeList<Layer> {
        val prop = TreeList.property("layers", "Layers", null,
                { layers }, { value -> layers = value },
                ::Layer, { layer, _ -> Tree.tree("layer").put(
                        Properties.functional({ layer.width }, { value -> layer.width = value }, "width", null, null, Float::class.javaObjectType)) }) { ArrayList<TreeListTest.Layer>(listOf(Layer())) }
        prop.addMetadata("min", min)
        prop.addMetadata("max", max)
        // the property holds a list of layers
        @Suppress("UNCHECKED_CAST") val list = TreeList.of(prop) as TreeList<Layer>
        return list
    }

    @Test
    fun addAndRemoveStayWithinTheLimits() {
        val list = list(1, 2)
        assertTrue(list.add())
        assertFalse(list.add())
        assertEquals(2, layers.size)
        assertTrue(list.remove(0))
        assertFalse(list.remove(0))
        assertEquals(1, layers.size)
    }

    @Test
    fun aListSwappedOutsideThePropertyIsNoticed() {
        val list = list(0, 8)
        val changes = AtomicInteger()
        list.addListener(changes::incrementAndGet)
        list.pollChanges()
        changes.set(0)

        assertFalse(list.pollChanges())
        layers = ArrayList<TreeListTest.Layer>(listOf(Layer(), Layer()))
        assertTrue(list.pollChanges())
        assertFalse(list.pollChanges())
        assertEquals(1, changes.get())

        // going through the property tells the listeners itself, so polling has nothing left to report
        list.add()
        assertEquals(2, changes.get())
        assertFalse(list.pollChanges())
    }

    @Test
    fun entriesFromAFileAreReadAsTheEntryClassOnly() {
        val list = list(0, 8)
        val saved = HashMap<String, Any>()
        saved["class"] = "java.lang.ProcessBuilder"
        saved["width"] = 5f
        list.property.setAs(listOf(saved, "not an entry"))
        assertEquals(1, layers.size)
        assertInstanceOf(Layer::class.java, layers[0])
        assertEquals(5f, layers[0].width)
    }

    @Test
    fun aListWithoutEntriesIsStillChecked() {
        val list = list(0, 8)
        list.property.setAs(listOf("not an entry"))
        assertTrue(layers.isEmpty())
    }

    class Shape {
        var width: Float = 2f
        var color: Color = Color.WHITE
        var hidden: Int = 7
    }

    object CanaryFlag {
        var loaded: Boolean = false
    }

    object Canary {
        init {
            CanaryFlag.loaded = true
        }
    }

    private var shapes: MutableList<Shape> = ArrayList<TreeListTest.Shape>()

    private fun shapesProperty(): Property<List<Shape>> = TreeList.property("shapes", "Shapes", null, { shapes }, { value -> shapes = value.toMutableList() },
            ::Shape, { shape, _ -> Tree.tree("shape").put(
                    Properties.functional({ shape.width }, { value -> shape.width = value }, "width", null, null, Float::class.javaObjectType),
                    Tree.tree("look").put(Properties.functional({ shape.color }, { value -> shape.color = value }, "color", null, null, Color::class.java))) })

    @Test
    fun entriesSurviveAFileRoundTrip() {
        val shape = Shape()
        shape.width = 0f
        shape.color = Color(10, 20, 30, 40)
        shape.hidden = 9
        shapes.add(shape)
        val prop = shapesProperty()
        val file = NightConfigSerializer.YAML.serialize(Tree.tree("test.yml").put(prop))

        shapes = ArrayList<TreeListTest.Shape>()
        prop.setAs(NightConfigSerializer.YAML.deserialize(file).getProp("shapes")?.get())
        val read = shapes[0]
        assertEquals(0f, read.width)
        assertEquals(Color(10, 20, 30, 40), read.color)
        assertEquals(7, read.hidden)
    }

    @Test
    fun aNonFiniteSettingOnlyLosesItselfInJson() {
        shapes.add(Shape().apply { width = Float.NaN; color = Color(10, 20, 30, 40) })
        shapes.add(Shape().apply { width = 5f; color = Color(50, 60, 70, 80) })
        val prop = shapesProperty()
        val file = NightConfigSerializer.JSON.serialize(Tree.tree("test.json").put(prop))

        shapes = ArrayList<TreeListTest.Shape>()
        prop.setAs(NightConfigSerializer.JSON.deserialize(file).getProp("shapes")?.get())
        assertEquals(listOf(2f, 5f), shapes.map { it.width })
        assertEquals(listOf(Color(10, 20, 30, 40), Color(50, 60, 70, 80)), shapes.map { it.color })
    }

    @Test
    fun entriesSurviveAShareCodeIntoAnEmptyList() {
        val shape = Shape()
        shape.width = 0f
        shapes.add(shape)
        val prop = shapesProperty()
        val tree = Tree.tree("test").put(prop)
        val code = tree.toShareCode("t:")

        shapes = ArrayList<TreeListTest.Shape>()
        assertTrue(tree.applyShareCode(code, "t:").isSuccess)
        assertEquals(1, shapes.size)
        assertEquals(0f, shapes[0].width)
    }

    @Test
    fun aNonFiniteSettingOnlyLosesItselfInAShareCode() {
        shapes.add(Shape().apply { width = Float.NaN; color = Color(10, 20, 30, 40) })
        val range = Properties.simple("range", null, null, arrayListOf(1.0, Double.NaN))
        val y = Properties.simple("y", null, null, 12.5)
        val tree = Tree.tree("test").put(shapesProperty(), range, y)
        val code = tree.toShareCode("t:")

        shapes = ArrayList<TreeListTest.Shape>()
        range.setAs(arrayListOf(3.0))
        y.setAs(1.0)
        assertEquals(ShareCodeResult.Success(listOf("shapes", "y"), emptyList()), tree.applyShareCode(code, "t:"))
        assertEquals(2f, shapes.single().width)
        assertEquals(Color(10, 20, 30, 40), shapes.single().color)
        assertEquals(listOf(3.0), range.get())
        assertEquals(12.5, y.get())
    }

    @Test
    fun nestedValuesCantPickTheClassToCreate() {
        val color = HashMap<String, Any>()
        color["class"] = Canary::class.java.name
        color["value"] = listOf(1, 2, 3, 4)
        val saved = HashMap<String, Any>()
        saved["look"] = mapOf("color" to color)
        shapesProperty().setAs(listOf(saved))
        assertFalse(CanaryFlag.loaded)
        assertEquals(Color(1, 2, 3, 4), shapes[0].color)
    }

    class WideLayer : Layer()

    @Test
    fun entriesOfAnotherSubclassSurviveAnAdd() {
        val plain = Layer()
        layers = ArrayList<TreeListTest.Layer>(listOf(plain))
        val prop = TreeList.property("layers", "Layers", null,
                { layers }, { value -> layers = value }, ::WideLayer, { _, _ -> Tree.tree("layer") })
        assertTrue(requireNotNull(TreeList.of(prop)).add())
        assertEquals(2, layers.size)
        assertSame(plain, layers[0])
        assertInstanceOf(WideLayer::class.java, layers[1])
    }
}
