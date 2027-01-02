/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Collectors;

// Used for the text of custom items, like their name, since links can't contain spaces or special characters.
// For example, "GXP Necklace" is stored as "GXPNecklace-L6". The allowed characters come first, and "L6" is the number
// 387, which means that character 32 (a space) belongs at position 3: 32 * 12 possible positions + 3 = 387.
//
// This is the algorithm behind Punycode with different parameters, see https://www.rfc-editor.org/rfc/rfc3492
public final class WynnBuilderBootstring {
    // The number of digits in
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/utils.js#L697
    private static final int BASE = 62;
    // The other parameters are from
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/custom.js#L68
    // in the order of
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/utils.js#L713
    private static final int MIN_THRESHOLD = 1;
    private static final int MAX_THRESHOLD = 52;
    private static final int INITIAL_BIAS = 104;
    private static final int DAMP = 700;
    private static final int SKEW = 38;
    private static final char DELIMITER = '-';

    public static String encode(String text) {
        List<Integer> codePoints = text.codePoints().boxed().toList();
        String allowed = codePoints.stream()
                .filter(WynnBuilderBootstring::isAllowed)
                .map(Character::toString)
                .collect(Collectors.joining());
        TreeSet<Integer> others = codePoints.stream()
                .filter(codePoint -> !isAllowed(codePoint))
                .collect(Collectors.toCollection(TreeSet::new));

        StringBuilder encoded = new StringBuilder(allowed);
        if (!allowed.isEmpty()) {
            encoded.append(DELIMITER);
        }

        int count = allowed.length();
        int bias = INITIAL_BIAS;
        int delta = 0;
        int next = 0;
        boolean first = true;
        for (int other : others) {
            delta += (other - next) * (count + 1);
            next = other;

            for (int codePoint : codePoints) {
                if (codePoint < next || isAllowed(codePoint)) {
                    delta++;
                }
                if (codePoint == next) {
                    encodeNumber(encoded, delta, bias);
                    count++;
                    bias = adaptBias(delta, count, first);
                    delta = 0;
                    first = false;
                }
            }

            delta++;
            next++;
        }

        return encoded.toString();
    }

    public static String decode(String encoded) {
        int delimiter = encoded.lastIndexOf(DELIMITER);
        List<Integer> codePoints = new ArrayList<>(encoded.substring(0, Math.max(0, delimiter))
                .codePoints()
                .boxed()
                .toList());

        int position = delimiter + 1;
        int bias = INITIAL_BIAS;
        int index = 0;
        int codePoint = 0;
        boolean first = true;
        while (position < encoded.length()) {
            int delta = 0;
            int weight = 1;
            for (int i = 0; ; i++) {
                if (position >= encoded.length()) {
                    throw new IllegalArgumentException("Malformed text in link");
                }

                int digit = WynnBuilderBitReader.DIGITS.indexOf(encoded.charAt(position++));
                int threshold = getThreshold(i, bias);
                delta += digit * weight;
                if (digit < threshold) break;
                weight *= BASE - threshold;
            }

            // The position after the previously inserted character is where the next one starts
            index += first ? delta : delta + 1;
            int count = codePoints.size() + 1;
            codePoint += index / count;
            index %= count;
            if (index < 0 || !Character.isValidCodePoint(codePoint)) {
                throw new IllegalArgumentException("Malformed text in link");
            }

            codePoints.add(index, codePoint);
            bias = adaptBias(delta, count, first);
            first = false;
        }

        return codePoints.stream().map(Character::toString).collect(Collectors.joining());
    }

    private static boolean isAllowed(int codePoint) {
        return WynnBuilderBitReader.DIGITS.indexOf(codePoint) != -1;
    }

    private static void encodeNumber(StringBuilder encoded, int number, int bias) {
        int remaining = number;
        for (int i = 0; ; i++) {
            int threshold = getThreshold(i, bias);
            if (remaining < threshold) break;

            int digit = threshold + (remaining - threshold) % (BASE - threshold);
            encoded.append(WynnBuilderBitReader.DIGITS.charAt(digit));
            remaining = (remaining - threshold) / (BASE - threshold);
        }
        encoded.append(WynnBuilderBitReader.DIGITS.charAt(remaining));
    }

    private static int getThreshold(int position, int bias) {
        return Math.clamp(BASE * (position + 1) - bias, MIN_THRESHOLD, MAX_THRESHOLD);
    }

    private static int adaptBias(int delta, int count, boolean first) {
        int adapted = (first ? delta / DAMP : delta / 2) / count;
        int bias = 0;
        while (adapted > (BASE - MIN_THRESHOLD) * MAX_THRESHOLD / 2) {
            adapted /= BASE - MIN_THRESHOLD;
            bias += BASE;
        }
        return bias + (BASE - MIN_THRESHOLD + 1) * adapted / (adapted + SKEW);
    }
}
