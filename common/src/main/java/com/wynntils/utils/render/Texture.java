/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.utils.render;

import net.minecraft.resources.Identifier;

// If a texture is currently in a specific category but you want to use
// it elsewhere, please move it to a more appropriate location
public enum Texture {
    // region Ability Cooldowns
    ARCANE_SPEED("ability_cooldowns/arcane_speed.png", 18, 18),
    ARMOUR_BREAKER("ability_cooldowns/armour_breaker.png", 18, 18),
    BAKALS_GRASP("ability_cooldowns/bakals_grasp.png", 18, 18),
    BAMBOOZLE("ability_cooldowns/bamboozle.png", 18, 18),
    BILLOWING_DEATH("ability_cooldowns/billowing_death.png", 18, 18),
    BOILING_BLOOD("ability_cooldowns/boiling_blood.png", 18, 18),
    BURIED_LIGHT("ability_cooldowns/buried_light.png", 18, 18),
    BURNING_SIGIL("ability_cooldowns/burning_sigil.png", 18, 18),
    CHILLING_SNARE("ability_cooldowns/chilling_snare.png", 18, 18),
    CLEANSING_BREEZE("ability_cooldowns/cleansing_breeze.png", 18, 18),
    COOLDOWN_BACKGROUND("ability_cooldowns/cooldown_background.png", 22, 22),
    COOLDOWN_TIMERS("ability_cooldowns/cooldown_timers.png", 242, 154),
    COURSING_RESTRAINTS("ability_cooldowns/coursing_restraints.png", 18, 18),
    DEFLAGRATE("ability_cooldowns/deflagrate.png", 18, 18),
    DEVITALIZE("ability_cooldowns/devitalize.png", 18, 18),
    DIMENSIONAL_TEAR("ability_cooldowns/dimensional_tear.png", 18, 18),
    DISPLACEMENT("ability_cooldowns/displacement.png", 18, 18),
    FIERCE_STOMP("ability_cooldowns/fierce_stomp.png", 18, 18),
    FIRE_CREEP("ability_cooldowns/fire_creep.png", 18, 18),
    FORTIFIED_FORMATION("ability_cooldowns/fortified_formation.png", 18, 18),
    FORTITUDE("ability_cooldowns/fortitude.png", 18, 18),
    FREEZING_SIGIL("ability_cooldowns/freezing_sigil.png", 18, 18),
    GHOSTLY_TRIGGER("ability_cooldowns/ghostly_trigger.png", 18, 18),
    HEAVENLY_TRUMPET("ability_cooldowns/heavenly_trumpet.png", 18, 18),
    HOP("ability_cooldowns/hop.png", 18, 18),
    JUDRAJIM("ability_cooldowns/judrajim.png", 18, 18),
    LEAP("ability_cooldowns/leap.png", 18, 18),
    LUSTER_PURGE("ability_cooldowns/luster_purge.png", 18, 18),
    MANTLE_OF_THE_BOVEMISTS("ability_cooldowns/mantle_of_the_bovemists.png", 18, 18),
    MIRAGE("ability_cooldowns/mirage.png", 18, 18),
    MIRROR_IMAGE("ability_cooldowns/mirror_image.png", 18, 18),
    OVERCHARGE("ability_cooldowns/overcharge.png", 18, 18),
    PARTING_GIFT("ability_cooldowns/parting_gift.png", 18, 18),
    PROVOKE("ability_cooldowns/provoke.png", 18, 18),
    PURIFICATION("ability_cooldowns/purification.png", 18, 18),
    RADIANCE("ability_cooldowns/radiance.png", 18, 18),
    REPEL("ability_cooldowns/repel.png", 18, 18),
    RIFT_RUPTURE("ability_cooldowns/rift_rupture.png", 18, 18),
    RIFTBOUND("ability_cooldowns/riftbound.png", 18, 18),
    SANDBAGGING("ability_cooldowns/sandbagging.png", 18, 18),
    SECOND_CHANCE("ability_cooldowns/second_chance.png", 18, 18),
    SHADOW_DANCE("ability_cooldowns/shadow_dance.png", 18, 18),
    SHADOW_PROJECTION("ability_cooldowns/shadow_projection.png", 18, 18),
    STRIDES_OF_HERESY("ability_cooldowns/strides_of_heresy.png", 18, 18),
    SUNFLARE("ability_cooldowns/sunflare.png", 18, 18),
    VANISH("ability_cooldowns/vanish.png", 18, 18),
    VIOLENT_VORTEX("ability_cooldowns/violent_vortex.png", 18, 18),
    // endregion

    // region Content Book
    CONFIG_BOOK_BACKGROUND("content_book/config_book.png", 400, 220),
    CONFIG_BOOK_SCROLL_AREA("content_book/config_book_scroll_area.png", 168, 175),
    CONFIG_BOOK_SCROLL_BUTTON("content_book/config_book_scroll_button.png", 5, 18),
    CONTENT_BOOK_BACKGROUND("content_book/content_book.png", 339, 220),
    CONTENT_BOOK_TAG("content_book/content_book_tag.png", 99, 66),
    CONTENT_BOOK_TITLE("content_book/content_book_title.png", 168, 33),
    CUSTOM_CONTENT_BOOK_BACKGROUND("content_book/custom_content_book.png", 432, 263),
    CONTENT_BOOK_SEARCH("content_book/content_book_search.png", 250, 20),
    TAG_BLUE("content_book/tag_blue.png", 44, 22),
    TAG_GREEN("content_book/tag_green.png", 44, 22),
    TAG_RED("content_book/tag_red.png", 22, 44),
    TAG_RED_SELECTED("content_book/tag_red_selected.png", 22, 44),
    TAG_SEARCH("content_book/tag_search.png", 140, 30),
    // endregion

    // region Build Loadouts
    BUILD_LOADOUTS_BACKGROUND("build_loadouts/build_loadouts_tome.png", 576, 320),
    BUILD_LOADOUTS_WIDGET_BACKGROUND("build_loadouts/scallable_widget_background.png", 34, 19, 6, 6, 6, 6),
    BUILD_LOADOUTS_WIDGET_BACKGROUND_LIGHT("build_loadouts/scallable_widget_background_light.png", 34, 19, 6, 6, 6, 6),
    BUILD_LOADOUTS_WIDGET_BACKGROUND_RED("build_loadouts/scallable_widget_background_red.png", 34, 19, 6, 6, 6, 6),
    BUILD_LOADOUTS_WIDGET_BACKGROUND_GREEN("build_loadouts/scallable_widget_background_green.png", 34, 19, 6, 6, 6, 6),
    BUILD_LOADOUTS_WIDGET_BACKGROUND_DARKGREEN(
            "build_loadouts/scallable_widget_background_darkgreen.png", 34, 19, 6, 6, 6, 6),
    BUILD_LOADOUTS_WIDGET_BACKGROUND_BLUE("build_loadouts/scallable_widget_background_blue.png", 34, 19, 6, 6, 6, 6),
    BUILD_LOADOUTS_WIDGET_BACKGROUND_DARKBLUE(
            "build_loadouts/scallable_widget_background_darkblue.png", 34, 19, 6, 6, 6, 6),
    BUILD_LOADOUTS_WIDGET_BACKGROUND_GOLD("build_loadouts/scallable_widget_background_gold.png", 34, 19, 6, 6, 6, 6),
    BUILD_LOADOUTS_TEXT_INPUT_BOX("build_loadouts/text_input_box.png", 50, 20, 6, 6, 6, 6),
    BUILD_LOADOUTS_INFO_WIDGET_BOX("build_loadouts/info_widget_box.png", 50, 20, 2, 2, 2, 2),
    BUILD_LOADOUTS_WARNING_WIDGET_BOX("build_loadouts/warning_widget_box.png", 50, 20, 2, 2, 2, 2),
    BUILD_LOADOUTS_SCROLL_SIDE_BAR("build_loadouts/scroll_side_bar.png", 9, 61, 4, 5, 9, 9),
    BUILD_LOADOUTS_MENU_RIBBON("build_loadouts/menu_ribbon.png", 104, 17, 31, 29, 9, 8),
    BUILD_LOADOUTS_SCROLL_LIST_TOP_BUTTON("build_loadouts/scroll_list_top_button.png", 40, 18, 13, 13, 10, 2),
    BUILD_LOADOUTS_SCROLL_LIST_TOP_BUTTON_BLUE("build_loadouts/scroll_list_top_button_blue.png", 40, 18, 13, 13, 10, 2),
    BUILD_LOADOUTS_WIDGET_SELECT_TAB("build_loadouts/widget_select_tab.png", 6, 5),
    BUILD_LOADOUTS_FLAG("build_loadouts/flag.png", 197, 45),
    BUILD_LOADOUTS_ABILITY_TREE_LOADOUTS_ICON("build_loadouts/ability_tree_loadouts_icon.png", 50, 24),
    BUILD_LOADOUTS_BUILD_LOADOUTS_ICON("build_loadouts/build_loadouts_icon.png", 31, 28),
    BUILD_LOADOUTS_PLUS_ICON("build_loadouts/plus_icon.png", 9, 9),
    BUILD_LOADOUTS_SEARCH_ICON("build_loadouts/search_icon.png", 8, 8),
    BUILD_LOADOUTS_INFO_ICON("build_loadouts/info_icon.png", 20, 20),
    BUILD_LOADOUTS_WARNING_ICON("build_loadouts/warning_icon.png", 20, 19),
    BUILD_LOADOUTS_SCOLL_BAR_BUTTON("build_loadouts/scroll_bar_button.png", 7, 21),
    BUILD_LOADOUTS_RENAME_ICON("build_loadouts/rename_icon.png", 23, 20),
    BUILD_LOADOUTS_RENAME_ICON_WITH_INKWELL("build_loadouts/rename_icon_with_inkwell.png", 23, 20),
    BUILD_LOADOUTS_STAR_ICON("build_loadouts/star_icon.png", 12, 12),
    BUILD_LOADOUTS_STAR_ICON_OUTLINE("build_loadouts/star_icon_outline.png", 12, 12),
    BUILD_LOADOUTS_WYNN_BUILDER_ICON("build_loadouts/wynnbuilder_icon_filled.png", 12, 13),
    // endregion

