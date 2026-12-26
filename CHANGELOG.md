This release features a large overhaul to the way map related features work known as MapData

As much of the codebase changed with this overhaul, some changes may be missing from this changelog

Beacon Beam & Waypoint Distance
- Merged features into World Markers

Category Manager
- This screen allows you to customize how map locations, areas and paths appear on the map/minimap or via in-world rendering
- Map Locations include but are not limited to: Label, description, label color, label visibility, icon, icon color, icon visibility, has marker, marker min/max distance and beacon color
- Map Areas include but are not limited to: Label, description, label color, fill color, border color and border width
- Map Paths include but are not limited to: Label, description, label color, path texture, world path color, path fill color and path border color
- Every default map location that Wynntils shows is part of a category, using the category manager you can customize how each map location looks

Guild Map
- Improved performance when many territories are rendered
- New config Show Queue Time, should the fastest queue time of a territory be shown when hovering over it, default enabled
- New config Show Predicted Stats, should the predicted tower stats of a territory be shown when hovering over it, default enabled
- New config Show Predicted Defences, should the predicted defence upgrades of a territory be shown when hovering over it, default enabled
- New config Show Predicted Bonuses, should the predicted bonuses of a territory be shown when hovering over it, default enabled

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
  - Players provider and cateogry can now be used for this
- Combat locations now display their level by default underneath their name
- Quest areas no longer display unless you are at those areas
  - The main map region, realm of light and the void are the only areas that always render

Minimap
- Improved performance when using circle minimap mask
- New config Render Territories, render territories on the minimap, default disabled
- Removed render remote player configs
  - Players provider and cateogry can now be used for this

Provider Manager
- This screen allows you to enable which types of built in map locations are enabled and import your own local or remote providers
- Built in providers are what provide Wynntils features with map locations, such as custom waypoints, lootrun beacons, content beacons, loot chests and combat locations
- Local providers are JSON providers stored locally on your device, the local provider folder can be opened from this screen
- Remote providers are downloaded on launch/on refresh, these are hosted online allowing for updates to be downloaded automatically

Lootrun Command
- Removed command

Map Command
- Removed poiProvider arguments
  - Replaced with local and remote providers
- Added path and provider arguments

Visit the Wynntils GitHub wiki for more details on MapData
