/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.lootrun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.wynntils.models.lootrun.type.LootrunMissionDetails;
import com.wynntils.models.lootrun.type.MissionType;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TestMissionMessages {
    private final MissionMessageParser parser = new MissionMessageParser();

    @Test
    void recognizesEveryMissionAfterACompletionHeader() {
        assertEquals(MissionType.BALANCING_ACT, MissionType.fromName("Balancing Act"));
        for (MissionType mission : MissionType.missionTypes()) {
            assertNull(parser.parse("À Mission Completed!", "§b§lMission Completed!"));
            var update = parser.parse("  " + mission.getName(), "§d§l" + mission.getName());
            assertEquals(new MissionMessageParser.Update(MissionMessageParser.Action.COMPLETE, mission), update);
        }
    }

    @Test
    void removalTakesPrecedenceOverActiveEffectFormatting() {
        assertNull(parser.parse("Mission Removed", "§8§lMission Removed"));
        var update = parser.parse("Balancing Act", "§b§lBalancing Act");
        assertEquals(
                new MissionMessageParser.Update(MissionMessageParser.Action.REMOVE, MissionType.BALANCING_ACT), update);
        assertEquals(update, parser.parse("Mission Removed: Balancing Act", ""));
        assertEquals(update, parser.parse("You have removed the Balancing Act mission!", ""));
        assertEquals(update, parser.parse("Balancing Act was removed from your Lootrun.", ""));
    }

    @Test
    void ignoresOffersAndInterruptedAnnouncements() {
        assertNull(parser.parse("Remove a completed Mission, out of 2", ""));
        assertNull(parser.parse("Mission Removed", ""));
        assertNull(parser.parse("Choose a Beacon!", ""));
        assertNull(parser.parse("High Roller", "§7High Roller"));
        assertNull(parser.parse("Mission Removed", ""));
        parser.reset();
        assertNull(parser.parse("High Roller", "§7High Roller"));
        var update = parser.parse("Balancing Act", "§b§lBalancing Act");
        assertEquals(MissionMessageParser.Action.COMPLETE, update.action());
    }

    @Test
    void removesHighRollerFromTheLeftColumnOfTheServerMessage() {
        String space = "\uDB00\uDC62";
        String[] rows = {
            space + "Mission Removed" + space + "Temporal Spur",
            space + "High Roller" + space + "[-120 seconds]",
            space + space + "[+1 Challenge]",
            ""
        };
        String[] styled = {
            space + "§8§lMission Removed§r" + space + "§b§lTemporal Spur",
            space + "§7High Roller§r" + space + "§7[-120 seconds]",
            space + space + "§7[+1 Challenge]",
            ""
        };
        var expected = List.of(
                new MissionMessageParser.Update(MissionMessageParser.Action.COMPLETE, MissionType.TEMPORAL_SPUR),
                new MissionMessageParser.Update(MissionMessageParser.Action.REMOVE, MissionType.HIGH_ROLLER));
        List<MissionMessageParser.Update> updates = new ArrayList<>();
        for (int i = 0; i < rows.length; i++) {
            parser.parseMessage(rows[i], styled[i], updates::add);
        }
        assertEquals(expected, updates);
        updates.clear();
        parser.parseMessage(String.join("\n", rows), String.join("\n", styled), updates::add);
        assertEquals(expected, updates);
    }

    @Test
    void tracksConcurrentMissionEffectsInBothColumns() {
        List<MissionMessageParser.Update> updates = new ArrayList<>();
        parser.parseMessage("?Balancing Act?Temporal Spur", "?§b§lBalancing Act§r?§b§lTemporal Spur", updates::add);
        assertEquals(
                List.of(
                        new MissionMessageParser.Update(
                                MissionMessageParser.Action.COMPLETE, MissionType.BALANCING_ACT),
                        new MissionMessageParser.Update(
                                MissionMessageParser.Action.COMPLETE, MissionType.TEMPORAL_SPUR)),
                updates);
    }

    @Test
    void recordsOrphionsGraceWhenCompletionIsInTheRightColumn() {
        List<MissionMessageParser.Update> updates = new ArrayList<>();
        parser.parseMessage(
                "?Curses?Mission Completed\n?[+1 Enemy Health]?Orphion's Grace",
                "?§5§lCurses§r?§b§lMission Completed\n?§7[+1 Enemy Health]§r?§7Orphion's Grace",
                updates::add);
        assertEquals(
                List.of(new MissionMessageParser.Update(
                        MissionMessageParser.Action.COMPLETE, MissionType.ORPHIONS_GRACE)),
                updates);
    }

    @Test
    void standaloneCompletionCanPrecedeAStatAndLocalizedMissionName() {
        for (String name : List.of("Orphion’s Grace", "奥菲翁的恩惠", "Orphion 的恩典")) {
            List<MissionMessageParser.Update> updates = new ArrayList<>();
            parser.parseMessage("?Mission Completed", "?§b§lMission Completed", updates::add);
            parser.parseMessage("?[+2 Enemy Resistance]?" + name, "?§7[+2 Enemy Resistance]§r?§7" + name, updates::add);
            assertEquals(
                    List.of(new MissionMessageParser.Update(
                            MissionMessageParser.Action.COMPLETE, MissionType.ORPHIONS_GRACE)),
                    updates);
        }
    }

    @Test
    void keepsRemovalAndCompletionInTheirOwnColumns() {
        List<MissionMessageParser.Update> updates = new ArrayList<>();
        parser.parseMessage(
                "?Mission Removed?Mission Completed\n?High Roller?Orphion's Grace",
                "?§8§lMission Removed§r?§b§lMission Completed\n?§7High Roller§r?§7Orphion's Grace",
                updates::add);
        assertEquals(
                List.of(
                        new MissionMessageParser.Update(MissionMessageParser.Action.REMOVE, MissionType.HIGH_ROLLER),
                        new MissionMessageParser.Update(
                                MissionMessageParser.Action.COMPLETE, MissionType.ORPHIONS_GRACE)),
                updates);
    }

    @Test
    void doesNotRecordOrphionsGraceWhenOnlyStarted() {
        List<MissionMessageParser.Update> updates = new ArrayList<>();
        parser.parseMessage("?Curses?Mission Started", "?§5§lCurses§r?§b§lMission Started", updates::add);
        parser.parseMessage(
                "?[+1 Enemy Health]?Orphion's Grace", "?§7[+1 Enemy Health]§r?§7Orphion's Grace", updates::add);
        assertTrue(updates.isEmpty());
    }

    @Test
    void keepsTheCompletionHeaderUntilTheNameAfterTheMissionCount() {
        String space = "\uDB00\uDC62";
        var updates = new ArrayList<MissionMessageParser.Update>();
        parser.parseMessage(space + "Mission Completed", space + "§b§lMission Completed", updates::add);
        parser.parseMessage(
                space + "You have finished 1 Mission!", space + "§7You have finished 1 Mission!", updates::add);
        parser.parseMessage("", "", updates::add);
        assertTrue(updates.isEmpty());
        parser.parseMessage(space + "Inner Peace", space + "§eInner Peace", updates::add);
        parser.parseMessage(space + "Curses are now 33% less", space + "§7Curses are now 33% less", updates::add);
        assertEquals(
                List.of(new MissionMessageParser.Update(MissionMessageParser.Action.COMPLETE, MissionType.INNER_PEACE)),
                updates);
    }

    @Test
    void missionCountOnlyContinuesAnExistingCompletion() {
        var updates = new ArrayList<MissionMessageParser.Update>();
        parser.parseMessage(
                "You have finished 1 Mission!\nInner Peace",
                "§7You have finished 1 Mission!\n§eInner Peace",
                updates::add);
        parser.parseMessage(
                "Mission Removed\nYou have finished 1 Mission!\nInner Peace",
                "§8§lMission Removed\n§7You have finished 1 Mission!\n§eInner Peace",
                updates::add);
        assertTrue(updates.isEmpty());
        parser.parseMessage("使命完成\n你完成了 1 项使命！\n\n心如止水", "使命完成\n你完成了 1 项使命！\n\n心如止水", updates::add);
        assertEquals(
                List.of(new MissionMessageParser.Update(MissionMessageParser.Action.COMPLETE, MissionType.INNER_PEACE)),
                updates);
    }

    @Test
    void tracksInnerPeaceAcrossLocalizedAndPaddedMissionRows() {
        var updates = new ArrayList<MissionMessageParser.Update>();
        for (String name : List.of("Inner Peace", "心如止水", "內心澄明", "心如止水 (Inner Peace)")) {
            String row = "?[+1 Enemy Damage]?" + name + "\uDB00\uDC01";
            parser.parseMessage("?Curses?使命完成", "?§5§lCurses§r?§b§l使命完成", updates::add);
            parser.parseMessage(row, row, updates::add);
            parser.parseMessage("?Mission Removed\n?" + name, "?§8§lMission Removed\n?§7" + name, updates::add);
            assertEquals(
                    List.of(
                            new MissionMessageParser.Update(
                                    MissionMessageParser.Action.COMPLETE, MissionType.INNER_PEACE),
                            new MissionMessageParser.Update(
                                    MissionMessageParser.Action.REMOVE, MissionType.INNER_PEACE)),
                    updates);
            updates.clear();
        }
        parser.parseMessage(
                "?Curses?Mission Started\n?[+1 Enemy Damage]?Inner Peace",
                "?§5§lCurses§r?§b§lMission Started\n?§7[+1 Enemy Damage]§r?§7Inner Peace",
                updates::add);
        assertTrue(updates.isEmpty());
    }

    @Test
    void localizedReplayCannotRemoveTheAdjacentEffect() {
        List<MissionMessageParser.Update> updates = new ArrayList<>();
        parser.parseMessage(
                "?Mission Removed?Temporal Spur\n?   Ŀ ?[-120 seconds]\n??[+1   ս]\n",
                "?§8§lMission Removed§r?§b§lTemporal Spur\n?§7   Ŀ §r?§7[-120 seconds]\n??§7[+1   ս]\n",
                updates::add);
        assertEquals(
                List.of(new MissionMessageParser.Update(
                        MissionMessageParser.Action.COMPLETE, MissionType.TEMPORAL_SPUR)),
                updates);
    }

    @Test
    void removalClosesOnlyThatSlotAndAllowsReacquisition() {
        LootrunMissionDetails details = new LootrunMissionDetails();
        details.setMissions(List.of(MissionType.HIGH_ROLLER, MissionType.BALANCING_ACT, MissionType.REDEMPTION));
        assertFalse(details.addMissionIfAbsent(MissionType.BALANCING_ACT));
        assertTrue(details.removeMission(MissionType.BALANCING_ACT));
        assertFalse(details.removeMission(MissionType.BALANCING_ACT));
        assertEquals(List.of(MissionType.HIGH_ROLLER, MissionType.REDEMPTION), details.getMissions());
        assertTrue(details.addMissionIfAbsent(MissionType.BALANCING_ACT));
        assertEquals(
                List.of(MissionType.HIGH_ROLLER, MissionType.REDEMPTION, MissionType.BALANCING_ACT),
                details.getMissions());
    }
}