    // region Character Info
    CHARACTER_INFO_SCROLL("character_info/scroll.png", 256, 274),
    CHARACTER_INFO_BUTTON_LEFT("character_info/button_left.png", 23, 21),
    CHARACTER_INFO_BUTTON_LEFT_HOVERED("character_info/button_left_hovered.png", 23, 21),
    CHARACTER_INFO_BUTTON_RIGHT("character_info/button_right.png", 23, 21),
    CHARACTER_INFO_BUTTON_RIGHT_HOVERED("character_info/button_right_hovered.png", 23, 21),
    CHARACTER_INFO_CENTER_BUTTON("character_info/center_button.png", 113, 21),
    CHARACTER_INFO_CENTER_BUTTON_HOVERED("character_info/center_button_hovered.png", 113, 21),
    CHARACTER_INFO_APPLY_SKILL_POINT_ICON("character_info/apply_skill_point_icon.png", 23, 21),
    CHARACTER_INFO_REFRESH_ICON("character_info/refresh_icon.png", 23, 21),
    // endregion

    // region Emote Wheel
    EMOTE_CONFIG_GUI("emote_wheel/config_gui.png", 149, 215),
    EMOTE_CONFIG_BUTTON("emote_wheel/config_button.png", 58, 58),
    EMOTE_WHEEL_STYLE_TOOLTIP("emote_wheel/tooltip.png", 64, 64),
    EMOTE_WHEEL_STYLE_TOOLTIP_HOVERED("emote_wheel/tooltip_hovered.png", 64, 64),
    EMOTE_WHEEL_STYLE_BUTTON("emote_wheel/button.png", 32, 32),
    EMOTE_WHEEL_STYLE_BUTTON_HOVERED("emote_wheel/button_hovered.png", 32, 32),
    // endregion

    // region Guide
    GUIDE_BACKGROUND("guide/guide_background.png", 176, 78, 6, 13, 17, 0),
    GUIDE_TITLE("guide/guide_title.png", 160, 32),
    GUIDE_WIDGET_BACKGROUND("guide/widget_background.png", 16, 16, 4, 4, 4, 4),
    GUIDE_WIDGET_BACKGROUND_HOVERED("guide/widget_background_hovered.png", 16, 16, 4, 4, 4, 4),
    // endregion

