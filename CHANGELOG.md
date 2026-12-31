# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- The Hotwire page has a Bug report button, which makes Hotwire's bug report and opens its folder or copies it
- The Hotwire page lists what Hotwire does when the game closes, such as updates and mods turning off, and can undo each, or delete the earlier versions it set aside
- The Hotwire page says when Hotwire needs an urgent update, with a button to update it
- The Hotwire page shows a short tour the first time it's opened, ending in the two things Hotwire's own first-time screens ask, which then don't show
- Adding mods through Hotwire can also find resource packs, shaders, and data packs on Modrinth, and download them or turn them on and off, or add a resource pack or shader from a file
- The Hotwire page has Hotwire's profiles, which keep a set of mods on and can switch to one on joining a server. A profile's mods can be edited without switching to it. They're apart from OneConfig's own profiles
- The Hotwire page's menu can find the broken mod, turning half the mods off each round until one is left
- The Hotwire page's menu has Hotwire's settings and its Switch Cache, whose disk limit can be changed
- The Hotwire page's menu shows what Hotwire switched lately, and how other players' mods differ from yours with a button to match them. Sharing your own mods can be turned off there
- The Hotwire page can delete mods that are off, which moves their jar to the system's trash
- Turning on a mod Anti-Crash turned off asks first, as it can crash again until a restart, and picking mods to turn off counts the mods that go off with them
- HUDs can be moved in front of or behind each other and chat, from the "Order" menu when right-clicking one in the HUD editor. On Minecraft 1.21.1 and newer, chat still covers them while the chat screen is open
- Stella compatibility on Minecraft 26.3 and 26.4
- API: `Hud.zOrder` sets the drawing order of a HUD, and `Hud.isChatWindow` marks the HUD which stands for the vanilla chat
- API: `ObjectSerializer.deserialize(Map, Class)`, which only builds objects whose stored class fits the given type
- API: `PageGroup.SETTINGS` adds a page to Settings, and `PageGroup.ACCOUNT` opens a page from the player head in the sidebar
- API: Handlers of `ChatEvent.Send` can change the message before it is sent

### Changed
- Marked as incompatible with Hotwire versions below 0.9.8.3-beta.5
- The Hotwire page lists the mods Hotwire won't switch with a lock that says why, and picking a mod Hotwire can't switch right now says why instead of picking it
- The HUD editor is faster with SkyHanni
- The settings panel and action bar in the HUD editor hide while a HUD is moved or resized
- Settings is a page of its own with its own sidebar and search, opened from the button next to the bell. Preferences are in it as OneConfig Menu and HUDs, next to Changelog and Credits
- The sidebar is shorter, and pages from mods are under "Extras"
- API: `ObjectSerializer.deserialize(Map)` now only builds enums and types with a registered adapter, returning other objects as their map. Trees from `ConfigManager.load`, `get` and `getNoRegister` give such values as maps until they are applied to a property
- API: `ClipboardHelper.setImage` can be called from any thread on macOS, where only the clipboard access itself now runs on the render thread
- API: `@PreviousNames` and `previousNames()` now take plain old IDs from the same config or accordion rather than category paths
- Switched to OSL commands API on 1.8.9, OSL 0.29.0 or newer is required
- The HUD editor grays out the text weights a HUD's font doesn't have, and says so when hovering them

### Removed
- Removed custom config UI and mod toggle for wWaypoints, as wWaypoints 0.9.2 and above now handles this itself
- Removed the HUD drag opacity option. The menu still dims while a HUD behind it is dragged
- Removed the Selection Box Animation, Selection Box Animation Duration, Animate Search Results, Page Animation Duration, Show Keybind Hints and Lower Music During Ambience options, which now always use their defaults
- Removed the Menu, Click, Slider and HUD Editor Sounds options, which UI Sounds now covers

### Fixed
- HUDs with Follow GUI Scale off keep the same distance from the screen edges and from each other when the GUI scale changes
- Attached HUDs stay attached when a screen that hides them changes the screen size
- UI Ambience no longer silences the game's music when its volume is 0
- Switching profiles with the menu open now applies the new profile's UI Ambience settings
- The Scale of a HUD, or of several together, now shows the real scale, like 3x at GUI scale 3. HUDs keep their size
- "Set every HUD to" now gives HUDs the same size when only some follow the GUI scale
- Turning Follow GUI scale back on now returns the HUD to the GUI scale instead of keeping its size
- Config files, including those in shared profiles, can no longer create objects of any class they name for an option
- HUDs which belong over chat no longer end up behind it on 1.21.1
- API: Event handlers with the same priority now run in registration order, as documented
- API: Registering the same event handler twice no longer makes it run twice. `eventHandler { }` already registers its handler, so `eventHandler { }.register()` did that
- Config files that can't be read now show a notification naming their backup instead of resetting their settings silently
- External edits to config files are no longer ignored after OneConfig has saved them, or when made in editors that save by replacing the file, such as Vim or VS Code
- HUD files from shared profiles can no longer run code from classes that aren't HUDs
- Settings and keybind searches no longer briefly show "No settings match" or "No keybinds match" while the search is still running
- Short searches no longer match unrelated words (such as "fov" matching "for"), while still tolerating swapped letters
- HUDs cut in the HUD editor can be pasted back
- API: `KeybindHelper.duration` now delays the keybind action until it has been held for that long, instead of being ignored
- Mods that renamed an option no longer lose all of their saved settings on launch
- API: `@PreviousNames` and `previousNames()` now carry saved values over to the renamed option
- Error messages and deprecation warnings now name the mod that caused them
- Settings screens opened by a chat command, such as `/crashpatch`, no longer close straight away
- YACL configs: changes made in the mod's own config screen now show in OneConfig (#1588)
- Live previews on config pages show at any frame rate instead of staying blank below about 4 FPS
- Live previews are no longer far too small with VulkanMod on 1.21.11 and 26.1
- Clicks on HUD elements, like the buttons of a media HUD, are no longer lost or sent to the wrong spot when the pointer moves quickly or the frame rate is low
- HUD elements that aren't drawn, like after leaving a world, no longer take clicks from the screen in front of them
- Solid colors keep their chroma speed after a restart, so turning chroma back on no longer resets it
- The log no longer includes the query or login of a URL when a request fails, which could give away things like your location
- Quick key combos no longer trigger the keybind of the plain key instead when the modifier is released first, and keys tapped right after each other no longer count as a combo
- An option that rejects a new keybind, list, or other object keeps its old one, instead of using or showing the rejected one
- Menu ambience that could not be downloaded is tried again when the menu is opened, without a restart
- A config preview that fails no longer keeps its texture in memory until its page closes
- Exported profiles no longer include passwords and API keys of mods that aren't installed anymore, or that a mod saved in an older version. Settings of mods that aren't loaded are left out, and a notification lists them
- Settings codes no longer include values that a mod saved in an older version but has no option for anymore, which could be secrets
- The log no longer shows the values of secure options that could not be read
- HUDs that are no longer shown don't keep what they last drew in memory, such as an album cover
- Exporting or cloning the Default profile now keeps the list of disabled mods and which config migrations already ran, so migrations no longer run twice
- Switching to a profile without a value for an option, such as one that was added later, now uses the option's default instead of the value of the previous profile
- Mods that save their config while it is still loading no longer overwrite its stored values
- Creating a profile no longer makes the options of mods that save on every change disappear until a restart
- Switching profiles no longer overwrites saved colors of mods that use other config libraries, such as YACL
- On 1.8.9, tab completion no longer stops working when a server ignores a request

## [1.13.0] - 2026-12-25

### Added
- Hovering a keybind field shows an × that unbinds it
- A mod's settings show its Discord, bug report, source code and website links beside the title, read from its Fabric or Mod Menu metadata. Other links are in the ⋮ menu
- Preferences has a switch to hide the OneConfig button in the pause menu
- Allow Network Requests setting, which stops OneConfig from downloading player heads, mod categories, community translations, UI sounds and changelogs when off. It needs a restart
- Hide HUD in Menu setting, which hides all HUDs while the OneConfig menu is open
- API: `ProvideOptionWidth`, which sets the width `currentOptionWidthOrNull` reports for the options inside it. It is experimental
- API: `PropertyOption`, which draws the control OneConfig uses for a property so custom layouts can reuse it. It is experimental
- API: `TilePicker`, `PickerEntry` and `toggleEntry`, a searchable grid of icon tiles for picking entries such as items or effects. They are experimental
- API: `EffectCatalog`, `ItemCatalog`, `EffectIcon`, `ItemIcon`, `ItemIconHandle` and the `rememberEffectCatalog`, `rememberItemCatalog` and `rememberItemIconHandle` helpers, for listing effects and items and drawing their icons. They are experimental
- API: `KeybindManager.isTriggeredByKey`, the keyboard counterpart of `isTriggeredByMouse`
- API: `PlayerHead` takes `layered`, `ring` and `ringWidth`
- API: `HudManager.shouldDraw` says whether a HUD should be drawn right now
- API: `HudManager.isChatPeeking` lets chat mods mark chat peek, so HUDs with Show in Chat off hide while the chat is peeked
- API: `OneConfigScreenOptions`, which mods can pass to `createScreen` to hide the sidebar, branding or ambience when their settings open, or to use the Minecraft theme for players still on the default one. It is experimental

