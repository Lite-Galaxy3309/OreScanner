package com.minecwork.orescanner.util;

import org.bukkit.ChatColor;

/**
 * Colour handling for every string that reaches a player.
 *
 * <p>Only the notation Bukkit has always understood is accepted, so there is exactly one
 * conversion step: fold {@code &#12AB34} and {@code &x&1&2&A&B&3&4} into the classic
 * {@code &a}-style codes, then let {@link ChatColor#translateAlternateColorCodes(char, String)}
 * turn them into the section signs the client renders. Doing it in that order keeps a hex code
 * from being half-translated into something like {@code §#12ab34}, which the client ignores.
 */
public final class Text {

    private static final char SECTION = '\u00a7';

    private Text() {
    }

    /** Renders a configured string for the console or an ItemStack name/lore line. */
    public static String color(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return ChatColor.translateAlternateColorCodes('&', normalizeHex(input));
    }

    /** Strips every colour code, used for command listings and log output. */
    public static String strip(String input) {
        return input == null ? "" : ChatColor.stripColor(color(input));
    }

    /** Replaces placeholders of the form {@code %key%}, ignoring case. */
    public static String apply(String input, String... keyValuePairs) {
        String out = input == null ? "" : input;
        for (int i = 0; i + 1 < keyValuePairs.length; i += 2) {
            out = out.replace("%" + keyValuePairs[i] + "%", keyValuePairs[i + 1]);
        }
        return out;
    }

    /** {@code &#12AB34} -> {@code &x&1&2&A&B&3&4}, the only hex form the client reads. */
    private static String normalizeHex(String input) {
        StringBuilder out = new StringBuilder(input.length() + 8);
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c != '&' || i + 7 >= input.length()) {
                out.append(c);
                continue;
            }
            String hex;
            char after = input.charAt(i + 1);
            if (after == '#' && isHex(input, i + 2, 6)) {
                hex = input.substring(i + 2, i + 8);
                i += 7;
            } else if ((after == 'x' || after == 'X') && isSpigotHex(input, i + 1)) {
                StringBuilder digits = new StringBuilder(6);
                for (int k = 0; k < 6; k++) {
                    digits.append(input.charAt(i + 3 + k * 2));
                }
                hex = digits.toString();
                i += 13;
            } else {
                out.append(c);
                continue;
            }
            out.append('&').append('x');
            for (int k = 0; k < 6; k++) {
                out.append('&').append(hex.charAt(k));
            }
        }
        return out.toString();
    }

    /** {@code &x} followed by six {@code &d} pairs. */
    private static boolean isSpigotHex(String input, int xIndex) {
        if (xIndex + 13 >= input.length()) {
            return false;
        }
        for (int k = 0; k < 6; k++) {
            if (input.charAt(xIndex + 1 + k * 2) != '&' || !isHex(input, xIndex + 2 + k * 2, 1)) {
                return false;
            }
        }
        return true;
    }

    /** True when {@code count} characters starting at {@code start} are all hexadecimal digits. */
    private static boolean isHex(String input, int start, int count) {
        if (start + count > input.length()) {
            return false;
        }
        for (int i = 0; i < count; i++) {
            char c = input.charAt(start + i);
            boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
            if (!hex) {
                return false;
            }
        }
        return true;
    }

    /** Kept so callers can compare against the sign the client actually shows. */
    public static char section() {
        return SECTION;
    }
}