    // region Guide Weapons
    GUIDE_BOW_AIR_1("guide/weapons/archer/air1.png", 128, 128),
    GUIDE_BOW_AIR_2("guide/weapons/archer/air2.png", 128, 128),
    GUIDE_BOW_AIR_3("guide/weapons/archer/air3.png", 128, 128),
    GUIDE_BOW_BASIC_GOLD("guide/weapons/archer/basicgold.png", 128, 128),
    GUIDE_BOW_BASIC_WOOD("guide/weapons/archer/basicwood.png", 128, 128),
    GUIDE_BOW_EARTH_1("guide/weapons/archer/earth1.png", 128, 128),
    GUIDE_BOW_EARTH_2("guide/weapons/archer/earth2.png", 128, 128),
    GUIDE_BOW_EARTH_3("guide/weapons/archer/earth3.png", 128, 128),
    GUIDE_BOW_FIRE_1("guide/weapons/archer/fire1.png", 128, 128),
    GUIDE_BOW_FIRE_2("guide/weapons/archer/fire2.png", 128, 128),
    GUIDE_BOW_FIRE_3("guide/weapons/archer/fire3.png", 128, 128),
    GUIDE_BOW_MULTI_1("guide/weapons/archer/multi1.png", 128, 128),
    GUIDE_BOW_MULTI_2("guide/weapons/archer/multi2.png", 128, 128),
    GUIDE_BOW_MULTI_3("guide/weapons/archer/multi3.png", 128, 128),
    GUIDE_BOW_PHOENIX("guide/weapons/archer/phoenix.png", 128, 128),
    GUIDE_BOW_THUNDER_1("guide/weapons/archer/thunder1.png", 128, 128),
    GUIDE_BOW_THUNDER_2("guide/weapons/archer/thunder2.png", 128, 128),
    GUIDE_BOW_THUNDER_3("guide/weapons/archer/thunder3.png", 128, 128),
    GUIDE_BOW_WATER_1("guide/weapons/archer/water1.png", 128, 128),
    GUIDE_BOW_WATER_2("guide/weapons/archer/water2.png", 128, 128),
    GUIDE_BOW_WATER_3("guide/weapons/archer/water3.png", 128, 128),
    GUIDE_DAGGER_AIR_1("guide/weapons/assassin/air1.png", 128, 128),
    GUIDE_DAGGER_AIR_2("guide/weapons/assassin/air2.png", 128, 128),
    GUIDE_DAGGER_AIR_3("guide/weapons/assassin/air3.png", 128, 128),
    GUIDE_DAGGER_BASIC_GOLD("guide/weapons/assassin/basicgold.png", 128, 128),
    GUIDE_DAGGER_BASIC_WOOD("guide/weapons/assassin/basicwood.png", 128, 128),
    GUIDE_DAGGER_EARTH_1("guide/weapons/assassin/earth1.png", 128, 128),
    GUIDE_DAGGER_EARTH_2("guide/weapons/assassin/earth2.png", 128, 128),
    GUIDE_DAGGER_EARTH_3("guide/weapons/assassin/earth3.png", 128, 128),
    GUIDE_DAGGER_FIRE_1("guide/weapons/assassin/fire1.png", 128, 128),
    GUIDE_DAGGER_FIRE_2("guide/weapons/assassin/fire2.png", 128, 128),
    GUIDE_DAGGER_FIRE_3("guide/weapons/assassin/fire3.png", 128, 128),
    GUIDE_DAGGER_MULTI_1("guide/weapons/assassin/multi1.png", 128, 128),
    GUIDE_DAGGER_MULTI_2("guide/weapons/assassin/multi2.png", 128, 128),
    GUIDE_DAGGER_MULTI_3("guide/weapons/assassin/multi3.png", 128, 128),
    GUIDE_DAGGER_PHOENIX("guide/weapons/assassin/phoenix.png", 128, 128),
    GUIDE_DAGGER_THUNDER_1("guide/weapons/assassin/thunder1.png", 128, 128),
    GUIDE_DAGGER_THUNDER_2("guide/weapons/assassin/thunder2.png", 128, 128),
    GUIDE_DAGGER_THUNDER_3("guide/weapons/assassin/thunder3.png", 128, 128),
    GUIDE_DAGGER_WATER_1("guide/weapons/assassin/water1.png", 128, 128),
    GUIDE_DAGGER_WATER_2("guide/weapons/assassin/water2.png", 128, 128),
    GUIDE_DAGGER_WATER_3("guide/weapons/assassin/water3.png", 128, 128),
    GUIDE_WAND_AIR_1("guide/weapons/mage/air1.png", 128, 128),
    GUIDE_WAND_AIR_2("guide/weapons/mage/air2.png", 128, 128),
    GUIDE_WAND_AIR_3("guide/weapons/mage/air3.png", 128, 128),
    GUIDE_WAND_BASIC_DIAMOND("guide/weapons/mage/basicdiamond.png", 128, 128),
    GUIDE_WAND_BASIC_GOLD("guide/weapons/mage/basicgold.png", 128, 128),
    GUIDE_WAND_BASIC_WOOD("guide/weapons/mage/basicwood.png", 128, 128),
    GUIDE_WAND_EARTH_1("guide/weapons/mage/earth1.png", 128, 128),
    GUIDE_WAND_EARTH_2("guide/weapons/mage/earth2.png", 128, 128),
    GUIDE_WAND_EARTH_3("guide/weapons/mage/earth3.png", 128, 128),
    GUIDE_WAND_FIRE_1("guide/weapons/mage/fire1.png", 128, 128),
    GUIDE_WAND_FIRE_2("guide/weapons/mage/fire2.png", 128, 128),
    GUIDE_WAND_FIRE_3("guide/weapons/mage/fire3.png", 128, 128),
    GUIDE_WAND_MULTI_1("guide/weapons/mage/multi1.png", 128, 128),
    GUIDE_WAND_MULTI_2("guide/weapons/mage/multi2.png", 128, 128),
    GUIDE_WAND_MULTI_3("guide/weapons/mage/multi3.png", 128, 128),
    GUIDE_WAND_PHOENIX("guide/weapons/mage/phoenix.png", 128, 128),
    GUIDE_WAND_THUNDER_1("guide/weapons/mage/thunder1.png", 128, 128),
    GUIDE_WAND_THUNDER_2("guide/weapons/mage/thunder2.png", 128, 128),
    GUIDE_WAND_THUNDER_3("guide/weapons/mage/thunder3.png", 128, 128),
    GUIDE_WAND_WATER_1("guide/weapons/mage/water1.png", 128, 128),
    GUIDE_WAND_WATER_2("guide/weapons/mage/water2.png", 128, 128),
    GUIDE_WAND_WATER_3("guide/weapons/mage/water3.png", 128, 128),
    GUIDE_RELIK_AIR_1("guide/weapons/shaman/air1.png", 128, 128),
    GUIDE_RELIK_AIR_2("guide/weapons/shaman/air2.png", 128, 128),
    GUIDE_RELIK_AIR_3("guide/weapons/shaman/air3.png", 128, 128),
    GUIDE_RELIK_BASIC_GOLD("guide/weapons/shaman/basicgold.png", 128, 128),
    GUIDE_RELIK_BASIC_WOOD("guide/weapons/shaman/basicwood.png", 128, 128),
    GUIDE_RELIK_EARTH_1("guide/weapons/shaman/earth1.png", 128, 128),
    GUIDE_RELIK_EARTH_2("guide/weapons/shaman/earth2.png", 128, 128),
    GUIDE_RELIK_EARTH_3("guide/weapons/shaman/earth3.png", 128, 128),
    GUIDE_RELIK_FIRE_1("guide/weapons/shaman/fire1.png", 128, 128),
    GUIDE_RELIK_FIRE_2("guide/weapons/shaman/fire2.png", 128, 128),
    GUIDE_RELIK_FIRE_3("guide/weapons/shaman/fire3.png", 128, 128),
    GUIDE_RELIK_MULTI_1("guide/weapons/shaman/multi1.png", 128, 128),
    GUIDE_RELIK_MULTI_2("guide/weapons/shaman/multi2.png", 128, 128),
    GUIDE_RELIK_MULTI_3("guide/weapons/shaman/multi3.png", 128, 128),
    GUIDE_RELIK_PHOENIX("guide/weapons/shaman/phoenix.png", 128, 128),
    GUIDE_RELIK_THUNDER_1("guide/weapons/shaman/thunder1.png", 128, 128),
    GUIDE_RELIK_THUNDER_2("guide/weapons/shaman/thunder2.png", 128, 128),
    GUIDE_RELIK_THUNDER_3("guide/weapons/shaman/thunder3.png", 128, 128),
    GUIDE_RELIK_WATER_1("guide/weapons/shaman/water1.png", 128, 128),
    GUIDE_RELIK_WATER_2("guide/weapons/shaman/water2.png", 128, 128),
    GUIDE_RELIK_WATER_3("guide/weapons/shaman/water3.png", 128, 128),
    GUIDE_SPEAR_AIR_1("guide/weapons/warrior/air1.png", 128, 128),
    GUIDE_SPEAR_AIR_2("guide/weapons/warrior/air2.png", 128, 128),
    GUIDE_SPEAR_AIR_3("guide/weapons/warrior/air3.png", 128, 128),
    GUIDE_SPEAR_BASIC_GOLD("guide/weapons/warrior/basicgold.png", 128, 128),
    GUIDE_SPEAR_BASIC_WOOD("guide/weapons/warrior/basicwood.png", 128, 128),
    GUIDE_SPEAR_EARTH_1("guide/weapons/warrior/earth1.png", 128, 128),
    GUIDE_SPEAR_EARTH_2("guide/weapons/warrior/earth2.png", 128, 128),
    GUIDE_SPEAR_EARTH_3("guide/weapons/warrior/earth3.png", 128, 128),
    GUIDE_SPEAR_FIRE_1("guide/weapons/warrior/fire1.png", 128, 128),
    GUIDE_SPEAR_FIRE_2("guide/weapons/warrior/fire2.png", 128, 128),
    GUIDE_SPEAR_FIRE_3("guide/weapons/warrior/fire3.png", 128, 128),
    GUIDE_SPEAR_MULTI_1("guide/weapons/warrior/multi1.png", 128, 128),
    GUIDE_SPEAR_MULTI_2("guide/weapons/warrior/multi2.png", 128, 128),
    GUIDE_SPEAR_MULTI_3("guide/weapons/warrior/multi3.png", 128, 128),
    GUIDE_SPEAR_PHOENIX("guide/weapons/warrior/phoenix.png", 128, 128),
    GUIDE_SPEAR_THUNDER_1("guide/weapons/warrior/thunder1.png", 128, 128),
    GUIDE_SPEAR_THUNDER_2("guide/weapons/warrior/thunder2.png", 128, 128),
    GUIDE_SPEAR_THUNDER_3("guide/weapons/warrior/thunder3.png", 128, 128),
    GUIDE_SPEAR_WATER_1("guide/weapons/warrior/water1.png", 128, 128),
    GUIDE_SPEAR_WATER_2("guide/weapons/warrior/water2.png", 128, 128),
    GUIDE_SPEAR_WATER_3("guide/weapons/warrior/water3.png", 128, 128),
    // endregion

    // region Guild Log
    ECONOMY_LOG_ICON("guild_log/economy_log_icon.png", 16, 16),
    GENERAL_LOG_ICON("guild_log/general_log_icon.png", 16, 16),
    GUILD_LOG_BACKGROUND("guild_log/guild_log_background.png", 410, 164),
    HR_BANK_LOG_ICON("guild_log/hr_bank_log_icon.png", 16, 16),
    LOG_BACK("guild_log/log_back.png", 14, 12),
    LOG_BUTTON("guild_log/log_type_button.png", 90, 22),
    LOG_DATE_ENTRY("guild_log/log_date_entry.png", 276, 20),
    LOG_ENTRY_BOTTOM("guild_log/log_entry_bottom.png", 276, 4),
    LOG_ENTRY_MIDDLE("guild_log/log_entry_middle.png", 276, 9),
    LOG_ENTRY_TOP("guild_log/log_entry_top.png", 276, 4),
    OBJECTIVES_LOG_ICON("guild_log/objectives_log_icon.png", 16, 16),
    PUBLIC_BANK_LOG_ICON("guild_log/public_bank_log_icon.png", 16, 16),
    WARS_LOG_ICON("guild_log/wars_log_icon.png", 16, 16),
    // endregion

