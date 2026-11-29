Item Text Overlays
- Overall roll marker now displays a crimson star when an item is defective

Powder Special Bar Overlay
- The overlay is now a recreation of the vanilla powder overlay
  - Functions can be used to recreate the original bar
- Display Original Powder Bar config is now off by default

Functions
- Character Functions
  - `powder_special_element` returns the element of your powder special
    - Return type: `String`

Fixes
- Fix health/s and mana/s status effects not being listed
- Fixed issues with auto attack stopping when a spell cast fails
- Fixed some cases where the settings screen can crash
- When sharing an item in the player trade menu it will no longer try to scan pages 2 & 3 of the item
  - Sharing armor during raids and lootruns is still broken, but should be supported in an upcoming Wynncraft patch
- Fixed the leaderboard_position and xp_overflow functions crashing if player API info had not been retrieved
- Health potion blocker now ignores extra health
- Fixed crafted consumable items duration sometimes not being parsed when sharing in chat
- Fixed the health/s stat not showing on crafted consumable items