### Changed
- The OneConfig and Quick Search keybinds now work on the title screen
- The sidebar and Quick Search show shortcuts as key caps, and the sidebar now shows one for Edit HUD
- Changed options show a reset button beside their title instead of the more actions button. Right-click an option for the full menu
- The HUD editor follows the background opacity of the theme like the main menu
- HUDs behind the OneConfig menu are blurred when Background Blur is on
- Player heads are drawn in 3D. Skins without a hat layer stay flat
- The welcome message only shows when PolyPlus is installed
- Menu ambience is downloaded the first time it plays instead of at startup, and no longer reloads your resource packs
- Mod Menu lists OneConfig as a library, with links to its issue tracker and Discord
- Moved the code checks and release tasks to the shared Polyfrost Gradle plugin and fixed the problems those checks found
- API: `PlayerHeadStack` leaves room around its heads for the hat layer and ring
- API: Most of OneConfig is now written in Kotlin. Compiled mods keep working, but Kotlin code can see stricter null types
- API: Removed the empty `TableHelper()` and `WrappingUtils()` constructors and the protected field `HypixelUtils.InfoBase.packet`. Use `getPacket()` instead of the field

### Fixed
- The OneConfig keybind no longer triggers in the menu or HUD editor when only part of it is pressed, like G for Ctrl + G
- A saved option that needs a removed mod no longer resets the whole config. Only that option uses its default, and its saved value comes back with the mod
- Clearing or changing a OneConfig keybind no longer leaves its old key active
- Backspace and delete can now be bound in keybind fields, escape still unbinds
- Mods using other config libraries no longer re-save on every launch
- Your own player head no longer shows the previous account after switching accounts
- SkyHanni 9.9.0+ no longer fails to start on 26.x without the standalone Hypixel Mod API (nested Hypixel Mod API is now 1.0.3)
- Resetting a setting for several HUDs at once now gives each HUD its own default
- Sliders placed below their title now fill the row
- Option rows now update when their option is changed from somewhere else while the config page is open
- Select All inside a HUD group no longer selects HUDs outside the group
- Keybind Closes Menu now also applies to Quick Search
- Controlify 4.0.0 and newer has a working on/off switch on its mod card again, and older versions get their controller back when switched on again
- Picking a folder for an empty file option no longer fails on Minecraft 26.2 and older
- API: `I18nPlatform.getUnformattedText` returns an empty string for null instead of crashing
- The log no longer lists every mixin OneConfig applies
- The log no longer warns about compatibility mixins for mods that are not installed
- API: `ChatEvent.Receive` now fires for messages with click events that Adventure can't convert, like opening a file. Edits to these messages are ignored
- API: a `LegacyHud` now hides when another HUD replaces it
- API: Canceling a chat message that a `ChatEvent.Send` listener sends no longer cancels the message it is handling too

## [1.12.1] - 2026-12-17

### Fixed
- Mods whose card was renamed (like LootBeams as "Loot Beams" with PolyPlus) no longer show a second card from Mod Menu
- A hidden config (like a HUD) can no longer hide a mod's only Mod Menu card

## [1.12.0] - 2026-12-15

### Added
- OSL configs: number options whose validator has `getMin()`/`getMax()` show as sliders, with an optional `getStep()`
- API: `Platform.player()` gives the local account's name and UUID, plus the name, skin and cape that UIs should show. Mods like stream hiders can change what's shown in one place

### Changed
- The OneConfig menu gets smaller at low GUI scales instead of always filling the window

### Fixed
- OSL configs: enum options were missing and now show as dropdowns

## [1.11.3] - 2026-12-14