    // region Hades Wheel
    HADES_WHEEL_6_SLOTS("hades_wheel/ping_wheel_6_slots.png", 217, 219),
    HADES_WHEEL_6_SLOTS_1_SELECTED("hades_wheel/ping_wheel_6_slots_1_selected.png", 217, 219),
    HADES_WHEEL_6_SLOTS_2_SELECTED("hades_wheel/ping_wheel_6_slots_2_selected.png", 217, 219),
    HADES_WHEEL_6_SLOTS_3_SELECTED("hades_wheel/ping_wheel_6_slots_3_selected.png", 217, 219),
    HADES_WHEEL_6_SLOTS_4_SELECTED("hades_wheel/ping_wheel_6_slots_4_selected.png", 217, 219),
    HADES_WHEEL_6_SLOTS_5_SELECTED("hades_wheel/ping_wheel_6_slots_5_selected.png", 217, 219),
    HADES_WHEEL_6_SLOTS_6_SELECTED("hades_wheel/ping_wheel_6_slots_6_selected.png", 217, 219),
    HADES_WHEEL_7_SLOTS("hades_wheel/ping_wheel_7_slot.png", 217, 219),
    HADES_WHEEL_7_SLOTS_1_SELECTED("hades_wheel/ping_wheel_7_slot_1_selected.png", 217, 219),
    HADES_WHEEL_7_SLOTS_2_SELECTED("hades_wheel/ping_wheel_7_slot_2_selected.png", 217, 219),
    HADES_WHEEL_7_SLOTS_3_SELECTED("hades_wheel/ping_wheel_7_slot_3_selected.png", 217, 219),
    HADES_WHEEL_7_SLOTS_4_SELECTED("hades_wheel/ping_wheel_7_slot_4_selected.png", 217, 219),
    HADES_WHEEL_7_SLOTS_5_SELECTED("hades_wheel/ping_wheel_7_slot_5_selected.png", 217, 219),
    HADES_WHEEL_7_SLOTS_6_SELECTED("hades_wheel/ping_wheel_7_slot_6_selected.png", 217, 219),
    HADES_WHEEL_7_SLOTS_7_SELECTED("hades_wheel/ping_wheel_7_slot_7_selected.png", 217, 219),
    HADES_WHEEL_ATTACK_HERE_ICON("hades_wheel/attack_here_icon.png", 27, 28),
    HADES_WHEEL_FOCUS_ICON("hades_wheel/focus_icon.png", 27, 28),
    HADES_WHEEL_GROUP_UP_ICON("hades_wheel/group_up_icon.png", 27, 28),
    HADES_WHEEL_LOOK_HERE_ICON("hades_wheel/look_here_icon.png", 27, 28),
    HADES_WHEEL_NEED_HELP_ICON("hades_wheel/need_help_icon.png", 27, 28),
    HADES_WHEEL_PLAYER_VIEWER_ICON("hades_wheel/player_viewer_icon.png", 27, 28),
    HADES_WHEEL_WAIT_HERE_ICON("hades_wheel/wait_here_icon.png", 27, 28),
    HADES_WHEEL_MOUSE_CENTER("hades_wheel/mouse_center.png", 23, 14),
    HADES_WHEEL_PLUS("hades_wheel/plus.png", 3, 3),
    HADES_WHEEL_PLUS_SELECTED("hades_wheel/plus_selected.png", 3, 3),
    HADES_WHEEL_BOTTOM_BANNER("hades_wheel/bottom_banner.png", 141, 31, 14, 20, 16, 15),
    HADES_WHEEL_VINE_LEFT("hades_wheel/vine_left.png", 12, 50),
    HADES_WHEEL_VINE_RIGHT("hades_wheel/vine_right.png", 13, 50),
    // endregion

    // region Icons
    WYNNCRAFT_ICON("icons/wynncraft_icon.png", 64, 64),

    // Activities
    ACTIVITY_CAN_START("icons/activities/activity_can_start_icon.png", 11, 7),
    ACTIVITY_CANNOT_START("icons/activities/activity_cannot_start_icon.png", 7, 7),
    ACTIVITY_FINISHED("icons/activities/activity_finished_icon.png", 11, 7),
    ACTIVITY_STARTED("icons/activities/activity_started_icon.png", 7, 7),
    CAVE_AVAILABLE_ICON("icons/activities/cave_available_icon.png", 7, 7),
    DISCOVERY_ICON("icons/activities/discovery_icon.png", 22, 22),
    MINI_QUEST_ICON("icons/activities/mini_quest_icon.png", 22, 22),
    QUEST_ICON("icons/activities/quest_icon.png", 20, 19),
    STORYLINE_QUEST_ICON("icons/activities/storyline_quest_icon.png", 20, 19),
    TIME_TRIAL("icons/activities/time_trial_icon.png", 24, 24),
    WORLD_EVENT_ICON("icons/activities/world_event_icon.png", 22, 17),

    // Config Categories
    ALL_CONFIG_ICON("icons/config_categories/all_config_icon.png", 16, 16),
    CHAT_CONFIG_ICON("icons/config_categories/chat_config_icon.png", 16, 16),
    COMBAT_CONFIG_ICON("icons/config_categories/combat_config_icon.png", 16, 16),
    COMMANDS_CONFIG_ICON("icons/config_categories/commands_config_icon.png", 16, 16),
    DEBUG_CONFIG_ICON("icons/config_categories/debug_config_icon.png", 16, 16),
    EMBELLISHMENTS_CONFIG_ICON("icons/config_categories/embellishments_config_icon.png", 16, 16),
    INVENTORY_CONFIG_ICON("icons/config_categories/inventory_config_icon.png", 16, 16),
    MAP_CONFIG_ICON("icons/config_categories/map_config_icon.png", 16, 16),
    OVERLAYS_CONFIG_ICON("icons/config_categories/overlays_config_icon.png", 16, 16),
    PLAYERS_CONFIG_ICON("icons/config_categories/players_config_icon.png", 16, 16),
    REDIRECTS_CONFIG_ICON("icons/config_categories/redirects_config_icon.png", 16, 16),
    TOOLTIPS_CONFIG_ICON("icons/config_categories/tooltips_config_icon.png", 16, 16),
    TRADE_MARKET_CONFIG_ICON("icons/config_categories/trade_market_config_icon.png", 16, 16),
    UI_CONFIG_ICON("icons/config_categories/ui_config_icon.png", 16, 16),
    UNCATEGORIZED_CONFIG_ICON("icons/config_categories/uncategorized_config_icon.png", 16, 16),
    UTILITIES_CONFIG_ICON("icons/config_categories/utilities_config_icon.png", 16, 16),
    WYNNTILS_CONFIG_ICON("icons/config_categories/wynntils_config_icon.png", 16, 16),
    APPLY_SETTINGS_ICON("icons/config_categories/apply_settings_icon.png", 16, 16),
    DISCARD_SETTINGS_ICON("icons/config_categories/discard_settings_icon.png", 16, 16),
    EXPORT_SETTINGS_ICON("icons/config_categories/export_settings_icon.png", 16, 16),
    IMPORT_SETTINGS_ICON("icons/config_categories/import_settings_icon.png", 16, 16),
    SETTINGS_PROFILES_ICON("icons/config_categories/settings_profiles_icon.png", 16, 16),
    SETTINGS_TYPE_ICON("icons/config_categories/settings_type_icon.png", 16, 16),
    ENABLED_SETTINGS_ICON("icons/config_categories/enabled_icon.png", 16, 16),
    DISABLED_SETTINGS_ICON("icons/config_categories/disabled_icon.png", 16, 16),
    NEUTRAL_SETTINGS_ICON("icons/config_categories/neutral_icon.png", 16, 16),

