/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.fog;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class TestDiscoveryRecord {
    @Test
    public void nothingIsDiscoveredInitially() {
        DiscoveryRecord record = new DiscoveryRecord();

        Assertions.assertFalse(record.isDiscovered(0, 0));
    }

    @Test
    public void revealMarksTheSquareOfChunksAroundThePosition() {
        DiscoveryRecord record = new DiscoveryRecord();

        record.reveal(100, -200, 1, RevealShape.SQUARE);

        // Sample chunk is (6, -13); radius 1 covers chunks 5..7 x -14..-12
        Assertions.assertTrue(record.isDiscovered(80, -224)); // chunk (5, -14)
        Assertions.assertTrue(record.isDiscovered(127, -177)); // chunk (7, -12)
        Assertions.assertFalse(record.isDiscovered(79, -200)); // chunk (4, -13)
        Assertions.assertFalse(record.isDiscovered(128, -200)); // chunk (8, -13)
        Assertions.assertFalse(record.isDiscovered(100, -225)); // chunk (6, -15)
        Assertions.assertFalse(record.isDiscovered(100, -176)); // chunk (6, -11)
    }

    @Test
    public void everyBlockInsideARevealedChunkIsDiscovered() {
        DiscoveryRecord record = new DiscoveryRecord();
        record.reveal(-1, -1, 0, RevealShape.SQUARE); // chunk (-1, -1) = blocks -16..-1

        for (int x = -16; x <= -1; x++) {
            for (int z = -16; z <= -1; z++) {
                Assertions.assertTrue(record.isDiscovered(x + 0.5, z + 0.5), x + "," + z);
            }
        }
        Assertions.assertFalse(record.isDiscovered(0, -1));
        Assertions.assertFalse(record.isDiscovered(-17, -1));
    }

    @Test
    public void radiusEightRevealsSeventeenChunksAcross() {
        DiscoveryRecord record = new DiscoveryRecord();
        record.reveal(0, 0, 8, RevealShape.SQUARE); // chunk (0, 0); covers -8..8

        Assertions.assertTrue(record.isDiscovered(-128, -128)); // chunk (-8, -8)
        Assertions.assertTrue(record.isDiscovered(143, 143)); // chunk (8, 8)
        Assertions.assertFalse(record.isDiscovered(-129, 0)); // chunk (-9, 0)
        Assertions.assertFalse(record.isDiscovered(144, 0)); // chunk (9, 0)
        Assertions.assertTrue(record.isDiscoveredChunk(8, -8));
        Assertions.assertFalse(record.isDiscoveredChunk(9, -8));
    }

    @Test
    public void circleRevealDropsTheCornersOfTheSquare() {
        DiscoveryRecord record = new DiscoveryRecord();

        record.reveal(8, 8, 1, RevealShape.CIRCLE); // chunk (0, 0)

        Assertions.assertTrue(record.isDiscoveredChunk(0, 0));
        Assertions.assertTrue(record.isDiscoveredChunk(1, 0));
        Assertions.assertTrue(record.isDiscoveredChunk(0, -1));
        Assertions.assertFalse(record.isDiscoveredChunk(1, 1));
        Assertions.assertFalse(record.isDiscoveredChunk(-1, -1));
    }

    @Test
    public void circleRevealRadiusThreeMatchesChunkCentreDistance() {
        DiscoveryRecord record = new DiscoveryRecord();

        record.reveal(8, 8, 3, RevealShape.CIRCLE); // chunk (0, 0)

        Assertions.assertTrue(record.isDiscoveredChunk(3, 0)); // distance 3
        Assertions.assertTrue(record.isDiscoveredChunk(2, 2)); // distance sqrt(8)
        Assertions.assertFalse(record.isDiscoveredChunk(3, 1)); // distance sqrt(10)
        Assertions.assertFalse(record.isDiscoveredChunk(3, 3));
        Assertions.assertEquals(29, record.discoveredChunkCount());
    }

    @Test
    public void revealAreaMarksEveryChunkTouchingTheBox() {
        DiscoveryRecord record = new DiscoveryRecord();

        record.revealArea(-20, 0, 40, 15); // touches chunks -2..2 in x, 0 in z

        Assertions.assertTrue(record.isDiscoveredChunk(-2, 0));
        Assertions.assertTrue(record.isDiscoveredChunk(2, 0));
        Assertions.assertFalse(record.isDiscoveredChunk(-3, 0));
        Assertions.assertFalse(record.isDiscoveredChunk(3, 0));
        Assertions.assertFalse(record.isDiscoveredChunk(0, 1));
        Assertions.assertFalse(record.isDiscoveredChunk(0, -1));
        Assertions.assertEquals(5, record.discoveredChunkCount());
    }

    @Test
    public void savingAndLoadingKeepsExactlyTheDiscoveredChunks() {
        Gson gson = new GsonBuilder()
                .registerTypeAdapter(DiscoveryRecord.class, new DiscoveryRecord.DiscoveryRecordSerializer())
                .create();
        DiscoveryRecord record = new DiscoveryRecord();
        record.reveal(-8, 8, 8, RevealShape.CIRCLE); // crosses from negative to positive in both directions
        record.reveal(20000, -15000, 0, RevealShape.SQUARE);

        DiscoveryRecord loaded = gson.fromJson(gson.toJson(record), DiscoveryRecord.class);

        Assertions.assertEquals(record.discoveredChunkCount(), loaded.discoveredChunkCount());
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                Assertions.assertEquals(record.isDiscoveredChunk(x, z), loaded.isDiscoveredChunk(x, z), x + "," + z);
            }
        }
        Assertions.assertTrue(loaded.isDiscovered(20000, -15000));
    }

    @Test
    public void aFullyDiscoveredMapStaysSmallWhenSaved() {
        DiscoveryRecord record = new DiscoveryRecord();
        record.revealArea(-2560, -6144, 2047, -1); // the main map

        String json = new DiscoveryRecord.DiscoveryRecordSerializer()
                .serialize(record, null, null)
                .toString();

        Assertions.assertTrue(json.length() < 25_000, "was " + json.length());
    }
}
