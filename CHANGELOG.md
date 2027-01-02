Updated to Minecraft 26.4 and 26.4.1

(Fabric only) Updated required Fabric version to 0.20.1

NeoForge support has been dropped due to NeoForge incompatibility with the Wynncraft resource pack

This release features a large overhaul to the way map related features work known as MapData

As much of the codebase changed with this overhaul, some changes may be missing from this changelog

Auto Apply Skill Points
- New feature, adds a button to the compass menu to automatically apply the skill points needed for your current equipment, enabled for default, lite and minimal profiles

Beacon Beam & Waypoint Distance
- Merged features into World Markers
  - Not all configs from the previous features still exist, most of the functionality is now configurable through the Category Manager with much more customization available

Build Loadouts
- The screen now scales itself down if it would not fit with the current GUI scale
- Added support to import build loadouts from WynnBuilder links, this can be done from the new loadout button when a WynnBuilder link is copied to your clipboard
- Added a button to existing loadouts to open in WynnBuilder
- Changed the visual style of the button in the compass menu, the Auto Apply Skill Points and Character Info Indicator features are also included in this new style

Category Manager
- This screen allows you to customize how map locations, areas and paths appear on the map/minimap or via in-world rendering
- Map Locations include but are not limited to: Label, description, label color, label visibility, icon, icon color, icon visibility, has marker, marker min/max distance and beacon color
- Map Areas include but are not limited to: Label, description, label color, fill color, border color and border width
- Map Paths include but are not limited to: Label, description, label color, path texture, world path color, path fill color and path border color
- Every default map location that Wynntils shows is part of a category, using the category manager you can customize how each map location looks

Character Info Indicator
- Made a sub-feature of Build Loadouts, changed button style and location

Crafted Preview
- New feature, displays a preview tooltip to the side of the crafting station UI of what the crafted item will look like, enabled for default and lite profiles

Custom Trade Market Results Screen
- Removed feature, been broken for too long

Enhanced Streamer Mode
- Added a keybind for the reveal tooltip functionality, by default this is R rather than the original space
  - Minecraft now supports keyboard navigation of UI and the space key acts as a left click which cannot be rebound, breaking this original keybind

Guides
- Weapons no longer render their 3D models, improving performance

Guild Map
- Improved performance when many territories are rendered
- New config Show Queue Time, should the fastest queue time of a territory be shown when hovering over it, default enabled
- New config Show Predicted Stats, should the predicted tower stats of a territory be shown when hovering over it, default enabled
- New config Show Predicted Defences, should the predicted defence upgrades of a territory be shown when hovering over it, default enabled
- New config Show Predicted Bonuses, should the predicted bonuses of a territory be shown when hovering over it, default enabled

Hide Tripwires
- Removed feature, issue between Sodium and the Wynncraft resource pack has been fixed

Item Compare
- Changed the default keybind for hold to compare from numpad enter to numpad period
  - Minecraft now supports keyboard navigation of UI and the enter keys acts as a left click which cannot be rebound, breaking this original keybind

Item Screenshots
- Saving to clipboard is now support on MacOS and Linux running Wayland

Lootrun
- Removed feature, logic moved to map paths

Main Map
- Removed zoom configs
  - Edit the respective categories to modify map location zoom levels
- Removed auto waypoint chests config
  - All chest tiers are now always recorded
- Removed min tiers for auto waypoint config
  - Loot chests category can now be used for customizing which tiers are shown on the map
- Removed render remote player configs
  - Players provider and category can now be used for this
- Combat locations now display their level by default underneath their name
- Quest areas no longer display unless you are at those areas
  - The main map region, realm of light and the void are the only areas that always render

Minimap
- Improved performance when using circle minimap mask
- New config Render Territories, render territories on the minimap, default disabled
- Removed render remote player configs
  - Players provider and category can now be used for this

Player Pings
- Redesigned wheel to feature icons for ping types and more clearly display selected type and usage
  - A one time popup will now display explaining how viewing players now works the first time you open the wheel
- Removed button style configs
- New config Wheel Mode, how should an option in the interaction wheel be selected. Click keeps the wheel open until you click an option. Hold keeps the wheel open while the keybind is held, and selects the hovered option when it is released, default Hold
- Ping chat message will now mention player name if the ping targeted a specific player
- Added a new marker style Wheel Icon, set this as default
- Added a new map provider for player pings so they will display as temporary markers unless the ping is visible from current location

Profession Highlight
- Button now renders to the left of crafting stations if crafted preview feature is enabled

Provider Manager
- This screen allows you to enable which types of built in map locations are enabled and import your own local or remote providers
- Built in providers are what provide Wynntils features with map locations, such as custom waypoints, lootrun beacons, content beacons, loot chests and combat locations
- Local providers are JSON providers stored locally on your device, the local provider folder can be opened from this screen
- Remote providers are downloaded on launch/on refresh, these are hosted online allowing for updates to be downloaded automatically

Territory Management Screen
- Net production is now always displayed

Toggle Warning
- New feature, warns you when disabling Wynncraft features with /toggle that break Wynntils functionality, enabled for default, new player, lite and minimal profiles

WynnBuilder Link Preview
- New feature, shows a tooltip with the build when hovering over WynnBuilder links in chat, enabled for default, new player, lite and minimal profiles

Wynncraft Pause Screen
- Changed the character selection and hub buttons to be icon buttons rather than text

Build Command
- export argument, generates a WynnBuilder link for your current build

Lootrun Command
- Removed command

Map Command
- Removed poiProvider arguments
  - Replaced with local and remote providers
- Added path and provider arguments

Visit the Wynntils GitHub wiki for more details on MapData

Fixes
- Fixed party info not syncing when joining a party in the same world
- Fixed screenshot tooltip being briefly visible when taking an item screenshot