    // Content Book
    ACCESS_REWARD("icons/content_book/access_reward.png", 10, 10),
    DIALOGUE_ICON("icons/content_book/dialogue_icon.png", 14, 11),
    DISCOVERIES_ICON("icons/content_book/discoveries_icon.png", 16, 32),
    EMERALD_REWARD("icons/content_book/emerald_reward.png", 10, 10),
    GUIDES_ICON("icons/content_book/guides_icon.png", 18, 34),
    ITEM_REWARD("icons/content_book/item_reward.png", 10, 10),
    LOOTRUN_ICON("icons/content_book/lootrun_icon.png", 16, 28),
    MAP_ICON("icons/content_book/map_icon.png", 21, 38),
    OVERLAYS_ICON("icons/content_book/overlays_icon.png", 19, 38),
    QUEST_BOOK_ICON("icons/content_book/quests_icon.png", 24, 34),
    SECRET_DISCOVERIES_ICON("icons/content_book/secret_discoveries_icon.png", 16, 26),
    SETTINGS_ICON("icons/content_book/settings_icon.png", 17, 34),
    XP_REWARD("icons/content_book/xp_reward.png", 10, 10),

    // Discoveries
    DISCOVERED_SECRET("icons/discoveries/discovered_secret.png", 19, 36),
    DISCOVERED_SECRET_ICON("icons/discoveries/discovered_secret_icon.png", 5, 7),
    DISCOVERED_TERRITORY("icons/discoveries/discovered_territory.png", 17, 40),
    DISCOVERED_TERRITORY_ICON("icons/discoveries/discovered_territory_icon.png", 8, 7),
    DISCOVERED_WORLD("icons/discoveries/discovered_world.png", 18, 34),
    DISCOVERED_WORLD_ICON("icons/discoveries/discovered_world_icon.png", 5, 7),
    UNDISCOVERED_SECRET("icons/discoveries/undiscovered_secret.png", 17, 32),
    UNDISCOVERED_SECRET_ICON("icons/discoveries/undiscovered_secret_icon.png", 11, 7),
    UNDISCOVERED_TERRITORY("icons/discoveries/undiscovered_territory.png", 21, 38),
    UNDISCOVERED_TERRITORY_ICON("icons/discoveries/undiscovered_territory_icon.png", 6, 7),
    UNDISCOVERED_WORLD("icons/discoveries/undiscovered_world.png", 21, 34),
    UNDISCOVERED_WORLD_ICON("icons/discoveries/undiscovered_world_icon.png", 11, 7),

    // Guide Filters
    ALCHEMISM_FILTER_ICON("icons/guide_filters/alchemism_filter_icon.png", 16, 16),
    ARMOR_TOME_FILTER_ICON("icons/guide_filters/armor_tome_filter_icon.png", 16, 16),
    ARMOURING_FILTER_ICON("icons/guide_filters/armouring_filter_icon.png", 16, 16),
    BOOTS_FILTER_ICON("icons/guide_filters/boots_filter_icon.png", 16, 16),
    BOW_FILTER_ICON("icons/guide_filters/bow_filter_icon.png", 16, 16),
    BRACELET_FILTER_ICON("icons/guide_filters/bracelet_filter_icon.png", 16, 16),
    CHESTPLATE_FILTER_ICON("icons/guide_filters/chestplate_filter_icon.png", 16, 16),
    COOKING_FILTER_ICON("icons/guide_filters/cooking_filter_icon.png", 16, 16),
    DAGGER_FILTER_ICON("icons/guide_filters/dagger_filter_icon.png", 16, 16),
    EXPERTISE_TOME_FILTER_ICON("icons/guide_filters/expertise_tome_filter_icon.png", 16, 16),
    FABLED_FILTER_ICON("icons/guide_filters/fabled_filter_icon.png", 16, 16),
    FARMING_FILTER_ICON("icons/guide_filters/farming_filter_icon.png", 16, 16),
    FISHING_FILTER_ICON("icons/guide_filters/fishing_filter_icon.png", 16, 16),
    GUILD_TOME_FILTER_ICON("icons/guide_filters/guild_tome_filter_icon.png", 16, 16),
    HELMET_FILTER_ICON("icons/guide_filters/helmet_filter_icon.png", 16, 16),
    JEWELING_FILTER_ICON("icons/guide_filters/jeweling_filter_icon.png", 16, 16),
    LEGENDARY_FILTER_ICON("icons/guide_filters/legendary_filter_icon.png", 16, 16),
    LEGGINGS_FILTER_ICON("icons/guide_filters/leggings_filter_icon.png", 16, 16),
    LOOTRUN_TOME_FILTER_ICON("icons/guide_filters/lootrun_tome_filter_icon.png", 16, 16),
    MARATHON_TOME_FILTER_ICON("icons/guide_filters/marathon_tome_filter_icon.png", 16, 16),
    MINING_FILTER_ICON("icons/guide_filters/mining_filter_icon.png", 16, 16),
    MYSTICISM_TOME_FILTER_ICON("icons/guide_filters/mysticism_tome_filter_icon.png", 16, 16),
    MYTHIC_FILTER_ICON("icons/guide_filters/mythic_filter_icon.png", 16, 16),
    NECKLACE_FILTER_ICON("icons/guide_filters/necklace_filter_icon.png", 16, 16),
    NORMAL_FILTER_ICON("icons/guide_filters/normal_filter_icon.png", 16, 16),
    RARE_FILTER_ICON("icons/guide_filters/rare_filter_icon.png", 16, 16),
    RELIK_FILTER_ICON("icons/guide_filters/relik_filter_icon.png", 16, 16),
    RING_FILTER_ICON("icons/guide_filters/ring_filter_icon.png", 16, 16),
    SCRIBING_FILTER_ICON("icons/guide_filters/scribing_filter_icon.png", 16, 16),
    SPEAR_FILTER_ICON("icons/guide_filters/spear_filter_icon.png", 16, 16),
    TAILORING_FILTER_ICON("icons/guide_filters/tailoring_filter_icon.png", 16, 16),
    TIER_0_FILTER_ICON("icons/guide_filters/tier_0_filter_icon.png", 16, 16),
    TIER_1_FILTER_ICON("icons/guide_filters/tier_1_filter_icon.png", 16, 16),
    TIER_2_FILTER_ICON("icons/guide_filters/tier_2_filter_icon.png", 16, 16),
    TIER_3_FILTER_ICON("icons/guide_filters/tier_3_filter_icon.png", 16, 16),
    UNIQUE_FILTER_ICON("icons/guide_filters/unique_filter_icon.png", 16, 16),
    WAND_FILTER_ICON("icons/guide_filters/wand_filter_icon.png", 16, 16),
    WEAPONSMITHING_FILTER_ICON("icons/guide_filters/weaponsmithing_filter_icon.png", 16, 16),
    WEAPON_TOME_FILTER_ICON("icons/guide_filters/weapon_tome_filter_icon.png", 16, 16),
    WOODCUTTING_FILTER_ICON("icons/guide_filters/woodcutting_filter_icon.png", 16, 16),
    WOODWORKING_FILTER_ICON("icons/guide_filters/woodworking_filter_icon.png", 16, 16),

    // Trade Market
    PRESET("trade_market/preset.png", 16, 16),
    SAVED_PRESET("trade_market/saved_preset.png", 16, 16),
    SORT("trade_market/sort.png", 16, 16),

