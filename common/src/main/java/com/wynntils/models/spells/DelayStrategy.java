/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.spells;

@FunctionalInterface
interface DelayStrategy {
    void sleep(int delayMs) throws InterruptedException;
}
