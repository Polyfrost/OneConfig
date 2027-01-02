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
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.test

import com.mojang.blaze3d.platform.InputConstants
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.TreeList
import org.polyfrost.oneconfig.api.config.v1.ValueFormatter
import org.polyfrost.oneconfig.api.config.v1.Visualizer
import org.polyfrost.oneconfig.api.config.v1.annotations.Accordion
import org.polyfrost.oneconfig.api.config.v1.annotations.Button
import org.polyfrost.oneconfig.api.config.v1.annotations.Checkbox
import org.polyfrost.oneconfig.api.config.v1.annotations.Color
import org.polyfrost.oneconfig.api.config.v1.annotations.ColorList
import org.polyfrost.oneconfig.api.config.v1.annotations.DependsOn
import org.polyfrost.oneconfig.api.config.v1.annotations.DraggableList
import org.polyfrost.oneconfig.api.config.v1.annotations.Dropdown
import org.polyfrost.oneconfig.api.config.v1.annotations.EffectList
import org.polyfrost.oneconfig.api.config.v1.annotations.File
import org.polyfrost.oneconfig.api.config.v1.annotations.FileList
import org.polyfrost.oneconfig.api.config.v1.annotations.Include
import org.polyfrost.oneconfig.api.config.v1.annotations.Info
import org.polyfrost.oneconfig.api.config.v1.annotations.ItemList
import org.polyfrost.oneconfig.api.config.v1.annotations.Keybind
import org.polyfrost.oneconfig.api.config.v1.annotations.MasterToggle
import org.polyfrost.oneconfig.api.config.v1.annotations.MultiSelectDropdown
import org.polyfrost.oneconfig.api.config.v1.annotations.Number
import org.polyfrost.oneconfig.api.config.v1.annotations.NumberList
import org.polyfrost.oneconfig.api.config.v1.annotations.Primary
import org.polyfrost.oneconfig.api.config.v1.annotations.RadioButton
import org.polyfrost.oneconfig.api.config.v1.annotations.RangeNumber
import org.polyfrost.oneconfig.api.config.v1.annotations.RangeNumberList
import org.polyfrost.oneconfig.api.config.v1.annotations.RangeSlider
import org.polyfrost.oneconfig.api.config.v1.annotations.RangeSliderList
import org.polyfrost.oneconfig.api.config.v1.annotations.Slider
import org.polyfrost.oneconfig.api.config.v1.annotations.SliderList
import org.polyfrost.oneconfig.api.config.v1.annotations.Submenu
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import org.polyfrost.oneconfig.api.config.v1.annotations.Text
import org.polyfrost.oneconfig.api.config.v1.annotations.TextList
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindHelper
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import java.util.function.Consumer

// the options are read through reflection
class TestConfig_Test : Config("test_mod.json", "Test Mod", Category.QOL) {

    @Keybind(title = "keybinding", description = "please send help") @JvmField internal var bind0: OneConfigKeybind = KeybindHelper.builder().key(InputConstants.KEY_P).ctrl().action(Consumer<Boolean> { pressed ->
        LOGGER.info("Keybind 'keybinding' (Ctrl+P) {}", if (pressed) "pressed" else "released")
        Platform.compatibility().displayChatMessage(if (pressed) "pressed keybind" else "released keybind")
    }).register()

    @Switch(title = "t") @JvmField var added: Boolean = false

    @Color(title = "color", category = "bob") @JvmField internal var color: Int = 0xFFFF0064.toInt()

    @Slider(title = "we slide", description = "so real", min = 10f, max = 70f) @JvmField var slide: Float = 40f

    @Slider(title = "Opacity", description = "Shows its value through a ValueFormatter", min = 0f, max = 100f, formatter = Percent::class) @JvmField var opacity: Int = 75

    @Suppress("unused") // read through reflection
    @Keybind(title = "keybind") private val bind = KeybindHelper.builder().ctrl().key(InputConstants.KEY_G).action(Consumer<Boolean> { pressed -> LOGGER.info("Keybind 'keybind' (Ctrl+G) {}", if (pressed) "pressed" else "released") }).register()

    init {
        addDependency("c3ow", "c2ow")
        hideIf("c5ow", "c4ow")
        addDependency("dependentBoth", "both switches on") { if (dependencyMaster && dependencySecond) Property.Display.DISABLED else Property.Display.SHOWN }
    }

    @Button(title = "Test")
    private fun button() {
        Notifications.info("Button pressed", "The test button was clicked.")
    }

    open class Layer {
        @JvmField var enabled: Boolean = true

        @JvmField var width: Float = 2f

        @JvmField var rainbow: Boolean = false

        @JvmField var rainbowSpeed: Float = 1f
    }