    // Generic
    ADD_ICON("icons/generic/add_icon.png", 14, 14),
    ARROW_LEFT_ICON("icons/generic/arrow_left_icon.png", 16, 16),
    BOAT_ICON("icons/generic/boat_icon.png", 15, 14),
    CHALLENGES_ICON("icons/generic/challenges_icon.png", 9, 14),
    CHECKMARK_GRAY("icons/generic/check_gray.png", 16, 16),
    CHECKMARK_GREEN("icons/generic/check_green.png", 16, 16),
    CHECKMARK_YELLOW("icons/generic/check_yellow.png", 16, 16),
    CLOSE("icons/generic/close.png", 16, 16),
    DEFENSE_FILTER_ICON("icons/generic/defense_filter_icon.png", 16, 16),
    DOWN_COLORED_ICON("icons/generic/down_colored.png", 16, 16),
    EDIT_ICON("icons/generic/edit_icon.png", 6, 16),
    EDIT_NAME_ICON("icons/generic/edit_name_icon.png", 16, 16),
    FAVORITE_ICON("icons/generic/favorite_icon.png", 18, 18),
    HELP_ICON("icons/generic/help_icon.png", 10, 16),
    INFO("icons/generic/info.png", 25, 25),
    ITEM_LOCK("icons/generic/item_lock_icon.png", 16, 16),
    MAP("icons/generic/map_icon.png", 14, 14),
    NEXT("icons/generic/next.png", 16, 16),
    OVERLAY_EXTRA_ICON("icons/generic/overlay_extra_icon.png", 16, 16),
    PREVIOUS("icons/generic/previous.png", 16, 16),
    QUESTION_MARK("icons/generic/question_mark.png", 4, 7),
    QUESTS_SCROLL_ICON("icons/generic/quests_scroll_icon.png", 16, 16),
    SAVE("icons/generic/save.png", 16, 16),
    SHARE_ICON("icons/generic/share_icon.png", 16, 14),
    SIGN_ICON("icons/generic/sign_icon.png", 17, 18),
    SMALL_ADD_ICON("icons/generic/small_add_icon.png", 16, 16),
    TREASURY("icons/generic/treasury.png", 16, 14),
    TOOL("icons/generic/tool.png", 12, 15),
    UP_COLORED_ICON("icons/generic/up_colored.png", 16, 16),
    WAYPOINT_FOCUS_ICON("icons/generic/waypoint_focus_icon.png", 12, 16),
    WAYPOINT_MANAGER_ICON("icons/generic/waypoint_manager_icon.png", 12, 16),

    // Generic Offset
    ADD_ICON_OFFSET("icons/generic_offset/add_icon_offset.png", 14, 28),
    BACKWARD_ARROW_OFFSET("icons/generic_offset/backward_arrow_icon_offset.png", 36, 10),
    BACK_ARROW_OFFSET("icons/generic_offset/back_arrow_icon_offset.png", 32, 9),
    FORWARD_ARROW_OFFSET("icons/generic_offset/forward_arrow_icon_offset.png", 36, 10),
    OPEN_EXTERNAL_OFFSET("icons/generic_offset/open_external_offset.png", 10, 20),
    RELOAD_ICON_OFFSET("icons/generic_offset/reload_icon_offset.png", 40, 20),
    REMOVE_ICON_OFFSET("icons/generic_offset/remove_icon_offset.png", 14, 28),
    SHARE_ICON_OFFSET("icons/generic_offset/share_icon_offset.png", 16, 28),
    SORT_ALPHABETICALLY_OFFSET("icons/generic_offset/sort_alphabetical_icon_offset.png", 23, 46),
    SORT_DISTANCE_OFFSET("icons/generic_offset/sort_distance_icon_offset.png", 23, 46),
    SORT_LEVEL_OFFSET("icons/generic_offset/sort_level_icon_offset.png", 23, 46),

    // Map
    ALCHEMIST_STATION("icons/map/alchemist_station.png", 16, 19),
    ARMORING_STATION("icons/map/armoring_station.png", 17, 17),
    ARMOR_MERCHANT("icons/map/armor_merchant.png", 17, 17),
    BLACKSMITH("icons/map/blacksmith.png", 18, 18),
    BOOTH_SHOP("icons/map/booth_shop.png", 19, 17),
    BOSS_ALTAR("icons/map/boss_altar.png", 18, 13),
    CAVE("icons/map/cave.png", 16, 18),
    CHEST_T1("icons/map/chest_t1.png", 18, 16),
    CHEST_T2("icons/map/chest_t2.png", 18, 16),
    CHEST_T3("icons/map/chest_t3.png", 18, 16),
    CHEST_T4("icons/map/chest_t4.png", 18, 16),
    COOKING_STATION("icons/map/cooking_station.png", 18, 16),
    DIAMOND("icons/map/diamond.png", 18, 15),
    DUNGEON_ENTRANCE("icons/map/dungeon_entrance.png", 12, 12),
    DUNGEON_MERCHANT("icons/map/dungeon_merchant.png", 15, 15),
    DUNGEON_SCROLL_MERCHANT("icons/map/dungeon_scroll_merchant.png", 18, 17),
    EMERALD_MERCHANT("icons/map/emerald_merchant.png", 17, 18),
    EXCHANGE_MERCHANT("icons/map/exchange_merchant.png", 17, 17),
    FARMING("icons/map/farming.png", 15, 19),
    FAST_TRAVEL("icons/map/fast_travel.png", 18, 18),
    FIREBALL("icons/map/fireball.png", 14, 14),
    FISHING("icons/map/fishing.png", 16, 14),
    FLAG("icons/map/flag.png", 16, 16),
    GRIND_SPOT("icons/map/grind_spot.png", 12, 12),
    GUILD_HEADQUARTERS("icons/map/guild_headquarters.png", 16, 13),
    HOUSING_BALLOON("icons/map/housing_balloon.png", 13, 23),
    ITEM_IDENTIFIER("icons/map/item_identifier.png", 18, 17),
    ITEM_UPGRADER("icons/map/item_upgrader.png", 16, 17),
    JEWELING_STATION("icons/map/jeweling_station.png", 17, 16),
    LIQUID_MERCHANT("icons/map/liquid_merchant.png", 15, 17),
    LOOTRUN_CAMP("icons/map/lootrun_camp.png", 18, 16),
    MINING("icons/map/mining.png", 18, 14),
    MOUNT_ENCLOSURE("icons/map/mount_enclosure.png", 17, 16),
    MOUNT_MERCHANT("icons/map/mount_merchant.png", 16, 17),
    PARTY_FINDER("icons/map/party_finder.png", 18, 18),
    POINTER("icons/map/pointer.png", 10, 8),
    POTION_MERCHANT("icons/map/potion_merchant.png", 16, 18),
    RAID_ENTRANCE("icons/map/raid_entrance.png", 12, 12),
    SCRIBING_STATION("icons/map/scribing_station.png", 18, 17),
    SCROLL_MERCHANT("icons/map/scroll_merchant.png", 18, 17),
    SEASKIPPER("icons/map/seaskipper.png", 18, 18),
    SHRINE("icons/map/shrine.png", 18, 18),
    SIGN("icons/map/sign.png", 17, 18),
    STAR("icons/map/star.png", 18, 18),
    PLAYER_HEAD("icons/map/player_head.png", 24, 24),
    TAILORING_STATION("icons/map/tailoring_station.png", 18, 15),
    TOOL_MERCHANT("icons/map/tool_merchant.png", 17, 15),
    TRADE_MARKET("icons/map/trade_market.png", 18, 18),
    WALL("icons/map/wall.png", 12, 16),
    WAYPOINT("icons/map/waypoint.png", 14, 18),
    WEAPONSMITHING_STATION("icons/map/weaponsmithing_station.png", 18, 15),
    WEAPON_MERCHANT("icons/map/weapon_merchant.png", 18, 15),
    WOODCUTTING("icons/map/woodcutting.png", 16, 17),
    WOODWORKING_STATION("icons/map/woodworking_station.png", 17, 15),

    // Category Management Screen
    CATEGORY_MANAGER_ICON("map/managers/category_manager/category_manager_icon.png", 16, 16),
    CATEGORY_MANAGER_FOLDER_ICON("map/managers/category_manager/folder_icon.png", 12, 12),
    CATEGORY_MANAGER_FILE_ICON("map/managers/category_manager/file_icon.png", 12, 12),

    // Provider Management Screen
    PROVIDER_MANAGER_ICON("map/managers/provider_manager/provider_manager_icon.png", 16, 16),
    PROVIDER_SCROLL_LIST_TOP_BUTTON_RED(
            "map/managers/provider_manager/scroll_list_top_button_red.png", 40, 18, 13, 13, 10, 2),