### Added
- API: `@Text(secure = true)` (also `secure` in KtConfig's `text`, `Tree.text` and the config DSL) masks sensitive values like API keys, with an eye button to reveal them. Fully masked fields block copying, and share codes and profile exports leave secure values out
- API: `secureShowLast` and `secureShowChars` pick which characters stay readable, e.g. `••••-••••-••••-abcd`. A value too short to hide as many characters as `secureShowLast` shows is masked entirely
- API: experimental `Hud.drawsUnderChat` draws a HUD under chat, where vanilla draws its own HUD elements, while other HUDs stay over chat

### Changed
- Searching on the mods page or a mod's config page now searches every mod's settings, with the current mod's results first
- Mods without an icon show a package icon

### Fixed
- Page search respects locked submenus, display changes and config scope
- Keybinds changed by a config overwrite now update the matching Minecraft control

## [1.11.2] - 2026-12-09

### Added
- Support for Minecraft 26.4

### Fixed
- Fixed keybinds sometimes not firing when tapped very quickly, especially at low frame rates
- Fixed modifier keybinds no longer firing after releasing one of two held Shift, Ctrl, Alt or Super keys

## [1.11.1] - 2026-12-07

### Added
- API: `TreeList.property` makes a list whose entries each have their own settings. Entries can be added, removed and dragged into a new order, and each one opens its settings on a page of its own. Search finds settings inside every entry
- API: `subcategoryArgs` and `categoryArgs` metadata fill the `%s` placeholders in translated subcategory and category names
- API: experimental `ConfigPreview` shows a live preview on a mod's config page. Set it as the tree's `preview` metadata. Users can drag, resize and hide the panel

### Removed
- Dropped support for Minecraft 1.21.4–1.21.10

### Fixed
- Category tabs are hidden when every setting in them is hidden
- Tree lists keep their entries when the config loads again

## [1.11.0] - 2026-12-05

### Added
- Custom themes and HUDs can use fonts from `config/OneConfig/fonts`. To add a font, drop a `.ttf`, `.otf` or `.ttc` file onto a font picker
- API: `ScreenPlatform.addFileDropListener` and `removeFileDropListener` report files dropped onto the game window

### Changed
- Better Night Vision, ChatBlock, Dropped Item Tweaks, Freelook, HyBedWars, HyBridge, HyChatter, HyInfo, HyLobby, Legacy 3D Skin Layers, Legacy WaveyCapes, Mount Opacity, Tipper, and Vignette Tweaks now provide their own OneConfig on/off toggle, so OneConfig no longer adds one for them
- Updated Kotlin to 2.5.0. OneConfig now requires Fabric Language Kotlin 1.14.4+kotlin.2.5.0 or above
- PolyGlass grouped sections draw as one card
- Changelogs use the theme's heading and code fonts
- API: The Compose UI kit moved to design-ui (`org.polyfrost.design:design-ui` 0.1.0) under `org.polyfrost.design.ui`. `OneConfigTheme` is now `PolyTheme`, `oneConfigClickable` is now `control` and `liquidGlass` is now `polyGlassSurface`
- API: `OptionMenuContributors` and `ModCardMenuContributors` moved to `org.polyfrost.oneconfig.api.ui.v1.menu` and take design-ui menu entries. The old objects forward to them
- API: Deprecated the old UI kit in `org.polyfrost.oneconfig.api.ui.v1`. Mods built against it still work, but it will be removed in a later release

### Removed
- Dropped compatibility with Hypixel SkyBlock mods (Meowdding mods, Odin, Skyblocker, SkyHanni, Stella, and other MoulConfig-based mods) on Minecraft 26.1, which can no longer be used to play SkyBlock
- Dropped Firmament compatibility, as Firmament has no release for Minecraft 26.2 or above
- OneConfig no longer adds an on/off toggle for Crosshair Tweaks, Presence Footsteps, Screenshot Message Enhancer, and Simple Block Overlay

### Fixed
- Fixed the on/off toggle that some mods provide themselves, such as Legacy 3D Skin Layers, not showing on their mod card
- The mod menu no longer closes with a rendering error when a mod made for an older OneConfig draws item icons, such as Mint
- Favorited mods now show first in search results

## [1.10.4] - 2026-12-02

### Changed
- The HUD editor Island only shows the selected HUD, so it no longer switches to HUDs you move the mouse over on the way to Add HUD
- The OneClient logo and Mods button are hidden when the HUD editor is opened from the OneConfig menu

### Fixed
- HUDs added by clicking them in the library are no longer placed under the OneClient logo and Mods button

## [1.10.3] - 2026-12-02

### Added
- Custom themes can use the Poppins or Minecraft font

### Changed
- HUDs on 1.21.8 and 1.21.10 are drawn through Blaze, as on 1.21.11 and newer
- Updated PolyCompose to 3.1.2

### Fixed
- OneConfig no longer starts twice on Fabric, which made every click count twice (for example in a CPS HUD)
- Fixed Gamma Utils 2.5.10 crashing every launch when its gamma step is 0

## [1.10.2] - 2026-12-02

### Fixed
- In the HUD editor, the Mods button in the middle of the screen can be clicked again when the Title, Subtitle or another HUD overlaps it

## [1.10.1] - 2026-12-01

### Fixed
- The first and last options of a settings section can be clicked again
- In the HUD editor, the Island no longer switches to the Tab List, Boss Bar or other HUDs near it while you move the mouse onto it
- With the glass theme, the first and last rows of a section no longer get an outline with all four corners rounded
- Opening the menu no longer brings the game window in front of other apps

## [1.10.0] - 2026-12-01

### Added
- Mods that [Hotwire](https://modrinth.com/mod/irenehotwire) turns off, turns on, adds or updates while the game runs keep their settings, mod cards and HUDs, including when a profile was switched to, created or renamed while they were off
- With Hotwire installed, a Hotwire page turns mods off and on, adds them from Modrinth or a jar, and updates them while the game runs
- API: `Hud.previewsBehindMenu` lets HUDs that only show now and then stay as they are in game behind the config menu and preview only in Edit HUD (#1423)
- API: `oneconfig:config` entrypoints of mods that Hotwire adds or updates while the game runs are run as the mod starts
- API: `HypixelUtils` player and party info getters now only request missing info while on Hypixel and at most once every 5 seconds; `update()` still requests immediately
- Controller support with [Controlify](https://modrinth.com/mod/controlify) on 1.21.1 and newer. The menu, mod list, settings, dropdowns, sliders, colour pickers and context menus all work with a controller, and Controlify's button guide shows what each button does
- Controlify's controls screen has "Open OneConfig" and "Edit HUD" actions, which you can also add to its radial menu
- On a controller, B goes back a page, X opens an item's options, and Y turns a mod or a settings group on or off
- The pause menu has a OneConfig button next to Options
- On a controller, the first-launch message points to the pause menu button instead of a key
- The HUD editor works with a controller. The bumpers pick a HUD, the right stick or d-pad moves it, the triggers resize it, and A opens its settings. Start keeps the current HUD selected so the bumpers can add more to it. X opens the HUD menu, where Anchor pins it to another HUD with the d-pad
- API: kit helpers for controller support in custom pages: `isControllerMode`, `Modifier.keyNavigable`, `Modifier.onArrowKeys`, `Modifier.controllerShortcut` and `Modifier.controllerAdjust`. Existing `Modifier.contextMenu` menus open on X with no code changes
- The config menu is reworked. A command palette (Ctrl/Cmd + K, or Search in the sidebar) finds mods, settings, keybinds and pages from anywhere, and page search bars filter the page you're on
- Mod pages have a header menu for copying, pasting and resetting settings, and for opening the mod's own screen
- Settings and keybind pages use collapsible sections, and options that differ from their default are marked
- The Mods page has category tabs with counts, a filter, and sorting by enabled or disabled first
- The Profiles page is redesigned, with zip import, favorites and per-profile keybinds
- The HUD editor's panels are replaced by the Island at the top of the screen, for adding HUDs and presets, searching, and acting on the hovered or selected HUD. It shows keyboard shortcuts while you drag and can shrink to a small pill
- A Start in the HUD Editor preference (off by default) makes the OneConfig keybind open the HUD editor. Click the logo in the middle of the screen to get to your mods
- Undo all in the HUD editor goes back to the layout you had when you opened it, and redo brings it back one step at a time
- Each HUD can have a visibility keybind that shows or hides it without changing its saved setting: while held, as a toggle, or on a quick press
- HUD groups can draw one background around the whole group instead of one per HUD
- Mods can offer several HUDs as one preset card in the HUD library. It adds them all at once in one group, and can add Arrange actions such as Horizontal or Vertical to the group
- HUDs can take up no space while they aren't drawn, so HUDs anchored to them close the gap
- You can reset a whole accordion from its context menu
- API: HUD presets with `HudGroups.registerPreset`, `HudPreset`, `HudPresetLayout`, `HudPresetAction` and `HudPresetArrangement` (experimental)
- API: `HudGroups.hasSingleBackground`, `HudGroups.setSingleBackground`, `HudGroups.isBackgroundTakenOver` and `Hud.groupBackground`
- API: `Hud.collapsesWhenNotShown` and `Hud.isCollapsed`
- API: `HudEditorLauncherButtons` adds buttons to the start or end of the HUD editor's launcher (experimental)

### Changed
- Marked as incompatible with Hotwire versions below 0.9.6.3-beta
- Profile names can no longer end with a dot, which caused the wrong profile to be deleted on Windows
- API: `DesktopHelper` methods now run without AWT and always on a background thread
- API: Deprecated `DesktopHelper.edit`, only kept for binary compatibility. Use `DesktopHelper.open` instead
- API: `OneImage` now closes the files it reads and writes, and throws an `IOException` instead of a `NullPointerException` for unreadable images
- Needs PolyCompose 3.1.0 or newer
- Italic text uses real italic fonts instead of slanted regular text
- Key combos with the Meta key show Cmd on macOS and Win elsewhere
- The HUD editor no longer draws placeholders for vanilla titles and subtitles
- OneConfig keybinds fire on the frame you press them instead of waiting for the next game tick

### Fixed
- Fullscreen mode and resolution are kept when switching Minecraft versions, and Sodium and Cubes Without Borders no longer turn exclusive fullscreen back on at startup
- Merged HUDs stay in place when one of them changes size (#1431)
- Keybinds are no longer saved every frame while FastQuit saves the world (#1429)
- On 1.8.9, OneConfig's Mod Menu entry no longer fails to load, and the UI sound pack works with OSL's resource loader 0.12 (#1427, #1443)
- With wWaypoints 0.9 and newer, the per-type default settings it no longer has are hidden instead of snapping back to Icon (#1428)
- With Gnetum, HUDs draw above the vanilla HUD elements it caches, such as the chat and tab list, instead of under them
- Fixed YAML config and HUD files (including those in shared profiles) being able to create arbitrary Java objects when loaded
- Fixed renaming a profile to only change the case of its name failing on Windows and macOS
- Fixed nested chat text on 1.8.9, such as command error messages, showing in white or losing the formatting it inherits, including when other mods edit it
- Fixed unreadable config files being backed up to the wrong folder when a mod migrated from them, which could overwrite another backup
- Fixed scaled HUDs that can only be resized horizontally ending up wider or narrower than dragged in the HUD editor
- Fixed renaming or deleting a profile folder whose name starts or ends with a space acting on a different profile instead
- Fixed interrupted UI sound downloads leaving behind broken sound files
- Fixed deleted HUDs staying in memory after they had been reset or changed by undo in the HUD editor
- Fixed Hypixel location, party and rank info from a previous connection still being reported to mods after disconnecting
- Fixed options in accordions not being migrated from a mod's old config when another option in the config had the same name
- Fixed a spurious "Command node ... is null" warning being logged when registering annotated commands with aliases
- Fixed unreadable config files being overwritten without a backup when they could not be renamed to `.corrupted`
- Fixed config values holding lists of numbers being reset on load when they mixed small and very large numbers
- Fixed a crash when a mod created its config with aliases, migrations or imported settings after OneConfig had finished loading
- Exporting or cloning the Default profile no longer includes other mods' config files
- Exporting a profile into the profiles folder is now refused, since the archive would be imported and deleted automatically
- Fixed subcommands of annotation-based mod commands doing nothing
- Fixed config and HUD files occasionally being saved broken or cut off (and later reset as corrupted), or loaded with missing values, when several saves or loads overlapped, such as closing the menu right before quitting the game
- Fixed annotation-based mod commands rejecting input when they take more than one argument, and their aliases doing nothing when used on their own
- Fixed toggling chroma or changing its speed on HUDs with merged backgrounds not applying until a HUD moved
- Fixed deleted single-instance HUDs keeping their old settings as their defaults when added back
- Fixed dropdown, radio button and multi-select options with a blank label selecting the wrong value
- Fixed keybinds conflicting with the OneConfig keybind not being unbound again after a launch without their mod reset them, such as ImproperUI
- Fixed HUD positions being lost when the launcher closed the game right after editing them
- Fixed ukulib buttons, such as TierTagger's tier list, replacing the OneConfig menu with an old screen
- Fixed ResourcefulConfig buttons showing as blank squares with no label
- Fixed options that can't be used on this game version overwriting values that other versions sharing the config folder still use
- Fixed config files being reloaded when another mod wrote to its own folder or a file was saved without changes
- Fixed a snapped HUD sliding off its guide when its size changed (#1391)
- Fixed a new HUD sometimes taking the ID, and with it the settings, of an existing HUD or of one whose mod failed to load
- Fixed copied screenshots showing up as text in some Linux clipboard managers on Wayland
- API: `ShutdownEvent` is posted once when the client stops instead of every frame while FastQuit waits on the world save (#1429)
- API: Fixed `WrappingUtils.richCast` failing to convert lists of numbers to boxed number arrays such as `Long[]`, which also prevented config fields of those types from loading
- API: Fixed `OneImage.scale` and `scaleToSize` throwing when an image was scaled to less than 1 pixel
- API: `NetworkUtils.downloadFile` now only replaces the target file once a download has completed, instead of leaving a partially written file behind on failure
- API: Annotation-based command handlers with an unsupported parameter type after the first are now skipped entirely, like those with an unsupported first parameter, instead of being registered and failing when run
- API: Fixed `HypixelUtils.getPartyInfo()` requesting player info instead of party info, so it never reported a party
- API: Fixed `OneImage` flips always throwing, rotations returning a blank image and `uploadToImgur` returning a broken link or `null`
- Screens built with `focusRoot`, such as PolyPlus's lobby and first-launch screens, can be navigated with Tab again. Moving focus into them used to fail with an error
- API: Fixed `MHUtils.invokeCatching` and `invokeExactCatching` passing the arguments as one array instead of spreading them
- API: Fixed event handlers registered from several threads at once getting lost

## [1.9.5] - 2026-11-25

### Added
- API: `HudManager.viewport` draws the HUDs into one part of the window, for mods that show the game in a smaller frame such as a replay editor's preview

### Changed
- Needs PolyCompose 3.0.7 or newer
- Player heads use PolyCompose's skin cache, so mods drawing the same player only load the skin once
- Player heads update when a skin finishes loading late
- API: `PlayerHeads`' skin calls, `PlayerSkinLayers` and `PlayerSkinLayersResult` are deprecated in favour of PolyCompose's `McPlayerFaces`. Mods built against older versions keep working

### Fixed
- On 1.8.9, chat messages that OneConfig converts keep their click events and text hovers (item and entity hovers are still dropped)
- In the HUD editor, pressing on a selected HUD that overlaps others keeps it selected so you can drag it; clicking again without dragging cycles to the HUD underneath
- Mods with compat HUDs no longer show up twice in search
- On 1.8.9, the fullscreen resolution and exclusive fullscreen settings are only restored at startup, so reloading options no longer resets them
- On 1.8.9, turning off UI ambience or closing the menu stops the ambience music instead of leaving a second copy playing

## [1.9.4] - 2026-11-23

### Changed
- The sidebar lays out its entries more tightly and fades its top and bottom edges while you scroll

### Fixed
- Setting files that mods write ahead of their HUDs, such as VanillaHUD's migrated settings, no longer log an error on every launch
- Settings saved while the OneConfig screen was saving on close could fail to save or keep an older value
- Selection rings, hover borders and focus outlines on elements too small to fit them no longer close the screen they're on
- On 1.8.9 with Argentum, the exclusive fullscreen setting now matches the one in options.txt, so it stays the same when you switch versions in OneClient (needs an Argentum release with the new fullscreen API)

## [1.9.3] - 2026-11-23

### Changed
- HUD geometry checks read the cached "use GUI scale" setting instead of reading it again every frame

## [1.9.2] - 2026-11-22

### Changed
- PolyCompose 3.0.3 or newer is required
- HUDs do less work each frame: per-HUD lookups are cached, hover checks are skipped while no screen is open, text HUDs only rebuild their text when it changes, and chat and sound events are skipped when nothing listens for them
- On 1.8.9, a HUD with chroma no longer forces every HUD to redraw each frame
- The mods list does far less work per card while scrolling

### Fixed
- New HUD item icons now show on their first frame
- Sprites from protected server resource packs now load

## [1.9.1] - 2026-11-21

### Added
- HUD groups: group HUDs in the HUD editor so they move, scale and lock together. A HUD locked inside a group stays put within it but still moves with the group
- Selecting several HUDs or a group shows the settings they have in common, and changing one changes it for all of them
- API: `HudGroups`, including `HudGroups.registerDefault` to group a mod's HUDs the first time they all load

## [1.9.0] - 2026-11-21

### Changed
- OneConfig now draws its UI with [PolyCompose](https://github.com/Polyfrost/PolyCompose), which ships as its own mod and replaces the Compose Multiplatform bundle. PolyCompose 3.0.0 or newer is required
- The HUD editor only measures where vanilla HUD elements sit while it is open
- API: The Compose host, renderers, HUD layers, inline canvases, offscreen rendering, screen blur, entity previews and item icons moved from OneConfig to PolyCompose. Mods using them must depend on PolyCompose and use the `org.polyfrost.compose` packages: `InlinePolyCanvas`, `PolyOffscreen`, `ScreenBlur` and `EntityPreview` keep their names, `ComposeHudLayer` and `ComposeHudInput` are now `HudLayer` and `HudInput`, and `PolyItemIcon` is now `McItemIcon`
- API: The `poly-compose` module is gone. Depend on `org.polyfrost:polycompose-core` instead

### Fixed
- API: `Backend.lastSaveFailure()` now also reports failures from `Backend.save(String)`

### Removed
- Removed the `commands` module, which contained no code. If you were explicitly depending on it, you may have to update your build script.
- Removed the `/oneconfig delete` command, which only printed a message and did nothing
- API: Removed `EscapeStack` from the UI module

## [1.8.0] - 2026-11-17

### Added
- New Quick Search UI, toggled by clicking `\` in-game
- Mod toggles are saved per profile
- Mod cards and list entries can be moved with the keyboard: focus one and press Alt+Up or Alt+Down
- Multi-select options have a Select all row
- Deleting a profile now asks you to confirm first
- The Keybinds page opens with a map of your keyboard and mouse. Hover a key to see what it does, or click it to bind something to it. Keybinds that allow it can also take Ctrl, Shift or Alt
- The keyboard map picks up your layout by itself, and you can switch between US, UK, AZERTY, QWERTZ, Dvorak and Colemak
- A list of keyboard shortcuts in the HUD editor. Open it with F1, Ctrl+/ or the button at the bottom of the editor
- Merged HUD backgrounds can blend between different colours with the new Merge with different colours option
- The HUD editor shows where the boss bar, scoreboard, action bar and titles sit, on every version including 1.8.9
- API: The UI kit has enough controls to build a whole mod screen, including select fields, split buttons, dialogs, toasts, grid reordering, progress bars and keycaps
- API: `OneConfigComposeScreen`, HUD layers, inline canvases, offscreen rendering and entity previews for drawing with Compose in your own screens and HUDs
- API: Theme tokens for state colours, typography, spacing, shapes and surfaces, and read-only player preferences such as Reduced Motion
- API: Typed config metadata keys, a tree builder with group enable toggles, self-updating dependencies, share codes and per-profile config migrations
- API: Custom pages that take an argument, typed destinations for `OneConfigUI.open` and read-only mod toggles
- API: HUD styles, borders, cloning, click regions, styled text runs and icons
- API: HUDs can hide or replace vanilla HUD elements, including the crosshair and attack indicator
- API: Attack, place block, player turn and block update events
- API: Keybinds can stay out of Minecraft's controls screen
- API: Notification handles, a warning type and theme colours for notifications
- API: Segmented and pill tabs can slide a pill between options

### Changed
- Every OneConfig screen now uses the same controls, so buttons, menus, fields and tooltips look and behave the same everywhere
- Menus open from the control you clicked, follow the theme's shape and panels, and give keyboard focus back when they close
- Tooltips wait 300 ms before they show
- A disabled option now dims its label and control instead of greying out the whole card
- Number fields drop trailing zeros, so 0.50 shows as 0.5
- Scrolling glides in lists added by mods
- The HUD editor's selection box follows your theme's accent colour
- The HUD editor tells you why two HUDs won't merge. To pull a HUD out of a merged group, hold Ctrl (Cmd on Mac) while dragging it or use its right-click menu
- Measurements and spacing guides in the HUD editor use your accent colour
- Reduced Motion now also applies to page slides, scrolling and the HUD editor
- API: The `Notifications` calls that take a float duration are deprecated in favour of `durationMillis`. Mods built against older versions keep working
- Mod Menu opens OneConfig mod settings faster
- Turning Mount Opacity, LambDynamicLights, Sciophobia, Blur and Block Highlight on or off from OneConfig is faster
- OneConfig asks the GPU for its state less often while drawing
- The colour picker opens lined up with the end of its button
- Options without a title no longer show a placeholder label
- Mod toggles and card types update on every screen at once

### Fixed
- Fixed undo / redo changing all actions taken during a session
- Fixed the keyboard focus ring never showing in the Minecraft themes
- Colours stored inside a config object now load their saved value instead of the default
- The resource reload event no longer fires a second time for server datapack reloads
- Text in the Minecraft font lines up with the pixel grid again instead of bleeding into the next pixel
- Fixed HUDs on 1.8.9 drawing into the wrong framebuffer
- Fixed notifications breaking when a mod sends one from another thread
- Fixed a crash when searching options while the list changes
- Fixed submenus and switches crashing in some layouts
- Fixed compatibility with WalksyLib

## [1.7.1] - 2026-11-12

### Fixed
- Fixed macOS getting stuck in exclusive fullscreen. Exclusive fullscreen is turned off once for existing Mac installs, including ones that share a symlinked `options.txt`
- Fixed the PolyGlass themes flickering on integrated GPUs
- Fixed the menus drawing wrong with Gnetum installed
- Turning off wWaypoints in OneConfig now also hides its toasts

## [1.7.0] - 2026-11-11

### Added
- PolyGlass Dark and PolyGlass Light themes, with real frosted glass behind the menus
- Custom themes. Start from any theme, change it, share it with a code and use it on every profile
- Theme tints and palette themes
- A Sound Theme picker on the Themes page, with Match Theme, OneConfig and Minecraft
- Precision editing in the HUD editor: X and Y fields you can drag or type math into, distances shown while holding Alt, live gap labels, snapping to equal spacing and padding, and a grid you toggle with G
- A Reduced Motion setting that drops sliding, scaling and bouncing from OneConfig's menus and keeps fades
- A new Changelog page that lists every release, and a new Credits page
- Links to a Modrinth version in a changelog open that version's changelog inside OneConfig
- An underline text style for HUDs
- API: A public UI component kit with text fields, menus, tooltips, dialogs, buttons, tabs, player heads, drag-to-reorder lists, an Esc stack and accessibility helpers
- API: A `swatch` option for `@Color` and the Kotlin config DSL
- API: `@Submenu`, which opens a group of options on a page of its own, and `@Primary`, which puts an option on the header row of its accordion or submenu
- API: The horizontal and vertical pivot of a HUD can now be read separately
- API: HUD default positions are now optional
- API: The `relocator` module is no longer part of the public API. It was never meant to be, and we don't believe anyone was using it anyway.

### Changed
- The old PolyGlass theme is now called Polyfrosted
- The GUI and animation settings moved from Preferences to the Themes page. Your saved values carry over
- The sidebar sections can now be folded, the mod list scrolls when it doesn't fit, and Changelog and Credits moved to the info menu next to the notifications bell
- UI sound volume, ambience volume and HUD drag opacity are now set as percentages
- Modifier-only OneConfig keybinds, such as a lone Shift or Ctrl, now open and close the menu when you let go of the key
- Updated open and close sounds for the OneConfig menu
- Mod Menu now lists OneConfig as a single mod instead of a separate "OneConfig (Platform Module)" entry
- The HUD editor's settings panel now has Settings and Display tabs, fits its content and moves off the selected HUD. Style and Layout options sit in folding cards, and OneConfig's blur shows behind the editor
- The Visibility card in the HUD editor stays folded until you change one of its options
- Resizing a HUD now changes its scale instead of its text size
- Turning off an accordion's switch now disables the options inside it
- Every number field now keeps its unit next to the value

### Removed
- API: Removed DevAuth dependency

### Fixed
- Fixed fullscreen settings breaking when switching between Minecraft versions that use GLFW and SDL
- Fixed a rare crash with OneConfig keybinds in the controls screen
- Fixed parts of the OneConfig menus not redrawing after their cached textures expired
- Clicking a toast or dragging a HUD editor panel no longer clicks what is underneath
- Fixed the game crashing on launchers that inject fake mods
- Fixed every page after the first going blank when Animations is turned off
- The menu ambience now fades in when you open OneConfig
- Fixed UI sounds panning with the camera on 1.8.9
- Errors in OneConfig's menus are now logged instead of failing silently
- Fixed HUDs changing size when you change the GUI scale
- Fixed HUD backgrounds not merging when the HUDs use different scales
- Fixed chroma colours drifting out of step between the colour picker, accent colours and HUDs
- Fixed text on colour swatches being hard to read on some colours
- Fixed formatted text, such as coloured mod names, laying out wrong
- API: Fixed Loom logging a large stack trace while remapping OneConfig's sources jar in dependent mods

## [1.6.2] - 2026-11-06

### Added
- Add an API for detecting when HUDs are moved externally

### Removed
- Dropped compatibility with Hypixel SkyBlock mods (Apec, Firmament, Odin, Skyblocker, SkyHanni and other MoulConfig-based mods) on Minecraft versions below 26.1, which can no longer be used to play SkyBlock

### Fixed
- Fix emoji rendering
- Fix rare Vulkan crash
- Fix FPS regression with 3DSkinLayers
- Fix FPS regression with HUDs

## [1.6.1] - 2026-11-01

### Changed
- Number spinners in the HUD editor now keep their unit next to the value
- HUDs that keep failing to update now only log the error once instead of every frame
- Improved performance of Minecraft-font text with a chroma full shadow on 1.21.11 and above

### Fixed
- Fixed legacy HUDs being drawn behind the OneConfig UI outside a world
- Fixed the HUD editor tour picking legacy HUDs
- Fixed rounded corners rendering incorrectly on elements too small for their corner radius
- Fixed the HUD editor tour's highlight breaking for HUDs at the edge of the screen
- Fixed the OneConfig UI closing with a rendering error when a HUD fails to update outside a world, such as Legacy Skyblock's Pet Display on 26.x
- Fixed OneConfig's UI being corrupted with VulkanMod on 1.21.1
- Fixed a crash when opening the OneConfig menu with VulkanMod on 1.21.11
- Fixed the OneConfig menu's background and animations rendering upside down with VulkanMod on 1.21.11 and 26.1
- Fixed toasts and other GUI elements being partially cut off with VulkanMod on 1.21.11 and 26.1
- API: Fixed builds depending on OneConfig for 1.8.9 failing to resolve LWJGL STB natives

## [1.6.0] - 2026-10-30

### Changed
- wWaypoints options that a server has switched off are now shown locked
- API: This release introduces ABI-breaking changes. Please review any uses of Compose or Skia/Skiko APIs in your mods and adjust them accordingly.

### Removed
- Removed Skia/Skiko in favor of our own Compose-based rendering logic
  - Should significantly improve performance in the UI and HUDs

### Fixed
- Fixed uku's Armor HUD compatibility not working on 1.21.11

## [1.5.2] - 2026-10-27

### Fixed
- Fixed getting stuck on title screen panorama with Slipstream and PolyPlus onboarding on 1.21.10 and 1.21.11 on macOS

## [1.5.1] - 2026-10-27

### Fixed
- Fix see through parts of HUDs, such as backgrounds and text edges, looking darker than they should on 1.8.9
- Opening the settings of mods like Bring Blocking Back from the Mods page no longer reopens them over and over until the game crashes

## [1.5.0] - 2026-10-24

### Added
- Add community translations for OneConfig and many other mods
- Sodium is now translated too, using the Translations for Sodium resource pack
- Translators are now credited in the credits screen
- The accent color can now be a gradient. Turn on "Gradient" in the accent color picker and pick a second color
- Add keybinds for switching profiles. Set one on any profile card on the Profiles page. A notification confirms the switch, and you can turn it off in Preferences
- Add a sort control to the Mods page. Keep your own drag order, or sort mods A to Z
- Add a "Full Shadow" option for text HUDs, which outlines the text on every side instead of using a drop shadow
- Add a guided tour of the HUD editor. Replay it any time by right-clicking an empty spot and choosing "Editor Tour"
- Add a Search keybind that jumps to the search bar in the OneConfig menu and HUD editor. In the HUD editor it searches the selected HUD's settings, or the HUD library when nothing is selected
- Add "Select all" and "Deselect all" to dropdowns where you can pick several options
- API: Add an experimental public UI API (`api.ui.v1`) for pages, themes, components, search and keybinds, so mods no longer need OneConfig's internals
- API: Add an API for adding your own sort modes to the Mods page
- API: Add `SliderBounds` so sliders can change their minimum and maximum at runtime
- API: Add opt-in gradient colors with `@Color(gradient = true)`
- API: Add an `@EffectList` option for picking status effects
- API: Add item stack icons for item list options, for item variants such as potions
- API: Add a full width option for options that need the whole row

### Changed
- Move the "Instant search" setting into the Search category
- Better Screens, Render Tweaks and Shake Tweaks now provide their own OneConfig on/off toggle, so OneConfig no longer adds one for them

### Fixed
- Fix the on/off toggle not turning off some mods
- Fix one broken line in your Minecraft options resetting all of your settings
- Fix copy and paste not working on 1.8.9 on Apple Silicon Macs, and copying images on Linux with Wayland
- Fix 1.8.9 settings such as clouds changing after playing a newer version
- Fix the theme and accent color not changing when you switch profiles
- Fix colored text showing without colors in HUDs and in Chat Patches and YACL config screens
- Fix YACL options not updating when another option changes them
- Fix the "HUD is locked" notice appearing on every key press while editing a locked HUD
- Fix a warning being logged for every chat message with transparent colors on newer versions
- Fix notification icons, the HUD editor search bar, item pickers and the mod card on/off indicator not following your theme
- Fix OneConfig's menus failing to show text on Windows when the game is installed in a deeply nested folder
- API: Fix nested annotated commands and handler aliases not being registered

## [1.4.4] - 2026-10-19

### Added
- Add a config entrypoint (`ConfigEntrypoint`) so mods can provide their own OneConfig layout instead of having their original screen extracted
- Add a generic tile picker, used by item list options

### Changed
- Rework header titles and navigation controls
- Rename the "Open original screen" button to "Original menu" and give it an external link icon
- Make popups and dropdowns follow the open/close animation and UI scaling
- Improve config screen extraction and its retry handling for third-party config libraries

### Fixed
- Fix the "All" mod filter chip sometimes being hidden
- Fix mouse buttons staying held after a screen closes or loses focus
- Fix numpad decimal, menu, ISO and JIS keys not being mapped on legacy versions

## [1.4.3] - 2026-10-17

### Added
- Add Range Number option, plus Range Slider and Range Number list options
- Add compatibility for WalksyLib 2.0

### Changed
- Improve HUD rendering performance with better caching
- Tighten up HUD library cards and pack rows, and label them
- Move scrollbars into their own gutters and allow scrolling while hovering them

### Fixed
- Fix duplicating HUDs copying more than the source HUD's values
- Fix accordion header toggles ignoring the option's display state
- Fix certain mods breaking when their Cloth Config save ran outside the Cloth Config screen
- Fix the UI failing to set up its GL context on Java 25+

## [1.4.2] - 2026-10-14

### Added
- Support mod toggles for lambdynamiclights and uku Armor HUD

### Changed
- Allow explicitly added 3rd party master switches to be overriden
- Improve performance with some HUDs

### Fixed
- Fix Simple Voice Chat mod toggle in certain scenarios
- Fix accordion description pushing some of its toggle off the section
- Fix HUD elements set to hide in F3 being hidden even when debug renderers were the only F3 elements currently drawing

## [1.4.1] - 2026-10-12

### Added
- Add the `mod-toggles` API so mods can ship their own toggle through the `oneconfig:toggle` entrypoint
- Add `@MasterToggle` (and `masterToggle()` for KtConfig) to give a OneConfig mod a toggle on its card
- Add proper toggles to hud elements

### Removed
- Remove iconographic from mod toggles

### Fixed
- Fix option display state not updating properly

## [1.4.0] - 2026-10-11

### Added
- Add universal mod toggles

### Fixed
- Fixed config search leaking into HUD Design Studio, causing some options to be unexpectedly hidden
- Fixed the HUD Design Studio's search bar not doing anything

## [1.3.0] - 2026-10-09

### Added
- Added undo and redo to the HUD editor, with rebindable keybinds
- Added a Hidden category to the mods list, with a toggle on each mod card to hide it
- Added value formatters to number and slider options (`ValueFormatter`, available on the annotations, `KtConfig` and the config DSL)
- Added a favorite color to themes, used by the favorite star
- Bundled the Windows arm64 Skiko runtime

### Changed
- Improved mod card dragging: cards now follow the cursor smoothly, and auto scroll speeds up the longer you hold near an edge
- Updated Compose to 1.13.0-alpha02 and Skiko to 0.154.0, now built from upstream
- Marked as incompatible with PolyPlus versions below 1.2.49

### Fixed
- Fixed the wrong mod card being picked up while cards are animating or overlapping
- Fixed mod cards dropping into the wrong slot after a quick release
- Fixed a held mod card not being picked up when scrolling, and opening after it was scrolled
- Fixed the last favorite being unfavorited when dropped
- Fixed mod cards sliding in from off-screen
- Fixed the mods grid scrolling on its own when its cards reorder
- Fixed the missing scrollbar padding in the mods grid
- Fixed options sharing display state with other options that compare equal
- Fixed clicks being treated as drags in the HUD editor
- Fixed HUDs excluded from merging dragging their neighbors along
- Fixed HUD editor outlines not redrawing when the GUI size changes
- Fixed rendering corruption on Vulkan
- Fixed framebuffers being rebound too late when restoring GL state on 1.8.9
- Fixed scroll wheel speed on 1.8.9

## [1.2.22] - 2026-10-06

### Changed
- Improved search results by including aliases

### Fixed
- Fixed Wayland support when using BlazeSDL

## [1.2.21] - 2026-10-05

### Changed
- use Steve as the fallback player head

### Fixed
- fix ambience leaking through oneconfig ui
- fix YACL compat
- stop minecraft font glyphs bleeding into the next atlas cell

## [1.2.20] - 2026-10-04

### Fixed
- Fixed range slider option labels in the HUD editor being squeezed to one character per line

## [1.2.19] - 2026-10-04

### Removed
- Removed player head border

### Fixed
- Fixed add HUD pill not being clickable
- Fixed background blur clipping

## [1.2.18] - 2026-10-03

### Changed
- Split resource packs between 1.8 and modern
- (1.8) use GlStateManager for item atlas projection and viewport restore

## [1.2.17] - 2026-10-03

### Fixed
- Fix settings being lost on 1.8.9 (again)
- Fix hidden options being included in UI

## [1.2.16] - 2026-10-03

### Fixed
- Fix settings being lost

## [1.2.15] - 2026-10-03

### Added
- Added scrollbar and mod icon rounding values to themes, bringing the Minecraft theme closer to its intended look

### Changed
- Mod category chips can now be deselected, and only categories that have mods are shown

### Fixed
- Fixed Poppins text spacing, newlines and alignment in HUDs
- Fixed scrollbar shape not re-applying
- Fixed audio ducking when switching between the PolyGlass and Minecraft themes
- Fixed audio ducking when switching between the HUD editor and the OneConfig screen

## [1.2.14] - 2026-10-02

### Added
- Added scrollbar and mod icon rounding values to themes, bringing the Minecraft theme closer to its intended look

### Changed
- Mod category chips can now be deselected, and only categories that have mods are shown

### Fixed
- 1.8.9: Fixed FPS regression for mesa drivers
- Fixed Poppins text spacing, newlines and alignment in HUDs
- Fixed scrollbar shape not re-applying
- Fixed audio ducking when switching between the PolyGlass and Minecraft themes
- Fixed audio ducking when switching between the HUD editor and the OneConfig screen

## [1.2.13] - 2026-10-02

### Fixed
- 1.8.9: Fixed expensive GL state capture reducing performance

## [1.2.12] - 2026-10-02

### Fixed
- run profile switches on correct thread

## [1.2.11] - 2026-10-02

### Fixed
- fix unknown options being wiped in 1.8

## [1.2.10] - 2026-10-02

### Changed
- Improve performance by optimizing x/y get/sets
- Replace native confirmation dialogs with Compose confirmations

### Fixed
- Use SDL dialogs on Minecraft 26.3
- Fire ScreenOpenEvent for all screen changes on 26.2+
- Restore previous framebuffer after render target changes
- Redraw menu HUDs after add or delete

## [1.2.9] - 2026-09-30

### Changed
- replace opening behavior with a remember last page dropdown

### Fixed
- fix missing config settings overwriting
- pause text input while a cached Compose screen is closed
- fix out of main thread config watcher updates

## [1.2.8] - 2026-09-29

### Added
- Added proper compatibility for Meowdding HUDs rather than detecting them all as SkyCubed HUDs
- Add support for a lot more options in config compat layers
- Add parity to Java API for KtConfig / Kt DSL config API

### Changed
- Dropped 1.21.11 support and added 26.2 support for Meowdding HUDs
- The HUD editor now suggests installing EvergreenHUD when no mods providing HUDs are installed
- Improved HUD rendering performance alongside legacy and compat HUDs (such as VanillaHUD), which no longer make every other HUD redraw whenever they change size
- Bump Compose
- Keep and restore search across reopen and navigation
- Run Compose RectManager dispatch on the client thread

### Fixed
- Fixed Skysoft 0.1.30+ settings not appearing in OneConfig
- Fix rebinding keybinds that start unbounded

## [1.2.7] - 2026-09-25

### Fixed
- vulkan fixes

## [1.2.6] - 2026-09-24

### Added
- add `shouldShow` API for HUDs

### Changed
- Measure item count text width with real Skia font renderer

### Fixed
- Fix Wayland issues on 1.8

## [1.2.5] - 2026-09-23

### Fixed
- correct Vulkan offscreen barriers and submission order
- stop grayed out keybinds from not being grayed out in keybinds list

## [1.2.4] - 2026-09-21

### Fixed
- Fixed offscreen HUDs being glitched with Gnetum

## [1.2.3] - 2026-09-21

### Fixed
- fixed gl context not being created on wayland/egl

## [1.2.2] - 2026-09-20

### Changed
- optimize item icon rendering
- HUD preview improvements
- the game is now paused while the HUD editor is open
- moved UI warm-up to startup, removing the first-open stutter

### Fixed
- fixed duplicate padding on accordion options
- fixed SkyCubed HUD placement before overlay bounds are available

## [1.2.1] - 2026-09-17

### Removed
- remove ui scaling config

## [1.2.0] - 2026-09-15

### Added
- Added support for Minecraft 26.3

### Fixed
- Fixed conflicting keybind handling always using Right Shift instead of the actual OneConfig open keybind
- Fixed notifications not being clickable on macOS Retina and possibly other HiDPI setups

## [1.1.17] - 2026-09-10

### Changed
- Improve notification performance

### Fixed
- Fix minor bugs

## [1.1.16] - 2026-09-10

### Changed
- Disable mod card placement animation on window resize

### Fixed
- Fix rounded corners having weird colors
- Prevent opening animation flicker

## [1.1.15] - 2026-09-07

### Added
- Add uku's Armor HUD compat

## [1.1.14] - 2026-09-06

### Changed
- release search focus after warm up

### Removed
- Remove onboarding

## [1.1.13] - 2026-09-05

### Added
- Add support for mouse binds
- Add ukulib config support

### Changed
- Significantly improve OneConfig performance
- Update Compose, Skiko

## [1.1.12] - 2026-09-02

### Fixed
- Fix rare crash with Compose

## [1.1.11] - 2026-09-02

### Added
- Prepare SDL support for keybind and window handling.
- API: Added `TextInputFocus`, `Modifier.trackTextInputFocus`, and `KeybindHelper.firesWhileTyping` for controlling whether keybinds fire while typing.
- API: Added `OneConfigKeybindAdapter` and the `KeybindCodec` interface.
- API: Added `PRESSED`, `RELEASED`, and `REPEAT` constants to `KeyInputEvent`, and `PRESSED` and `RELEASED` to `MouseInputEvent`.
- API: Added key code, mouse button, and name lookups to `Keys`.
- API: Added `PolyComposeHost.frameWithReport`.

### Changed
- Keybinds no longer fire while you are typing in a text field.
- Uncapped the main menu frame rate to your refresh rate plus 60.
- Updated Skyblocker HUD compatibility for Skyblocker 6.10.0, which rewrote both the fancy status bars and the tab HUD widgets.
- Hidden RConfig configs, categories, and entries are now hidden in OneConfig as well.
- Improved HUD performance by only invalidating the redraw cache on HUD-relevant state changes.
- Raster icons are now decoded off the render thread.
- Dropdowns now open on whichever side has more space.
- OneConfig now reopens smoothly while it is still playing its close animation.
- Pages without an animation now open immediately.
- Clicking the page you are already on no longer renavigates.

### Removed
- Removed the global HUD toggle.
- API: Removed `HudManager.masterHudEnabled`.

### Fixed
- Fixed a ConcurrentModificationException when rendering HUDs.
- Fixed title screen panorama rendering on versions below 1.21.8.
- Fixed OneConfig not opening from the title screen in development environments.
- Fixed the TickEvent injection target.
- Fixed the world unload event.
- Fixed pixel grid scaling on smaller resolutions.
- Fixed notification toast rendering.
- Fixed chat receive event handling.
- Fixed sidebar behavior.

## [1.1.10] - 2026-08-22

### Fixed
- Fixed more compat huds issues

## [1.1.9] - 2026-08-22

### Fixed
- Fixed compat HUDs breaking after relaunch

## [1.1.8] - 2026-08-21

### Fixed
- Fixed HUDs breaking when the window is resized.

## [1.1.7] - 2026-08-21

### Added
- Added centralized search corpus and search providers.
- Added Stella mod compatibility.
- API: Added back the `renderMode` API.

### Changed
- Improved profile management, including fixes for profile switching, exporting on macOS, and HUD profile switching.
- Rewrote the custom GUI scale option and improved pixel grid snapping/scaling.
- Reimplemented Hypixel detection via the official Mod API.

### Removed
- Dropped layered mappings and cleaned up dependencies.

### Fixed
- Fixed a ton of YACL compatibility issues.
- Fixed keybind combos being allowed for Minecraft keybinds.
- Fixed sound duplicating when switching themes.
- Fixed item list and draggable list scroll issues.
- Fixed slider arrows not disabling at limits.
- Fixed initial radio button animation.
- Fixed action bar HUD using window bounds.
- Fixed HUD flicker when opening/closing OneConfig.
- Fixed offscreen legacy HUD rendering across 1.21.
- Fixed Mod Menu config button and mod hierarchy.
- Fixed EffectTimerPlus crash recovery.

## [1.1.6] - 2026-08-07

### Added
- Added a range slider config option for picking a minimum and maximum value.
- API: Added the `@RangeSlider` config annotation
- API: Added `Hud.keepBgWhenHidden`

### Changed
- HUDs can now keep their background visible while hidden.

### Fixed
- Fixed the search results screen crashing when HUD mod cards matched.

## [1.1.5] - 2026-08-07

### Changed
- Re-enabled Firmament HUD compatibility

### Fixed
- Fixed config overwriting
- Fixed crashes from mixins

## [1.1.4] - 2026-08-06

### Added
- Added an item list config option for picking and reordering items.
- API: Added the `@ItemList` config annotation and `Visualizer.ItemListVisualizer`
- API: Added `ModCardType`, `ModCardTypes`, and `ModCardTypeResolver` for registering and resolving mod card categories
- API: Added `HudManager.pendingAdd` and `HudManager.getRevision`
- API: Added `TextHud.DateTime` constructor overloads taking an explicit id

### Changed
- HUDs now show up as mod cards, grouped by type with collapsible sections.
- Merged HUDs now keep rows flush when a HUD resizes.

### Fixed
- Fixed HUDs not being isolated per profile.
- Fixed mixins related crashes.

## [1.1.3] - 2026-08-06

### Added
- API: Added `Hud.selfAnchorPoint` (with `setSelfAnchorPointKeepingPosition`) and an `anchorTo` overload that takes the anchored HUD's own anchor point
- API: Added `Hud.effectiveAnchorParent`, `Hud.effectiveAnchorPoint`, `Hud.effectiveSelfAnchorPoint`, and `Hud.isMergeAnchored` for reading resolved anchoring state
- API: Added `HudManager.mergeGroupOf`, `HudManager.setMergeExclusions`, and `HudManager.drawMergedBackgrounds` for working with merged HUD groups
- API: Added `NotificationsManager.ensureInitialized`
- API: Added `ScreenPlatform.showMessage`

### Changed
- Merged HUDs now move as a single group

### Fixed
- Fixed a rare JVM crash with Vulkan
- Fixed Compose rendering breaking on window resize
- Fixed the extra space between a text HUD's prefix, value, and suffix
- Fixed several crashes around screen handling, mod compatibility, and config loading

## [1.1.2] - 2026-08-04

### Added
- API: Added `Hud.canMergeBackground`, which HUDs override to opt in or out of having their background fused with neighbouring HUDs (defaults to `true` for `TextHud` only)
- API: Added `Hud.hudBackground`, which applies the HUD's background to a modifier unless it is turned off or already drawn as part of a fused shape

### Changed
- Minecraft theme text is now scaled to sit closer to the pixel grid
- API: `Hud.bgMerged` is now publicly readable so custom HUDs can skip drawing their own background while it is fused

### Fixed
- Fixed merged HUD backgrounds being drawn twice behind custom HUDs

## [1.1.1] - 2026-08-04

### Added
- HUDs can now be anchored to points on other HUDs, so they move together
- Neighbouring HUDs can now merge their backgrounds into one, optionally diagonally
- Added a favorites category to the mods list
- Padding options now have icons showing which side they affect
- The OneConfig screen can now be closed with the keybind that opens it
- API: Added HUD anchoring on `Hud`: `anchorTo`, `clearAnchor`, `isAnchored`, `anchorChainContains`, `anchorPointX`/`anchorPointY`, and the `anchorParent`, `anchorTargetId`, `anchorPoint`, `anchorOffsetX`/`anchorOffsetY` accessors
- API: Added `Hud.mergeBackground` and `Hud.mergeDiagonally` for merging backgrounds with neighbouring HUDs
- API: Added `HudManager.instanceById` for looking up a HUD instance by its id
- API: Added `TextHud.decorate` for applying prefix, suffix and brackets to a line

### Changed
- The menu now closes promptly and gives the cursor back sooner

### Fixed
- Fixed the HUD bar being drawn underneath HUD contents
- Fixed OneConfig keybinds also firing their vanilla Minecraft action
- Fixed the keybind editor not closing when close animations are turned off
- Fixed the HUD library scrollbar changing size as you scroll
- Fixed chat messages being dropped when they could not be converted for listeners

## [1.1.0] - 2026-08-03

### Added
- You can now select multiple HUDs at once, either by holding shift or by dragging a box around them
- Added copy, cut, paste, duplicate, select all, lock, reset and delete to the HUD editor, with keybinds you can change
- Added a setting to hide every HUD at once without turning them off individually
- The HUD editor menus now show the keybind for each action, which you can turn off
- Text HUDs can now be wrapped in square brackets
- OneConfig can now reopen the HUD editor instead of the main menu if that's where you left off
- API: Added `HudManager.masterHudEnabled` for globally toggling HUD rendering
- API: Added `TextHud.brackets`, wrapping the finished line with brackets
- API: Added `KeybindUtils` with `getActionModifier` and `isActionModifierPressed`

### Changed
- The menu is faster to open and smoother to use

### Fixed
- Fixed chat messages not being picked up by mods that listen for them
- Fixed OneConfig menus showing through other mods' screens
- Fixed see-through HUDs on 1.21.11 and below

## [1.0.14] - 2026-08-02

### Added
- HUD design studio now supports growth anchors, HUD locking and hiding with F1
- Mod cards can be favorited, sorted alphabetically and reordered by dragging
- Added new option types: two-thumb range slider, inheritable slider, and ordered number chain
- Keybinds can now be kept out of the Minecraft controls screen
- Option text is now automatically translated where translation keys are used
- Added compatibility layers for Kaleido and wWaypoints
- Mod version is now shown in the mod info tooltip, and the OneConfig version in the credits menu
- API: Added `OneConfigUI.open`/`createScreen` overloads that take a route to open the UI on a specific page
- API: Added `HudAnchor` and growth anchor accessors on `Hud`, plus `Hud.canDelete`
- API: Added `Property.Display` with display listeners, and `Property.isImmutable`
- API: Added `PolyColor.withChroma` for deriving chroma variants
- API: Added `isGuiHidden` and `guiWidth`/`guiHeight` to the platform screen API

### Changed
- HUD editor state is now restored when reopening it
- API: `PolyColor` constants now hand out a separate instance each time to avoid mutating a shared instance

### Fixed
- Fixed the cursor not being hidden on Wayland
- Fixed various UI issues with contrast, scrollbars, GUI scaling, disabled options and page restoration
- Fixed HUDs going missing from the HUD library, and crashes when legacy HUDs change while rendering
- Fixed MoulConfig compatibility on mods that relocate it

## [1.0.13] - 2026-07-29

### Added
- Added ability to change UI glow alpha

### Changed
- HUD add menu now is opened by default and contains all the HUDs in one scroll box

### Fixed
- Fixed TinyFD-related API issues
- Fix more text-wrapping issues

## [1.0.12] - 2026-07-28

### Added
- Added "Show in Chat" toggle to huds

### Changed
- HUD designer chrome now slides out of view while dragging
- Unlocked HUDs are now prioritized when picking overlapping HUDs
- HUDs now remain visible in the HUD editor when "Show in GUIs" is off
- "Reset all to default" now also restores all HUD settings
- Right Shift keybinds from newly installed mods are now automatically unbound (if you set it back it won't be unbound again)
- Odin's conflicting Click GUI keybind is now automatically unbound the first time you launch with it (if you set it back it won't be unbound again)

### Removed
- Removed date and time HUDs outside development environment (use EvergreenHUD instead)

## [1.0.11] - 2026-07-28

### Changed
- Use new DataStorage repo for 3rd party mod categorization
- Make main menu FPS sampler not account for unfocused FPS

## [1.0.10] - 2026-07-28

### Changed
- Significantly improve HUD / font performance

## [1.0.9] - 2026-07-26

### Fixed
- Stop notification click always firing

## [1.0.8] - 2026-07-26

### Added
- Support for WalksyLib and MidnightLib

### Fixed
- Fix compat with Gnetum
- Fix crash with null tree ids with Mod Menu

## [1.0.7] - 2026-07-24

### Removed
- Remove window blur to improve performance

### Fixed
- Fix obscure Vulkan GPU corruption
- Fix rendering with Wayland

## [1.0.6] - 2026-07-23

### Fixed
- Fix window size calculations

## [1.0.5] - 2026-07-23

### Fixed
- Fix compat with Sodium Extra's Reduce Resolution with Vulkan

## [1.0.4] - 2026-07-22

### Added
- Add ability to lock HUDs
- Add main menu FPS sampling event

## [1.0.3] - 2026-07-20

### Fixed
- Fix crash when F3 + T in UI
- Fix window padding not working on small GUI scales

## [1.0.2] - 2026-07-19

### Changed
- Optimize layout performance further

### Fixed
- Fix compatibility layers not parsing on the first time
- Fix YACL config compat not working half the time

## [1.0.1] - 2026-07-17

### Removed
- Remove feedback page

### Fixed
- Fix HUD rendering out of world in the edit HUD menu
- Fix legacy HUDs not rendering in OneConfig UI

## [1.0.0] - 2026-07-16

### Added
- Drag HUD elements directly in the OneConfig UI
- Open the HUD editor from the OneConfig UI with Right Shift
- Add a "hidden" toggle for HUD elements

### Changed
- Various performance improvements
- Always draw boxes around HUD elements in the HUD editor (#758)
- Load profiles asynchronously and stop copying the whole config folder

### Fixed
- Fix ModMenu compat on 26.2
- Fix various font renderer bugs (#753)
  - Should work much more reliably and for all MC-supported characters
- Fix the GUI Scale setting being unreadable in the HUD designer (#756)
- Fix the "OneConfig (Platform Module)" mod card occasionally appearing (#754)
- Fix single-instance HUDs showing up in the HUD drawer (#755, #739)
- Fix HUDs always resetting to 0,0 (#746)
- Fix OneConfig keybinds not being changeable through the vanilla Controls menu on 1.21.1-1.21.8 (#737)
- Fix original compat mod screens not saving config values
- Fix various Skyblocker issues

## [1.0.0-beta.7] - 2026-07-10

### Added
- Drag HUD elements directly in the OneConfig UI
- Open the HUD editor from the OneConfig UI with Right Shift
- Add a "hidden" toggle for HUD elements

### Changed
- Various performance improvements
- Always draw boxes around HUD elements in the HUD editor (#758)
- Load profiles asynchronously and stop copying the whole config folder

### Fixed
- Fix ModMenu compat on 26.2
- Fix various font renderer bugs (#753)
  - Should work much more reliably and for all MC-supported characters
- Fix the GUI Scale setting being unreadable in the HUD designer (#756)
- Fix the "OneConfig (Platform Module)" mod card occasionally appearing (#754)
- Fix single-instance HUDs showing up in the HUD drawer (#755, #739)
- Fix HUDs always resetting to 0,0 (#746)
- Fix OneConfig keybinds not being changeable through the vanilla Controls menu on 1.21.1-1.21.8 (#737)
- Fix original compat mod screens not saving config values
- Fix various Skyblocker issues

## [1.0.0-beta.6] - 2026-07-04

### Added
- Add VulkanMod support
- Add BlazeSDL support
- New translation API
- Add all vanilla Minecraft keybinds to OneConfig keybinds
- Add missing options to KtConfig, including transformed and observable entries
- Add ModMenu entries

### Changed
- Make profiles support keybinds and all mods, even compat mods
- Dispatch ServerJoinEvent once the play connection is established (#694)
- Reset config on corrupt data and improve tree overwrite resilience
- Slow down chroma speed

### Removed
- Stop including Compose Multiplatform in the JAR

### Fixed
- Fix keybinds not unbinding
- Fix keybind infinite recursion StackOverflowError between OneConfig and kryptconfig (#688)
- Fix LegacyHud editor issues (#686)
- Fix Minecraft theme having rounded corners (#712)
- Fix Fabric API dependency issues (#721)
- Fix non-daemon threads delaying Minecraft shutdown on 26.2 (#722)
- Fix FrameBufferEvent and ChatSendEvent mixins (#719)
- Attempt to fix Sodium Extra resolution scaling
- Fix various profiles issues
- Fix theme consistency in many places
- Properly dispose Compose in certain situations

## [1.0.0-beta.5] - 2026-06-25

### Added
- Introduce new categories
  - Performance, Visuals, HUD, Utility
- Add a new third-party mod category list
  - This is a list of mods that we assign to categories based on their functionality
- Add description tooltips to Accordions and HUD settings
- Add HUD snapping
- Add HUD arrow keys to move the HUD
- Implement notifications center
- Add multi-key (chord) keybinds (#676)
- Show keybind conflicts in the keybinds screen (#675)

### Changed
- Put external mod keybinds in OC Keybinds GUI
- Make OneConfig key binds display in Minecraft key binds menu
- Optimize some dev utilities
- Move HUD settings/delete icon inside the HUD
- Round non-SVG icons automatically (#659)
- Set default step size to 1f (#682)
- Improve DesktopHelper utils and reliability

### Fixed
- Fix duplicate mod card when a mod has both OneConfig and Mod Menu config support (#663)
- Fix various issues with KtConfigs (#683, #685, #684)
- Fix `@Include` fields showing in config menu (#681)
- Fix UI clipping sidebar (#665)
- Fix UI keybind working in other GUIs
- Fix `HudManager#isEditing` not updating properly
- Fix HUD resizing not being correctly proportional to mouse drag (#662)
- Fix slider text glitching out in HUD designer/settings (#667)
- Fix MultiSelectDropdown not saving (#664)
- Fix chroma UI accent color not working (#642)
- Fix subcategories not being displayed as accordions in Cloth Config (#639)
- Fix YACL compat not using min/max values (#669)
- Fix hidden/test configs not being excluded from global search results (#679)

## [1.0.0-beta.4] - 2026-06-18

### Fixed
- Fix test HUD being included by accident

## [1.0.0-beta.3] - 2026-06-17

### Changed
- Bumped 26.2 from rc to stable

### Fixed
- Fix multiline mc style text not working.
- Fix an issue that caused most dropdowns to be empty.
- Fix showing alpha slider for all color options.

## [1.0.0-beta.2] - 2026-06-15

### Added
- Add `oneconfig` as a modid alias
- Warn when slider step is larger than its range

### Changed
- Improve support with Dandelion (Skyblocker)
- Update modern theme sounds
- Update Minecraft theme icons
- Update our 26.2 build to 26.2-rc.2

### Fixed
- Fix font letters randomly disappearing
- Fix translated text being lowercase
- Fix clipboard not working on Windows/Linux
- Fix not being able to move legacy HUDs
- Fix mouse input event

## [1.0.0-beta.1] - 2026-06-08

### Added
- Initial release

## [0.2.2] - 2023-02-05

### Added
- Add 1.12.2

### Changed
- Update wrapper