    override fun makeTree(): Tree? {
        val tree = super.makeTree() ?: return null
        val list = TreeList.property(
            "layers", "Layers", "Outlines drawn on top of each other",
            { layers }, { value -> layers = value },
            ::Layer, { layer, _ -> layerTree(layer) },
            TestConfig_Test::defaultLayers
        )
        list.addMetadata("category", "Lists")
        list.addMetadata("subcategory", "Tree list")
        list.addMetadata("min", 1)
        list.addMetadata("max", 8)
        list.addMetadata(TreeList.ENTRY_TITLE, "Layer %s")
        list.addMetadata(TreeList.ENTRY_TOGGLE, "enabled")
        list.addMetadata("addText", "Add layer")
        tree.put(list)
        return tree
    }

    open class Percent : ValueFormatter {
        override fun format(value: kotlin.Number): String = "$value%"
    }

    @Accordion(title = "an accordion", description = "AAAAAAAAAAAAAAAAAAAAAAAAAAH", index = 4)
    object AinnerAAAA {
        @Include @JvmField var enabled: Boolean = true

        @Text(title = "Text") @JvmField var text: String = "Hello world!"

        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @DependsOn("cow2") @JvmField var cbow: Boolean = false

        @RadioButton(title = "radio when me when me when me:", description = "send help", options = ["Option A", "Option B", "Option C"]) @JvmField var radio2: Int = 0

        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var cbo2w: Boolean = false

        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var cbogw: Boolean = false
    }

    @Accordion(title = "Switch primary", description = "Expands and collapses the accordion when toggled", category = "Accordions", subcategory = "Every primary type")
    object SwitchPrimary {
        @Primary @Switch(title = "Enabled") @JvmField var on: Boolean = true

        @Slider(title = "Slider", min = 0f, max = 100f) @JvmField var slider: Int = 50

        @Text(title = "Text") @JvmField var text: String = "Hello world!"
    }

    @Accordion(title = "Checkbox primary", description = "Starts collapsed and expands when ticked", category = "Accordions", subcategory = "Every primary type", collapsed = true)
    object CheckboxPrimary {
        @Primary @Checkbox(title = "Enabled") @JvmField var on: Boolean = false

        @Number(title = "Number", unit = "px", min = 0f) @JvmField var number: Int = 12

        @Dropdown(title = "Dropdown", options = ["A", "B", "C"]) @JvmField var dropdown: Int = 0
    }

    @Accordion(title = "Number primary", description = "Never changes whether the accordion is open", category = "Accordions", subcategory = "Every primary type")
    object NumberPrimary {
        @Primary @Number(title = "Amount", unit = "px", min = 0f) @JvmField var amount: Int = 24

        @Switch(title = "Switch") @JvmField var flag: Boolean = true

        @Color(title = "Color") @JvmField var color: Int = 0xFF55AAFF.toInt()
    }

    @Accordion(title = "Text primary", description = "A text box on the header row", category = "Accordions", subcategory = "Every primary type")
    object TextPrimary {
        @Primary @Text(title = "Label") @JvmField var label: String = "Hello world!"

        @Checkbox(title = "Checkbox") @JvmField var box: Boolean = false

        @Slider(title = "Slider", min = 0f, max = 100f) @JvmField var slider: Int = 50
    }

    @Accordion(title = "Full width text primary", description = "Stacks the text box on its own row below the title", category = "Accordions", subcategory = "Every primary type")
    object FullWidthTextPrimary {
        @Primary @Text(title = "Notes", fullWidth = true) @JvmField var notes: String = "Hello world!"

        @Switch(title = "Switch") @JvmField var flag: Boolean = true

        @Dropdown(title = "Dropdown", options = ["A", "B", "C"]) @JvmField var dropdown: Int = 0
    }

    @Accordion(title = "Color primary", description = "A color picker on the header row", category = "Accordions", subcategory = "Every primary type")
    object ColorPrimary {
        @Primary @Color(title = "Color") @JvmField var color: Int = 0xFFFF0064.toInt()

        @Switch(title = "Switch") @JvmField var flag: Boolean = true

        @Number(title = "Number", unit = "px", min = 0f) @JvmField var number: Int = 8
    }

    @Accordion(title = "Keybind primary", description = "A keybind on the header row", category = "Accordions", subcategory = "Every primary type")
    object KeybindPrimary {
        @Primary @Keybind(title = "Shortcut") @JvmField var shortcut: OneConfigKeybind = KeybindHelper.builder().key(InputConstants.KEY_J).build()

        @Switch(title = "Switch") @JvmField var flag: Boolean = true

        @RadioButton(title = "Radio", options = ["Option A", "Option B"]) @JvmField var radio: Int = 0
    }

    @Accordion(title = "Radio button primary", description = "Radio buttons on the header row", category = "Accordions", subcategory = "Every primary type")
    object RadioPrimary {
        @Primary @RadioButton(title = "Choice", options = ["Option A", "Option B"]) @JvmField var choice: Int = 0

