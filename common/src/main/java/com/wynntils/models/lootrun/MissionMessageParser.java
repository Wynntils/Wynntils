/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.lootrun;

import com.wynntils.models.lootrun.type.MissionType;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

final class MissionMessageParser {
    enum Action {
        COMPLETE,
        REMOVE
    }

    record Update(Action action, MissionType mission) {}

    private static final String MISSION = MissionType.missionTypes().stream()
            .map(MissionType::getName)
            .map(Pattern::quote)
            .collect(Collectors.joining("|", "(?<mission>", ")"));
    private static final Pattern ANNOUNCEMENT = Pattern.compile(
            "Mission (?<action>Completed|Removed)(?:[:!]?\\s+" + MISSION + ")?[.!:]?", Pattern.CASE_INSENSITIVE);
    private static final Pattern COMPLETION_COUNT =
            Pattern.compile("You have finished [0-9]+ Missions?!|你完成了\\h*[0-9]+\\h*[项項]使命[！!]");
    private static final Pattern REMOVED = Pattern.compile(
            "You (?:have )?removed (?:(?:the )?mission |the )?" + MISSION + "(?: mission)?(?: from your Lootrun)?[.!]?",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern PASSIVE_REMOVAL = Pattern.compile(
            "(?:The (?:mission )?)?" + MISSION + "(?: mission)? (?:was|has been) removed(?: from your Lootrun)?[.!]?",
            Pattern.CASE_INSENSITIVE);

    // Recurring mission effects have a cyan, bold name, sometimes followed by effect text.
    private static final Pattern ACTIVE = Pattern.compile("§b§l" + MISSION + "(?![\\p{L}\\p{N}'])");

    // Wynncraft uses space-font glyphs between columns as well as for indentation.
    private static final String SPACER = "[À?\\p{Co}\\x{CFC00}-\\x{D03FF}]";
    private static final Pattern PADDING = Pattern.compile("^(?:\\h|" + SPACER + ")+|(?:\\h|" + SPACER + ")+$");
    private static final Pattern COLUMN_BREAK = Pattern.compile(SPACER + "+");
    private final Column left = new Column();
    private final Column right = new Column();
    private boolean standaloneCompletion;

    void parseMessage(String plain, String formatted, Consumer<Update> apply) {
        String[] rows = plain.replace('’', '\'').split("\\R", -1);
        String[] styledRows = formatted.replace('’', '\'').split("\\R", -1);
        for (int i = 0; i < rows.length; i++) {
            String row = PADDING.matcher(rows[i]).replaceAll("");
            if (row.isEmpty()) continue;

            Matcher separator = COLUMN_BREAK.matcher(row);
            if (separator.find()) {
                String first = row.substring(0, separator.start()).stripTrailing();
                String second = row.substring(separator.end()).strip();
                // A standalone completion header can be followed by a stat in the left
                // column and the completed mission name in the right column.
                if (standaloneCompletion
                        && left.pending == Action.COMPLETE
                        && right.pending == null
                        && first.startsWith("[")
                        && first.endsWith("]")
                        && MissionType.fromName(second) != MissionType.UNKNOWN) {
                    right.pending = Action.COMPLETE;
                }
                standaloneCompletion = false;
                accept(left.parse(first, styledRows[i], true), apply);
                accept(right.parse(second, styledRows[i], true), apply);
            } else {
                // The other column may end before the pending mission's detail row.
                Column column = left.pending == null && right.pending != null ? right : left;
                accept(column.parse(row, styledRows[i], false), apply);
                standaloneCompletion = column == left && left.pending == Action.COMPLETE;
                if (column == left) right.pending = null;
            }
        }
    }

    private static void accept(Update update, Consumer<Update> apply) {
        if (update != null) apply.accept(update);
    }

    Update parse(String plain, String formatted) {
        return left.parse(PADDING.matcher(plain).replaceAll(""), formatted, false);
    }

    private static final class Column {
        private Action pending;

        private Update parse(String line, String formatted, boolean hasNeighbor) {
            if (line.isEmpty()) return null;

            Matcher announcement = ANNOUNCEMENT.matcher(line);
            if (announcement.matches()) {
                pending = announcement.group("action").equalsIgnoreCase("Removed") ? Action.REMOVE : Action.COMPLETE;
                if (announcement.group("mission") == null) return null;
                return finish(MissionType.fromName(announcement.group("mission")));
            }
            if (line.equals("使命完成") || line.equals("任务完成")) {
                pending = Action.COMPLETE;
                return null;
            }

            if (pending == Action.COMPLETE && COMPLETION_COUNT.matcher(line).matches()) return null;

            if (pending != null) {
                MissionType mission = MissionType.fromName(line);
                if (mission != MissionType.UNKNOWN) return finish(mission);
                pending = null;
            }

            Matcher removal = REMOVED.matcher(line);
            if (removal.matches()) return new Update(Action.REMOVE, MissionType.fromName(removal.group("mission")));
            removal = PASSIVE_REMOVAL.matcher(line);
            if (removal.matches()) return new Update(Action.REMOVE, MissionType.fromName(removal.group("mission")));

            Matcher active = ACTIVE.matcher(formatted);
            while (active.find()) {
                String name = active.group("mission");
                if (!hasNeighbor || name.equals(line)) return new Update(Action.COMPLETE, MissionType.fromName(name));
            }
            return null;
        }

        private Update finish(MissionType mission) {
            Update update = new Update(pending, mission);
            pending = null;
            return update;
        }
    }

    void reset() {
        left.pending = null;
        right.pending = null;
        standaloneCompletion = false;
    }
}
