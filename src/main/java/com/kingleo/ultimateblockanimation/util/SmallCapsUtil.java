package com.kingleo.ultimateblockanimation.util;

/**
 * Converts standard ASCII letters into clean Unicode Small Caps while preserving
 * legacy color codes (&a, &#RRGGBB, &x&r&r&g&g&b&b), numbers, and punctuation.
 */
public final class SmallCapsUtil {

    private static final String NORMAL = "abcdefghijklmnopqrstuvwxyz";
    private static final String SMALL  = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ";

    private SmallCapsUtil() {
    }

    public static String toSmallCaps(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length());
        int len = input.length();
        for (int i = 0; i < len; i++) {
            char c = input.charAt(i);
            // Preserve color codes: &#RRGGBB or &<code>
            if ((c == '&' || c == '§') && i + 1 < len) {
                char next = input.charAt(i + 1);
                if (next == '#' && i + 7 < len) {
                    sb.append(input, i, i + 8);
                    i += 7;
                    continue;
                }
                sb.append(c).append(next);
                i++;
                continue;
            }
            // Preserve %placeholder% tokens
            if (c == '%') {
                int end = input.indexOf('%', i + 1);
                if (end > i + 1 && end - i <= 24) {
                    sb.append(input, i, end + 1);
                    i = end;
                    continue;
                }
            }
            char lower = Character.toLowerCase(c);
            int idx = NORMAL.indexOf(lower);
            if (idx >= 0) {
                sb.append(SMALL.charAt(idx));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