        @Checkbox(title = "Checkbox") @JvmField var box: Boolean = false

        @Text(title = "Text") @JvmField var text: String = "Hello world!"
    }

    @Accordion(title = "Dropdown primary", description = "A dropdown on the header row", category = "Accordions", subcategory = "Every primary type")
    object DropdownPrimary {
        @Primary @Dropdown(title = "Preset", options = ["Low", "Medium", "High"]) @JvmField var preset: Int = 1

        @Switch(title = "Switch") @JvmField var flag: Boolean = true

        @Color(title = "Color") @JvmField var color: Int = 0xFF00AAFF.toInt()

        @Keybind(title = "Keybind") @JvmField var bind: OneConfigKeybind = KeybindHelper.builder().key(InputConstants.KEY_L).build()
    }

    @Accordion(title = "Slider primary", description = "A slider on the header row", category = "Accordions", subcategory = "Every primary type")
    object SliderPrimary {
        @Primary @Slider(title = "Level", min = 0f, max = 100f, formatter = Percent::class) @JvmField var level: Int = 60

        @Keybind(title = "Keybind") @JvmField var bind: OneConfigKeybind = KeybindHelper.builder().key(InputConstants.KEY_B).build()

        @Switch(title = "Switch") @JvmField var flag: Boolean = true
    }

    @Accordion(title = "Button primary", description = "A button on the header row", category = "Accordions", subcategory = "Every primary type")
    open class ButtonPrimary {
        @Primary
        @Button(title = "Run", text = "Run")
        private fun run() {
            Notifications.info("Button primary", "The header button was clicked.")
        }

        companion object {

            @Switch(title = "Switch") @JvmField var flag: Boolean = true

            @Slider(title = "Slider", min = 0f, max = 100f) @JvmField var slider: Int = 50

            @Text(title = "Text") @JvmField var text: String = "Hello world!"
        }
    }

    @Accordion(title = "Legacy head", description = "The switch on the header comes from a legacy @Include boolean", category = "Accordions", subcategory = "States")
    object LegacyInclude {
        @Include @JvmField var enabled: Boolean = true

        @Switch(title = "Switch") @JvmField var flag: Boolean = true

        @Slider(title = "Slider", min = 0f, max = 100f) @JvmField var slider: Int = 50
    }

    @Accordion(title = "Collapsed without a primary", description = "Starts closed and has no control on the header", category = "Accordions", subcategory = "States", collapsed = true)
    object CollapsedPlain {
        @Switch(title = "Switch") @JvmField var flag: Boolean = true

        @Text(title = "Text") @JvmField var text: String = "Hello world!"
    }

    @Accordion(title = "Disabled primary", description = "Disabled while the root switch under Dependencies is off", category = "Accordions", subcategory = "States")
    object DisabledPrimary {
        @Primary @Switch(title = "Enabled") @DependsOn("dependencyMaster") @JvmField var on: Boolean = true

        @Switch(title = "Switch") @JvmField var flag: Boolean = true

        @Slider(title = "Slider", min = 0f, max = 100f) @JvmField var slider: Int = 50
    }

    @Accordion(title = "Dependent children", description = "Children are disabled while the primary is off", category = "Accordions", subcategory = "States")
    object DependentChildren {
        @Primary @Switch(title = "Active") @JvmField var active: Boolean = true

        @Switch(title = "Dependent switch") @DependsOn("active") @JvmField var childSwitch: Boolean = false

        @Slider(title = "Dependent slider", min = 0f, max = 100f) @DependsOn("active") @JvmField var childSlider: Int = 25

        @Text(title = "Dependent text") @DependsOn("active") @JvmField var childText: String = "Cannot type here while disabled"
    }

    @Accordion(title = "Explicit primary wins", description = "A Primary dropdown takes the header over a legacy @Include boolean", category = "Accordions", subcategory = "States")
    object ExplicitOverLegacy {
        @Include @JvmField var enabled: Boolean = true

        @Primary @Dropdown(title = "Mode", options = ["Automatic", "Manual"]) @JvmField var mode: Int = 0

        @Switch(title = "Switch") @JvmField var flag: Boolean = true
    }

    @Submenu(title = "Showcase", description = "Many option types across two categories, with an accordion and nested pages", icon = "assets/oneconfig/ico/layers.svg", category = "Submenus", subcategory = "Pages")
    open class Showcase {

        @Button(title = "Button", category = "Second", subcategory = "Actions")
        private fun click() {
            Notifications.info("Showcase", "The button was clicked.")
        }

        @Accordion(title = "Slider accordion", description = "An accordion with a slider primary inside a page", category = "First", subcategory = "Values")
        object SliderAccordion {
            @Primary @Slider(title = "Slider", formatter = Percent::class) @JvmField var level: Int = 50

