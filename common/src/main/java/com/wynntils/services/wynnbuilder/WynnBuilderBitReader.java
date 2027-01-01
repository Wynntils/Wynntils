/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder;

import java.util.ArrayList;
import java.util.List;

// The characters are in the same order as in
// https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/utils.js#L105
public final class WynnBuilderBitReader {
    static final String DIGITS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz+-";
    static final int BITS_PER_CHARACTER = 6;

    private final List<Boolean> bits;
    private int position = 0;

    public WynnBuilderBitReader(String hash) {
        bits = new ArrayList<>(hash.length() * BITS_PER_CHARACTER);

        for (char character : hash.toCharArray()) {
            int value = DIGITS.indexOf(character);
            if (value == -1) {
                throw new IllegalArgumentException("Invalid character in link: " + character);
            }

            // The lowest bit comes first
            for (int i = 0; i < BITS_PER_CHARACTER; i++) {
                bits.add((value >> i & 1) == 1);
            }
        }
    }

    public int read(int bitCount) {
        requireBits(bitCount);

        int value = 0;
        for (int i = 0; i < bitCount; i++) {
            if (bits.get(position++)) {
                value |= 1 << i;
            }
        }
        return value;
    }

    public int readSigned(int bitCount) {
        int unusedBits = Integer.SIZE - bitCount;
        return read(bitCount) << unusedBits >> unusedBits;
    }

    public boolean readFlag() {
        return read(1) == 1;
    }

    public void skip(int bitCount) {
        requireBits(bitCount);
        position += bitCount;
    }

    public int getPosition() {
        return position;
    }

    public List<Boolean> readRemaining() {
        List<Boolean> remaining = List.copyOf(bits.subList(position, bits.size()));
        position = bits.size();
        return remaining;
    }

    private void requireBits(int bitCount) {
        if (bitCount > bits.size() - position) {
            throw new IllegalArgumentException("Link is incomplete");
        }
    }
}
