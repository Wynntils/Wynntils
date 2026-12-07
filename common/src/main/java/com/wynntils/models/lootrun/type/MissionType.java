/*
 * Copyright © Wynntils 2024-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.lootrun.type;

import java.util.Arrays;
import java.util.List;
import net.minecraft.ChatFormatting;

public enum MissionType {
    // Order these the same way like https://wynncraft.wiki.gg/wiki/Lootrunning#Missions
    UNKNOWN("Unknown", ChatFormatting.WHITE),
    FAILED("Failed", ChatFormatting.DARK_RED),

    CLEANSING_GREED("Cleansing Greed", ChatFormatting.YELLOW),
    MATERIALISM("Materialism", ChatFormatting.YELLOW),
    HOARDER("Hoarder", ChatFormatting.YELLOW),
    JESTERS_TRICK("Jester's Trick", ChatFormatting.YELLOW),
    INTEREST_SCHEME("Interest Scheme", ChatFormatting.YELLOW),
    ORPHIONS_GRACE("Orphion's Grace", ChatFormatting.BLUE),
    OPAL_OFFERING("Opal Offering", ChatFormatting.BLUE),
    GOURMAND("Gourmand", ChatFormatting.BLUE),
    ROUTE_INDIGO("Route Indigo", ChatFormatting.BLUE),
    OSTINATO("Ostinato", ChatFormatting.BLUE),
    PORPHYROPHOBIA("Porphyrophobia", ChatFormatting.DARK_PURPLE),
    RADIANT_HUNTER("Radiant Hunter", ChatFormatting.DARK_PURPLE),
    EQUILIBRIUM("Equilibrium", ChatFormatting.DARK_PURPLE),
    INNER_PEACE("Inner Peace", ChatFormatting.DARK_PURPLE),
    BRASS_TACKS("Brass Tacks", ChatFormatting.DARK_PURPLE),
    EXORCIST("Exorcist", ChatFormatting.DARK_PURPLE),
    OPTIMISM("Optimism", ChatFormatting.GOLD),
    HIGH_SPIRITS("High Spirits", ChatFormatting.GOLD),
    BELEZA_PURA("Beleza Pura", ChatFormatting.GOLD),
    BACKUP_BEAT("Backup Beat", ChatFormatting.GOLD),
    REQUIEM("Requiem", ChatFormatting.GREEN),
    STASIS("Stasis", ChatFormatting.GREEN),
    CHRONOKINESIS("Chronokinesis", ChatFormatting.GREEN),
    TRAINING_ARC("Training Arc", ChatFormatting.GREEN),
    THRILL_SEEKER("Thrill Seeker", ChatFormatting.RED),
    KNIFE_EDGE("Knife Edge", ChatFormatting.RED),
    KINGS_COURT("King's Court", ChatFormatting.RED),
    TEMPORAL_SPUR("Temporal Spur", ChatFormatting.RED),
    HIGH_ROLLER("High Roller", ChatFormatting.WHITE, 0, 1),
    REDEMPTION("Redemption", ChatFormatting.WHITE, 1, 0),
    SACRIFICIAL_RITUAL("Sacrificial Ritual", ChatFormatting.WHITE),
    COMPLETE_CHAOS("Complete Chaos", ChatFormatting.WHITE),
    BALANCING_ACT("Balancing Act", ChatFormatting.DARK_PURPLE);

    private final String name;
    private final ChatFormatting color;
    private final int sacrifices;
    private final int rerolls;

    MissionType(String name, ChatFormatting color) {
        this.name = name;
        this.color = color;
        this.sacrifices = 0;
        this.rerolls = 0;
    }

    MissionType(String name, ChatFormatting color, int sacrifices, int rerolls) {
        this.name = name;
        this.color = color;
        this.sacrifices = sacrifices;
        this.rerolls = rerolls;
    }

    public String getName() {
        return name;
    }

    public String getColoredName() {
        return color + name;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public int getSacrifices() {
        return sacrifices;
    }

    public int getRerolls() {
        return rerolls;
    }

    public static MissionType fromName(String name) {
        if (name == null) return UNKNOWN;
        // Bilingual mission labels include the original English name in parentheses.
        int originalName = name.lastIndexOf(" (");
        if (originalName > 0 && name.endsWith(")")) {
            name = name.substring(originalName + 2, name.length() - 1);
        }
        if ("心如止水".equals(name) || "內心澄明".equals(name)) return INNER_PEACE;
        if ("奥菲翁的恩惠".equals(name) || "Orphion 的恩典".equals(name)) return ORPHIONS_GRACE;
        name = name.replace('’', '\'');

        for (MissionType type : values()) {
            if (type == UNKNOWN || type == FAILED) continue;
            if (type.getName().equalsIgnoreCase(name)) {
                return type;
            }
        }

        return UNKNOWN;
    }

    public static List<MissionType> missionTypes() {
        return Arrays.stream(values())
                .filter(type -> type != UNKNOWN && type != FAILED)
                .toList();
    }
}
