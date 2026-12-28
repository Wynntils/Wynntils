/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.fog;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class TestRevealAnimation {
    private static final long CENTER = DiscoveryRecord.chunkKey(-3, 5);

    @Test
    public void theClockWaitsForTheFirstDraw() {
        RevealAnimation animation = row(5);

        Assertions.assertFalse(animation.isFinished(1_000_000));
        Assertions.assertEquals(0, animation.visibility(-3, 5, 1_000_000));

        animation.start(1_000_000);
        animation.start(1_001_000); // later frames must not restart it
        Assertions.assertFalse(animation.isFinished(1_001_400));
        Assertions.assertTrue(animation.isFinished(1_001_500));
    }

    @Test
    public void fogClearsOutwardsAndNeverComesBack() {
        RevealAnimation animation = row(30);
        animation.start(0);

        float[] previous = new float[30];
        for (int now = 0; now <= 4000; now += 50) {
            for (int i = 0; i < 30; i++) {
                float visibility = animation.visibility(-3 + i, 5, now);
                Assertions.assertTrue(visibility >= previous[i]);
                if (i > 0) Assertions.assertTrue(visibility <= previous[i - 1]);
                previous[i] = visibility;
            }
        }
        for (float visibility : previous) {
            Assertions.assertEquals(1, visibility);
        }
    }

    @Test
    public void durationIsClamped() {
        RevealAnimation small = row(1);
        RevealAnimation large = row(500);
        small.start(0);
        large.start(0);

        Assertions.assertFalse(small.isFinished(1499));
        Assertions.assertTrue(small.isFinished(1500));
        Assertions.assertFalse(large.isFinished(3999));
        Assertions.assertTrue(large.isFinished(4000));
    }

    @Test
    public void touchesOnlyRangesHoldingItsChunks() {
        RevealAnimation animation = row(5);

        Assertions.assertTrue(animation.touches(1, 0, 20, 20));
        Assertions.assertFalse(animation.touches(2, 0, 20, 20));
    }

    /** Chunks in a line going east from the center. */
    private static RevealAnimation row(int length) {
        Set<Long> chunks = new HashSet<>();
        for (int i = 0; i < length; i++) {
            chunks.add(DiscoveryRecord.chunkKey(-3 + i, 5));
        }
        return new RevealAnimation(CENTER, chunks);
    }
}