            @Switch(title = "Switch") @JvmField var flag: Boolean = true

            @Dropdown(title = "Dropdown", options = ["One", "Two", "Three"]) @JvmField var dropdown: Int = 0
        }

        @Submenu(title = "Nested page", description = "A page with a dropdown primary opened from another page", icon = "assets/oneconfig/ico/maximise.svg", category = "First", subcategory = "Choices")
        object NestedPage {
            @Primary @Dropdown(title = "Dropdown", options = ["One", "Two", "Three"]) @JvmField var choice: Int = 0

            @Number(title = "Number", min = 0f, max = 500f) @JvmField var number: Int = 100

            @Switch(title = "Switch") @JvmField var flag: Boolean = true
        }

        @Submenu(title = "Deeper page", description = "A page that opens a third level", icon = "assets/oneconfig/ico/cog.svg", category = "Second", subcategory = "Actions")
        object DeeperPage {
            @Info(title = "Info", description = "Pages can nest up to three levels") @JvmField var information: String = ""

            @Switch(title = "Switch") @JvmField var flag: Boolean = false

            @Submenu(title = "Deepest page", description = "The third level", icon = "assets/oneconfig/ico/refresh.svg")
            object DeepestPage {
                @Primary @Dropdown(title = "Dropdown", options = ["One", "Two", "Three"]) @JvmField var choice: Int = 1

                @Switch(title = "Switch") @JvmField var flag: Boolean = true

                @Info(title = "Info", description = "Opened from the second level") @JvmField var note: String = ""
            }
        }

        companion object {
            @Switch(title = "Showcase switch", category = "First", subcategory = "Toggles") @JvmField var flag: Boolean = false

            @Keybind(title = "Keybind", category = "First", subcategory = "Toggles") @JvmField var bind: OneConfigKeybind = KeybindHelper.builder().key(InputConstants.KEY_F).build()

            @Checkbox(title = "Checkbox", category = "First", subcategory = "Toggles") @JvmField var checkbox: Boolean = false

            @Number(title = "Number", unit = "ms", min = 100f, max = 2000f, category = "First", subcategory = "Values") @JvmField var number: Int = 500

            @Slider(title = "Slider", formatter = Percent::class, category = "First", subcategory = "Values") @JvmField var slider: Int = 40

            @Color(title = "Color", category = "First", subcategory = "Values") @JvmField var color: Int = 0xFFFFB347.toInt()

            @Dropdown(title = "Dropdown", options = ["One", "Two", "Three"], category = "First", subcategory = "Choices") @JvmField var dropdown: Int = 0

            @RadioButton(title = "Radio button", options = ["One", "Two", "Three"], category = "First", subcategory = "Choices") @JvmField var radio: Int = 1

            @Text(title = "Text", category = "Second", subcategory = "Inputs") @JvmField var text: String = "Hello world!"

            @File(title = "File", types = [".png", ".jpg"], filterName = "Images", category = "Second", subcategory = "Inputs") @JvmField var file: String = ""

            @TextList(title = "Text list", placeholder = "Entry", category = "Second", subcategory = "Inputs") @JvmField var entries: Array<String> = arrayOf("One", "Two")

            @Info(title = "Info", description = "Read-only information", category = "Second", subcategory = "Actions") @JvmField var info: String = ""
        }
    }

    @Submenu(title = "Switch primary", description = "A switch on the row", category = "Submenus", subcategory = "Every primary type")
    object SwitchPrimarySubmenu {
        @Primary @Switch(title = "Switch") @JvmField var on: Boolean = true

        @Checkbox(title = "Checkbox") @JvmField var checkbox: Boolean = true

        @Text(title = "Text") @JvmField var text: String = "Hello world!"
    }

    @Submenu(title = "Checkbox primary", description = "A checkbox on the row", category = "Submenus", subcategory = "Every primary type")
    object CheckboxPrimarySubmenu {
        @Primary @Checkbox(title = "Checkbox") @JvmField var on: Boolean = true

        @Switch(title = "Switch") @JvmField var flag: Boolean = false

        @Dropdown(title = "Dropdown", options = ["One", "Two", "Three"]) @JvmField var dropdown: Int = 1
    }

    @Submenu(title = "Number primary", description = "A number field on the row", category = "Submenus", subcategory = "Every primary type")
    object NumberPrimarySubmenu {
        @Primary @Number(title = "Number", min = 0f) @JvmField var value: Int = 50

        @Switch(title = "Switch") @JvmField var flag: Boolean = true

        @Slider(title = "Slider") @JvmField var slider: Int = 25
    }

    @Submenu(title = "Text primary", description = "A text box on the row", category = "Submenus", subcategory = "Every primary type")
    object TextPrimarySubmenu {
        @Primary @Text(title = "Text") @JvmField var value: String = "Hello world!"

        @Color(title = "Color") @JvmField var color: Int = 0xFF8855FF.toInt()

