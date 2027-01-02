/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.abilities.bossbars;

import com.wynntils.handlers.bossbar.TrackedBar;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OnTheBrinkBar extends TrackedBar {
    private static final Pattern ON_THE_BRINK_PATTERN = Pattern.compile("§cOn the Brink: (?<onTheBrink>\\d+) §r\uE008");

    private int onTheBrink = 0;

    public OnTheBrinkBar() {
        super(ON_THE_BRINK_PATTERN);
    }

    public int getOnTheBrink() {
        return onTheBrink;
    }

    @Override
    public void onUpdateName(Matcher match) {
        onTheBrink = Integer.parseInt(match.group("onTheBrink"));
    }

    @Override
    public void onUpdateProgress(float progress) {
        updateValue((int) (progress * 100), 100);
    }
}