    // Map Managers
    MANAGER_BACKGROUND("map/managers/manager_background.png", 576, 320),
    MANAGER_WIDGET_BORDER("map/managers/widget_border.png", 34, 19, 6, 6, 6, 6),
    MANAGER_WIDGET_BACKGROUND("map/managers/widget_background.png", 34, 19, 6, 6, 6, 6),
    MANAGER_WIDGET_BACKGROUND_RED("map/managers/widget_background_red.png", 34, 19, 6, 6, 6, 6),
    MANAGER_WIDGET_BACKGROUND_GREEN("map/managers/widget_background_green.png", 34, 19, 6, 6, 6, 6),
    MANAGER_WIDGET_BACKGROUND_DARKGREEN("map/managers/widget_background_darkgreen.png", 34, 19, 6, 6, 6, 6),
    MANAGER_SCROLL_BAR_VERTICAL("map/managers/scroll_bar_vertical.png", 9, 65, 5, 4, 13, 13),
    MANAGER_SCROLL_BAR_HORIZONTAL("map/managers/scroll_bar_horizontal.png", 65, 9, 13, 13, 4, 5),
    MANAGER_SCROLL_BAR_BUTTON("map/managers/scroll_bar_button.png", 9, 8, 4, 4, 4, 4),
    MANAGER_SCROLL_BAR_HEADER("map/managers/manager_header.png", 70, 16, 4, 9, 8, 8),
    MANAGER_TEXT_BACKGROUND_RED("map/managers/manager_text_background_red.png", 50, 14, 5, 5, 5, 5),
    MANAGER_TEXT_BORDER_BROWN("map/managers/manager_text_border_brown.png", 50, 14, 5, 5, 5, 5),
    MANAGER_SCROLL_BAR_HEADER_LINE("map/managers/manager_header_line.png", 40, 16, 1, 10, 8, 8),
    MANAGER_TEXT_BOX_BACKGROUND("map/managers/textbox_background.png", 20, 16, 3, 3, 3, 3),
    MANAGER_SLIDER_FILLED("map/managers/filled_slider.png", 9, 6, 4, 1, 3, 3),
    MANAGER_SLIDER_EMPTY("map/managers/empty_slider.png", 9, 6, 1, 4, 3, 3),
    MANAGER_TOGGLE_BUTTON_OFF("map/managers/toggle_button_off.png", 38, 18),
    MANAGER_TOGGLE_BUTTON_ON("map/managers/toggle_button_on.png", 38, 18),
    MANAGER_QUESTION_MARK_ICON("map/managers/question_mark_icon.png", 12, 16),
    MANAGER_SWATCH_BACKGROUND("map/managers/swatch_background.png", 14, 14),

    // Player Viewer
    DUEL_ICON("icons/player_viewer/duel_icon.png", 14, 14),
    FRIEND_ADD_ICON("icons/player_viewer/friend_add_icon.png", 14, 14),
    FRIEND_REMOVE_ICON("icons/player_viewer/friend_remove_icon.png", 14, 14),
    MESSAGE_ICON("icons/player_viewer/message_icon.png", 14, 14),
    PARTY_INVITE_ICON("icons/player_viewer/party_invite_icon.png", 14, 14),
    PARTY_KICK_ICON("icons/player_viewer/party_kick_icon.png", 14, 14),
    STATS_ICON("icons/player_viewer/stats_icon.png", 14, 14),
    TRADE_ICON("icons/player_viewer/trade_icon.png", 14, 14),

    // Bank
    LIQUID_EMERALD_ICON("icons/quick_jump/liquid_emerald.png", 16, 16),
    EMERALD_ICON("icons/quick_jump/emerald.png", 16, 16),

    POTION_ICON("icons/quick_jump/potion.png", 16, 16),
    POWDER_ICON("icons/quick_jump/powder.png", 16, 16),
    TOME_ICON("icons/quick_jump/tome.png", 16, 16),
    SCROLL_ICON("icons/quick_jump/scroll.png", 16, 16),
    GEM_ICON("icons/quick_jump/gem.png", 16, 16),
    KEY_ICON("icons/quick_jump/key.png", 16, 16),
    RING_ICON("icons/quick_jump/ring.png", 16, 16),

    SWORD_ICON("icons/quick_jump/sword.png", 16, 16),
    HELMET_ICON("icons/quick_jump/helmet.png", 16, 16),
    CHESTPLATE_ICON("icons/quick_jump/chestplate.png", 16, 16),
    LEGGINGS_ICON("icons/quick_jump/leggings.png", 16, 16),
    BOOTS_ICON("icons/quick_jump/boots.png", 16, 16),

    QUESTION_MARK_ICON("icons/quick_jump/question_mark.png", 16, 16),
    STAR_ICON("icons/quick_jump/star.png", 16, 16),
    // endregion

    // region Item Storage
    ITEM_RECORD("item_storage/record.png", 171, 167),
    ITEM_RECORD_ADD("item_storage/record_add.png", 9, 18),
    ITEM_RECORD_BUTTON_LEFT("item_storage/record_button_left.png", 11, 20),
    ITEM_RECORD_BUTTON_RIGHT("item_storage/record_button_right.png", 11, 20),
    ITEM_RECORD_CONFIRM("item_storage/record_confirm.png", 9, 18),
    ITEM_RECORD_DELETE("item_storage/record_delete.png", 9, 18),
    ITEM_RECORD_HELP("item_storage/record_help.png", 9, 18),
    ITEM_RECORD_SCROLL("item_storage/record_scroll_button.png", 7, 8),
    // endregion

    // region Lootrun
    LOOTRUN_LINE("lootrun/path_arrow.png", 16, 16),

    // Challenge Icons
    DEFEND("lootrun/challenge_icons/defend.png", 20, 23),
    DESTROY("lootrun/challenge_icons/destroy.png", 12, 12),
    SLAY("lootrun/challenge_icons/slay.png", 20, 20),
    SPELUNK("lootrun/challenge_icons/spelunk.png", 18, 16),
    TARGET("lootrun/challenge_icons/target.png", 15, 15),
    // endregion

    // region Map
    // Map Borders
    FULLSCREEN_MAP_BORDER("map/map_borders/full_map_border.png", 510, 254),
    GILDED_MAP_TEXTURES("map/map_borders/gilded_map_textures.png", 262, 524),
    PAPER_MAP_TEXTURES("map/map_borders/paper_map_textures.png", 256, 512),
    WYNN_MAP_TEXTURES("map/map_borders/wynn_map_textures.png", 126, 256),

    // Map Components
    CIRCLE_MASK("map/map_components/circle_mask.png", 256, 256),
    MAP_BUTTONS_BACKGROUND_LEFT("map/map_components/map_buttons_background_left.png", 2, 26),
    MAP_BUTTONS_BACKGROUND_MIDDLE("map/map_components/map_buttons_background_middle.png", 20, 26),
    MAP_BUTTONS_BACKGROUND_RIGHT("map/map_components/map_buttons_background_right.png", 2, 26),
    MAP_INFO_TOOLTIP("map/map_components/map_info_tooltip.png", 38, 44, 9, 9, 10, 20),
    MAP_POINTERS("map/map_components/map_pointers.png", 256, 256),
    ZOOM_BAR("map/map_components/zoom_bar.png", 4, 10),
    ZOOM_HANDLE("map/map_components/zoom_handle.png", 12, 5),
    // endregion

    // region Overlays
    PLAYER_LIST_OVERLAY("overlays/player_list_overlay.png", 531, 248),

    // Bars
    BUBBLE_BAR("overlays/bars/bars_bubbles.png", 182, 60),
    EXPERIENCE_BAR("overlays/bars/bars_exp.png", 182, 60),
    HEALTH_BAR("overlays/bars/bars_health.png", 81, 164),
    HEALTH_BAR_OVERFLOW("overlays/bars/bars_health_overflow.png", 81, 164),
    MANA_BAR("overlays/bars/bars_mana.png", 81, 180),
    MANA_BAR_OVERFLOW("overlays/bars/bars_mana_overflow.png", 81, 180),
    UNIVERSAL_BAR("overlays/bars/universal_bars.png", 81, 338),
    // endregion

    // region Players
    LEADERBOARD_BADGES("players/leaderboard_badges.png", 855, 54),
    // endregion