        @Switch(title = "Switch") @JvmField var flag: Boolean = true
    }

    @Submenu(title = "Color primary", description = "A color picker on the row", category = "Submenus", subcategory = "Every primary type")
    object ColorPrimarySubmenu {
        @Primary @Color(title = "Color") @JvmField var value: Int = 0xFF0067C0.toInt()

        @Slider(title = "Slider", min = 0f, max = 100f, formatter = Percent::class) @JvmField var slider: Int = 80

        @Text(title = "Text") @JvmField var text: String = "Hello world!"
    }

    @Submenu(title = "Keybind primary", description = "A keybind on the row", category = "Submenus", subcategory = "Every primary type")
    object KeybindPrimarySubmenu {
        @Primary @Keybind(title = "Keybind") @JvmField var value: OneConfigKeybind = KeybindHelper.builder().key(InputConstants.KEY_H).build()

        @Switch(title = "Switch") @JvmField var flag: Boolean = false

        @Number(title = "Number", unit = "ms", min = 0f, max = 2000f) @JvmField var number: Int = 250
    }

    @Submenu(title = "Radio button primary", description = "Radio buttons on the row", category = "Submenus", subcategory = "Every primary type")
    object RadioPrimarySubmenu {
        @Primary @RadioButton(title = "Radio button", options = ["One", "Two", "Three"]) @JvmField var value: Int = 1

        @Switch(title = "Switch") @JvmField var flag: Boolean = false

        @Slider(title = "Slider", min = 0f, max = 100f, formatter = Percent::class) @JvmField var slider: Int = 20
    }

    @Submenu(title = "Dropdown primary", description = "A dropdown on the row", category = "Submenus", subcategory = "Every primary type")
    object DropdownPrimarySubmenu {
        @Primary @Dropdown(title = "Dropdown", options = ["One", "Two", "Three"]) @JvmField var value: Int = 1

        @Switch(title = "Switch") @JvmField var flag: Boolean = false

        @Number(title = "Number", unit = "min", min = 0f, max = 240f) @JvmField var number: Int = 60
    }

    @Submenu(title = "Slider primary", description = "A slider on the row", category = "Submenus", subcategory = "Every primary type")
    object SliderPrimarySubmenu {
        @Primary @Slider(title = "Slider", min = 0f, max = 100f, formatter = Percent::class) @JvmField var value: Int = 45

        @Switch(title = "Switch") @JvmField var flag: Boolean = false

        @Dropdown(title = "Dropdown", options = ["One", "Two", "Three"]) @JvmField var dropdown: Int = 0
    }

    @Submenu(title = "Button primary", description = "A button on the row", category = "Submenus", subcategory = "Every primary type")
    open class ButtonPrimarySubmenu {
        @Primary
        @Button(title = "Run", text = "Run")
        private fun run() {
            Notifications.info("Button primary", "The row button was clicked.")
        }

        companion object {
            @Checkbox(title = "Checkbox") @JvmField var checkbox: Boolean = true

            @Slider(title = "Slider", min = 0f, max = 100f) @JvmField var slider: Int = 7

            @Info(title = "Info", description = "Read-only information") @JvmField var info: String = ""
        }
    }

    @Submenu(title = "Converted from an accordion", description = "The switch on the row comes from a legacy @Include boolean", category = "Submenus", subcategory = "States")
    object LegacySubmenu {
        @Include @JvmField var enabled: Boolean = true

        @Switch(title = "Switch") @JvmField var flag: Boolean = true

        @Slider(title = "Slider", min = 0f, max = 100f) @JvmField var slider: Int = 50
    }

    @Submenu(title = "Dependent children", description = "Children follow a sibling switch and the root switch", category = "Submenus", subcategory = "States")
    object DependentSubmenu {
        @Primary @Switch(title = "Active") @JvmField var active: Boolean = true

        @Switch(title = "Follows the primary") @DependsOn("active") @JvmField var followsPrimary: Boolean = false

        @Switch(title = "Follows the root switch") @DependsOn("dependencyMaster") @JvmField var followsRoot: Boolean = false

        @Slider(title = "Follows both", min = 0f, max = 100f) @DependsOn("active", "dependencyMaster") @JvmField var followsBoth: Int = 25
    }

    @Submenu(title = "Disabled primary", description = "Disabled while the root switch under Dependencies is off", category = "Submenus", subcategory = "States")
    object DisabledPrimarySubmenu {
        @Primary @Switch(title = "Enabled") @DependsOn("dependencyMaster") @JvmField var on: Boolean = true

        @Switch(title = "Switch") @JvmField var flag: Boolean = true

        @Slider(title = "Slider", min = 0f, max = 100f) @JvmField var slider: Int = 50
    }

