Auto Apply Resource Pack
- Old pack versions are no longer listed in the resource pack selection
- The position of the preloaded pack in the resource pack order now stays the same between updates
- The preloaded pack can now be moved immediately after a new update without requiring a relog

Guild Map
- Territory data is now fully sourced from the API by default so it should now be more accurate
- Removed hybrid mode button
  - Data source is now decided by the territory core config
- When the territory source is set to advancement the time held is unavailable

Item Lock
- New config Block Offhand Slot, prevents placing items in the offhand slot, default enabled

Territory Management Screen
- Added buttons to both the map and list screens to swap between the different screen types

Territory core component Lookup API Info config changed to Territory Source for where the territory info should come from, API or advancements. When using advancements the mod will now do 1 lookup of the API on launch to get territory locations

Fixes
- Fix bank quick jump button text not being colored
- Fixed cases where party management screen can crash