    // region Progress Bar
    PROGRESS_BAR("progress_bar/progress_bar.png", 17, 7, 0, 0, 3, 2),
    PROGRESS_BAR_BACKGROUND("progress_bar/progress_bar_background.png", 26, 15, 4, 5, 6, 4),
    // endregion

    // region Render
    WHITE_PIXEL("render/white_pixel.png", 1, 1),
    // endregion

    // region Seaskipper
    DESTINATION_BUTTON("seaskipper/destination_button.png", 135, 40),
    DESTINATION_LIST("seaskipper/destination_list_background.png", 151, 226),
    TRAVEL_BUTTON("seaskipper/travel_button.png", 151, 60),
    // endregion

    // region Territory Management
    TERRITORY_MANAGEMENT_BACKGROUND("territory_management/territory_management_background.png", 256, 136),
    TERRITORY_ITEM("territory_management/territory.png", 16, 16),
    TERRITORY_ITEM_HQ("territory_management/territory_hq.png", 16, 16),
    TERRITORY_ITEM_ALERT("territory_management/territory_alert.png", 16, 16),
    TERRITORY_SIDEBAR("territory_management/territory_sidebar.png", 20, 136),
    TERRITORY_LOADOUT("territory_management/territory_loadout.png", 16, 16),
    TERRITORY_MAP_MODE("territory_management/map_mode.png", 16, 16),
    TERRITORY_LIST_MODE("territory_management/list_mode.png", 16, 15),
    // endregion

    // region UI Components
    BACKGROUND_SPLASH("ui_components/background_splash.png", 1920, 1009),
    BANK_PANEL("ui_components/bank_panel.png", 100, 117),
    BULK_BUY_PANEL("ui_components/bulk_buy_panel.png", 160, 120),
    BUTTON_BOTTOM("ui_components/button_bottom.png", 64, 60),
    BUTTON_LEFT("ui_components/button_left.png", 48, 56),
    BUTTON_RIGHT("ui_components/button_right.png", 48, 56),
    BUTTON_TOP("ui_components/button_top.png", 128, 60),
    COLOR_PICKER_BACKGROUND("ui_components/color_picker_background.png", 442, 208),
    COLOR_PICKER_SHADERS_BACKGROUND("ui_components/color_picker_shaders_background.png", 442, 208),
    CONFIG_PROFILE_BACKGROUND("ui_components/config_profile_background.png", 160, 200),
    CONTAINER_SIDEBAR("ui_components/container_sidebar.png", 25, 136),
    EMERALD_COUNT_BACKGROUND("ui_components/emerald_count_background.png", 24, 24),
    EXIT_FLAG("ui_components/exit_flag.png", 73, 62),
    GEAR_ICONS("ui_components/gear_icons.png", 64, 192),
    HIGHLIGHT_WYNN("ui_components", "highlight_wynn", 32, 32),
    HIGHLIGHT_TAG("ui_components", "highlight_tag", 32, 32),
    HIGHLIGHT_CIRCLE_TRANSPARENT("ui_components", "highlight_circle_transparent", 32, 32),
    HIGHLIGHT_CIRCLE_OPAQUE("ui_components", "highlight_circle_opaque", 32, 32),
    HIGHLIGHT_CIRCLE_OUTLINE_LARGE("ui_components", "highlight_circle_outline_large", 32, 32),
    HIGHLIGHT_CIRCLE_OUTLINE_SMALL("ui_components", "highlight_circle_outline_small", 32, 32),
    HIGHLIGHT_BOX_TRANSPARENT("ui_components", "highlight_box_transparent", 32, 32),
    HIGHLIGHT_BOX_OPAQUE("ui_components", "highlight_box_opaque", 32, 32),
    HIGHLIGHT_BOX_GRADIENT_1("ui_components", "highlight_box_gradient_1", 32, 32),
    HIGHLIGHT_BOX_GRADIENT_2("ui_components", "highlight_box_gradient_2", 32, 32),
    HOTBAR_SELECTED_HIGHLIGHT("ui_components", "hotbar_selected_highlight", 32, 32),
    ITEM_FILTER_BACKGROUND("ui_components/item_filter_background.png", 358, 206),
    ITEM_SHARING_BACKGROUND("ui_components/item_sharing_background.png", 250, 100),
    LIST_SEARCH("ui_components/list_search.png", 133, 23),
    MOUNT_JUMP_BAR("ui_components/mount_jump_bar.png", 179, 24),
    OVERLAY_ORDERING_BACKGROUND("ui_components/overlay_ordering_background.png", 234, 206),
    OVERLAY_SELECTION_GUI("ui_components/overlay_selection_gui.png", 358, 206),
    PLAYER_VIEWER_BACKGROUND("ui_components/player_viewer_background.png", 126, 88),
    QUICK_JUMP_BUTTON("ui_components/quick_jump_button.png", 16, 32),
    SECRETS_BACKGROUND("ui_components/secrets_background.png", 350, 150),
    SCROLL_BACKGROUND("ui_components/scroll_background.png", 294, 198),
    SCROLL_BUTTON("ui_components/scroll_button.png", 7, 17),
    SETTINGS_WARNING_BACKGROUND("ui_components/settings_warning_background.png", 153, 106),
    SCROLLBAR_BACKGROUND("ui_components/generic_container_scrollbar.png", 25, 136),
    SCROLLBAR_BUTTON("ui_components/scroll_button_container.png", 12, 15),
    VIGNETTE("ui_components/vignette.png", 512, 512),
    WAYPOINT_MANAGER_BACKGROUND("ui_components/waypoint_manager_background.png", 358, 206),
    WIDGET_BACKGROUND_LONG("ui_components/widget_background_long.png", 198, 20),
    WOOD_STRIP("ui_components/wood_strip.png", 198, 20),
    // endregion

    // region Aspect
    ASPECT_ARCHER("aspect", "archer", 48, 48),
    ASPECT_ARCHER_FLAME("aspect", "flame_pink", 48, 48),
    ASPECT_ASSASSIN("aspect", "assassin", 48, 48),
    ASPECT_ASSASSIN_FLAME("aspect", "flame_purple", 48, 48),
    ASPECT_MAGE("aspect", "mage", 48, 48),
    ASPECT_MAGE_FLAME("aspect", "flame_yellow", 48, 48),
    ASPECT_SHAMAN("aspect", "shaman", 48, 48),
    ASPECT_SHAMAN_FLAME("aspect", "flame_blue", 48, 48),
    ASPECT_WARRIOR("aspect", "warrior", 48, 48),
    ASPECT_WARRIOR_FLAME("aspect", "flame_orange", 48, 48);
    // endregion

    private final Identifier identifier;
    private final Identifier atlas;
    private final int width;
    private final int height;
    private final boolean nineSliced;
    private final int left;
    private final int right;
    private final int top;
    private final int bottom;

    Texture(String name, int width, int height) {
        this.identifier = Identifier.fromNamespaceAndPath("wynntils", "textures/" + name);
        this.width = width;
        this.height = height;
        atlas = null;
        this.nineSliced = false;
        this.left = 0;
        this.right = 0;
        this.top = 0;
        this.bottom = 0;
    }

    Texture(String atlas, String name, int width, int height) {
        this.identifier = Identifier.fromNamespaceAndPath("wynntils", name);
        this.atlas = Identifier.fromNamespaceAndPath("wynntils", atlas);
        this.width = width;
        this.height = height;
        this.nineSliced = false;
        this.left = 0;
        this.right = 0;
        this.top = 0;
        this.bottom = 0;
    }

    Texture(String name, int width, int height, int left, int right, int top, int bottom) {
        this.identifier = Identifier.fromNamespaceAndPath("wynntils", "textures/" + name);
        this.width = width;
        this.height = height;
        atlas = null;
        this.nineSliced = true;
        this.left = left;
        this.right = right;
        this.top = top;
        this.bottom = bottom;
    }

    public Identifier atlas() {
        return atlas;
    }

    public Identifier identifier() {
        return identifier;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public boolean isNineSliced() {
        return nineSliced;
    }

    public int left() {
        return left;
    }

    public int right() {
        return right;
    }

    public int top() {
        return top;
    }

    public int bottom() {
        return bottom;
    }
}