    companion object {
        private val LOGGER = LogManager.getLogger("OneConfig/TestMod")
        private var INSTANCE: TestConfig_Test? = null

        @MasterToggle @JvmField var enabled: Boolean = true

        @Switch(title = "Chicken", subcategory = "Chick") @JvmField var chicken: Boolean = true

        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do", subcategory = "Chick") @JvmField var cow: Boolean = false

        @Checkbox(title = "checkbox", description = "I do checkboxes", category = "bob") @JvmField var checkbox: Boolean = false

        @Number(title = "number", unit = "px", category = "bob") @JvmField var number: Int = 50

        @Slider(title = "Slide", min = 10f, max = 110f, icon = "assets/oneconfig/ico/paintbrush.svg", description = "I do sliding", category = "bob") @JvmField var p: Float = 50f

        @Text(title = "Text") @JvmField var text: String = "Hello world!"

        @Text(title = "Multiline Text", description = "Supports line breaks and word wrap", multiline = true) @JvmField var multilineText: String = "Hello world!\nThis is a second line.\noneconfigoneconfigoneconfigoneconfigoneconfigoneconfig"

        @Text(title = "Full Width Text", description = "The same text box spanning the whole row", multiline = true, fullWidth = true) @JvmField var fullWidthText: String = "Hello world!\nThis is a second line.\noneconfigoneconfigoneconfigoneconfigoneconfigoneconfig"

        @Text(title = "Secure Text", description = "Masked like a password, click the eye to reveal it", secure = true) @JvmField var secureText: String = "abcd-efgh-ijkl-mnop"

        @Text(title = "Partly Secure Text", description = "Keeps the dashes and last 4 characters readable", secure = true, secureShowLast = 4, secureShowChars = "-") @JvmField var partlySecureText: String = "abcd-efgh-ijkl-mnop"

        @Text(title = "Secure Multiline Text", description = "Masked across several lines, line breaks stay visible", secure = true, multiline = true, secureShowChars = "\n") @JvmField var secureMultilineText: String = "first secret line\nsecond secret line"

        @File(title = "Image", description = "Pick an image file", types = [".png", ".jpg"], filterName = "Images") @JvmField var image: String = ""

        @File(title = "Directory", description = "Pick a folder", directory = true) @JvmField var folder: String = ""

        @Dropdown(title = "A dropdown", description = "I do dropping (on Tuesdays)", options = ["A", "B", "C", "SADW", "AS", "FGAW", "ASDA", "ASDFHUA", "ASHDUIW", "HAWSUDIHWAUI", "&SHAJD", "AWSHUID"]) @JvmField var i: Int = 0

        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var cow2: Boolean = false

        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var cow3: Boolean = false

        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var cow4: Boolean = false

        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var cow5: Boolean = false

        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var acow: Boolean = false

        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var scow: Boolean = false

        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var cgow: Boolean = false

        @Switch(title = "Cow 2", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var c2ow: Boolean = false

        @Switch(title = "Cow 3", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var c3ow: Boolean = false

        @Switch(title = "Cow 4", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var c4ow: Boolean = false

        @Switch(title = "Cow 5", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var c5ow: Boolean = false

        @RadioButton(title = "radio", description = "send help", options = ["Option A", "Option B", "Option C"]) @JvmField var radio: Int = 0

        @DraggableList(title = "Draggable List (order only)", description = "Drag to reorder. No checkboxes.", category = "Lists", subcategory = "Draggable") @JvmField var draggableOrder: Array<String> = arrayOf("Alpha", "Bravo", "Charlie", "Delta", "Echo")

        @DraggableList(title = "Draggable List (with checkboxes)", description = "Drag to reorder. Check to enable.", category = "Lists", subcategory = "Draggable", options = ["Alpha", "Bravo", "Charlie", "Delta", "Echo"], checkable = true) @JvmField var draggableCheckable: Array<String> = arrayOf("Alpha", "Charlie", "Echo")

        @MultiSelectDropdown(title = "Multi-Select Dropdown", description = "Click to open. Check multiple items.", category = "Lists", subcategory = "Dropdown", options = ["Apple", "Banana", "Cherry", "Date", "Elderberry"]) @JvmField var multiSelect: BooleanArray = booleanArrayOf(true, false, true, false, false)

        @MultiSelectDropdown(title = "Single-Select List Dropdown", description = "Click to open. Pick one item.", category = "Lists", subcategory = "Dropdown", options = ["Option A", "Option B", "Option C", "Option D"], checkable = false) @JvmField var singleSelectList: Int = 0

        @TextList(title = "Text List", description = "Type each entry. Add, remove and drag to reorder.", category = "Lists", subcategory = "Text List", placeholder = "Enter a name...") @JvmField var textList: Array<String> = arrayOf("Notch", "Herobrine")

        @TextList(title = "Text List (validated)", description = "Must look like a domain. Max 3 entries, no reordering.", category = "Lists", subcategory = "Text List", placeholder = "example.com", regex = "^[\\w.-]+\\.[a-z]{2,}\$", maxEntries = 3, reorderable = false, addText = "Add server") @JvmField var textListValidated: Array<String> = arrayOf("hypixel.net")

        @TextList(title = "Text List (empty)", description = "Starts with no entries.", category = "Lists", subcategory = "Text List") @JvmField var textListEmpty: Array<String> = arrayOf<String>()

        @ItemList(title = "Item List", description = "Search registered items and add several of them to an ordered list.", category = "Lists", subcategory = "Item List", maxEntries = 8) @JvmField var itemList: Array<String> = arrayOf("minecraft:diamond_sword", "minecraft:golden_apple")

        @ItemList(title = "Single Item", description = "The same picker limited to one selected item.", category = "Lists", subcategory = "Item List", maxEntries = 1, reorderable = false) @JvmField var singleItem: Array<String> = arrayOf("minecraft:ender_pearl")

        @EffectList(title = "Effect List", description = "Search registered status effects and add several of them to an ordered list.", category = "Lists", subcategory = "Effect List", maxEntries = 6) @JvmField var effectList: Array<String> = arrayOf("minecraft:speed", "minecraft:night_vision")

        @EffectList(title = "Single Effect", description = "The same picker limited to one selected effect.", category = "Lists", subcategory = "Effect List", maxEntries = 1, reorderable = false) @JvmField var singleEffect: Array<String> = arrayOf("minecraft:strength")

        @TestTilePicker_Test(title = "Tile Picker", description = "Search a set of colors and pick up to three of them.", category = "Lists", subcategory = "Tile Picker") @JvmField var tilePicker: Array<String> = arrayOf("test:blue")

        @TestTileList_Test(title = "Swatch List", description = "Search a set of colors and add several of them to an ordered list.", category = "Lists", subcategory = "Tile List", maxEntries = 5) @JvmField var swatchList: Array<String> = arrayOf("test:red", "test:green")

        @TestTileList_Test(title = "Single Swatch", description = "The same list limited to one selected color.", category = "Lists", subcategory = "Tile List", maxEntries = 1, reorderable = false) @JvmField var singleSwatch: Array<String> = arrayOf("test:purple")

        @FileList(title = "File List", description = "Pick several files. Add, remove and drag to reorder.", category = "Lists", subcategory = "Other Lists", types = [".png", ".jpg"], filterName = "Images", addText = "Add image") @JvmField var fileList: Array<String> = arrayOf<String>()

        @FileList(title = "Directory List", description = "Folders instead of files, max 3.", category = "Lists", subcategory = "Other Lists", directory = true, maxEntries = 3) @JvmField var directoryList: Array<String> = arrayOf<String>()

        @FileList(title = "Full Width File List", description = "The same file list spanning the whole row so long paths fit.", category = "Lists", subcategory = "Other Lists", fullWidth = true) @JvmField var fullWidthFileList: Array<String> = arrayOf<String>()

        @ColorList(title = "Color List", description = "Packed ARGB entries, each with its own picker.", category = "Lists", subcategory = "Other Lists", addText = "Add color") @JvmField var colorList: IntArray = intArrayOf(0xFFFF5555.toInt(), 0xFF55FF55.toInt(), 0x8055AAFF.toInt())

        @NumberList(title = "Number List", description = "Number inputs with stepper arrows.", category = "Lists", subcategory = "Other Lists", min = 0f, max = 64f) @JvmField var numberList: IntArray = intArrayOf(1, 16, 64)

        @SliderList(title = "Slider List", description = "A slider per entry, no reordering.", category = "Lists", subcategory = "Other Lists", min = 0f, max = 1f, step = 0.05f, reorderable = false) @JvmField var sliderList: FloatArray = floatArrayOf(0.25f, 0.5f, 1f)

        @RangeSlider(title = "Range Slider", description = "Two handles, one field.", step = 5f) @JvmField var range: FloatArray = floatArrayOf(25f, 75f)

        @RangeNumber(title = "Range Number", description = "Two inputs, no track, for spans too wide to drag.", min = 0f, max = 1000000f) @JvmField var rangeNumber: IntArray = intArrayOf(1200, 36000)

        @RangeSliderList(title = "Range Slider List", description = "A two-handle slider per entry, stored flat as start, end pairs.", category = "Lists", subcategory = "Other Lists", step = 5f, addText = "Add range") @JvmField var rangeSliderList: FloatArray = floatArrayOf(0f, 25f, 50f, 75f)

        @RangeNumberList(title = "Range Number List", description = "A pair of inputs per entry.", category = "Lists", subcategory = "Other Lists", min = 0f, max = 72000f, maxEntries = 4, addText = "Add range") @JvmField var rangeNumberList: IntArray = intArrayOf(0, 600, 1200, 9600)

        // everything below is disabled rather than hidden while the master switch is off so that
        // disabled options can be checked for being non-interactable
        @Switch(title = "Master switch", description = "Turn off to disable every option in this subcategory.", category = "Dependencies", subcategory = "Disabled when off") @JvmField var dependencyMaster: Boolean = true

        @Switch(title = "Dependent switch", category = "Dependencies", subcategory = "Disabled when off") @DependsOn("dependencyMaster") @JvmField var dependentSwitch: Boolean = false

        @Checkbox(title = "Dependent checkbox", category = "Dependencies", subcategory = "Disabled when off") @DependsOn("dependencyMaster") @JvmField var dependentCheckbox: Boolean = false

        @Slider(title = "Dependent slider", min = 0f, max = 100f, category = "Dependencies", subcategory = "Disabled when off") @DependsOn("dependencyMaster") @JvmField var dependentSlider: Float = 25f

        @Number(title = "Dependent number", unit = "px", category = "Dependencies", subcategory = "Disabled when off") @DependsOn("dependencyMaster") @JvmField var dependentNumber: Int = 10

        @Text(title = "Dependent text", category = "Dependencies", subcategory = "Disabled when off") @DependsOn("dependencyMaster") @JvmField var dependentText: String = "Cannot type here while disabled"

        @Dropdown(title = "Dependent dropdown", options = ["A", "B", "C"], category = "Dependencies", subcategory = "Disabled when off") @DependsOn("dependencyMaster") @JvmField var dependentDropdown: Int = 0

        @RadioButton(title = "Dependent radio", options = ["Option A", "Option B"], category = "Dependencies", subcategory = "Disabled when off") @DependsOn("dependencyMaster") @JvmField var dependentRadio: Int = 0

        @Color(title = "Dependent color", category = "Dependencies", subcategory = "Disabled when off") @DependsOn("dependencyMaster") @JvmField var dependentColor: Int = 0xFF00AAFF.toInt()

        @Keybind(title = "Dependent keybind", category = "Dependencies", subcategory = "Disabled when off") @DependsOn("dependencyMaster") @JvmField var dependentBind: OneConfigKeybind = KeybindHelper.builder().key(InputConstants.KEY_K).register()

        @TextList(title = "Dependent text list", category = "Dependencies", subcategory = "Disabled when off") @DependsOn("dependencyMaster") @JvmField var dependentTextList: Array<String> = arrayOf("Entry")

        // second independent condition disabled only while both switches are on via addDependency in the constructor
        @Switch(title = "Second condition", category = "Dependencies", subcategory = "Multiple conditions") @JvmField var dependencySecond: Boolean = false

        @Switch(title = "Disabled when both are on", category = "Dependencies", subcategory = "Multiple conditions") @JvmField var dependentBoth: Boolean = false

        @Info(title = "Info", description = "This is an info message that may be useful to the player!", category = "Lists", subcategory = "Info") @JvmField var infoMessage: String = ""

        @JvmStatic
        fun getInstance(): TestConfig_Test {
            return INSTANCE ?: TestConfig_Test().also { INSTANCE = it }
        }

        @JvmField var layers: List<Layer> = defaultLayers()

        private fun defaultLayers(): List<Layer> = ArrayList<TestConfig_Test.Layer>(listOf(Layer()))

        private fun layerTree(layer: Layer): Tree {
            val enabled = Properties.functional({ layer.enabled }, { value -> layer.enabled = value }, "enabled", "Enabled", "Draw this layer", Boolean::class.javaObjectType)
            enabled.addMetadata("visualizer", Visualizer.SwitchVisualizer::class.java)
            val width = Properties.functional({ layer.width }, { value -> layer.width = value }, "width", "Width", "Line width in pixels", Float::class.javaObjectType)
            width.addMetadata("visualizer", Visualizer.SliderVisualizer::class.java)
            width.addMetadata("min", 1f)
            width.addMetadata("max", 10f)
            val rainbow = Properties.functional({ layer.rainbow }, { value -> layer.rainbow = value }, "rainbow", "Rainbow", "Cycle through colors", Boolean::class.javaObjectType)
            rainbow.addMetadata("visualizer", Visualizer.SwitchVisualizer::class.java)
            rainbow.addMetadata("category", "Color")
            val speed = Properties.functional({ layer.rainbowSpeed }, { value -> layer.rainbowSpeed = value }, "rainbowSpeed", "Rainbow speed", null, Float::class.javaObjectType)
            speed.addMetadata("visualizer", Visualizer.SliderVisualizer::class.java)
            speed.addMetadata("category", "Color")
            speed.addMetadata("min", 0.1f)
            speed.addMetadata("max", 5f)
            speed.addDisplayCondition(rainbow, true)
            return Tree.tree("layer").put(enabled, width, rainbow, speed)
        }
    }
}
