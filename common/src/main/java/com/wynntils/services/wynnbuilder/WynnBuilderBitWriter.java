/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder;

import java.util.ArrayList;
import java.util.List;

public final class WynnBuilderBitWriter {
    private final List<Boolean> bits = new ArrayList<>();

    public void write(int value, int bitCount) {
        if (value < 0 || value >= 1 << bitCount) {
            throw new IllegalArgumentException(value + " does not fit in " + bitCount + " bits");
        }

        for (int i = 0; i < bitCount; i++) {
            bits.add((value >> i & 1) == 1);
        }
    }

    public void writeSigned(int value, int bitCount) {
        int limit = 1 << (bitCount - 1);
        if (value < -limit || value >= limit) {
            throw new IllegalArgumentException(value + " does not fit in " + bitCount + " signed bits");
        }

        write(value & ((1 << bitCount) - 1), bitCount);
    }

    public void writeFlag(boolean flag) {
        bits.add(flag);
    }

    public void writeAll(List<Boolean> values) {
        bits.addAll(values);
    }

    public List<Boolean> getBits() {
        return List.copyOf(bits);
    }

    public int getPosition() {
        return bits.size();
    }

    public String toHash() {
        StringBuilder hash = new StringBuilder();

        for (int start = 0; start < bits.size(); start += WynnBuilderBitReader.BITS_PER_CHARACTER) {
            int value = 0;
            for (int i = 0; i < WynnBuilderBitReader.BITS_PER_CHARACTER && start + i < bits.size(); i++) {
                if (bits.get(start + i)) {
                    value |= 1 << i;
                }
            }
            hash.append(WynnBuilderBitReader.DIGITS.charAt(value));
        }

        return hash.toString();
    }
}
