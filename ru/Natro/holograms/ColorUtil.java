package ru.Natro.holograms.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ColorUtil {

    private static final Pattern RGB_PATTERN = Pattern.compile("&#([0-9a-fA-F]{6})");
    private static final Pattern COLOR_CODE_PATTERN = Pattern.compile("&([0-9a-fklmnorz])", Pattern.CASE_INSENSITIVE);
    private static final String[] RAINBOW_COLORS = {
            "§c", "§6", "§e", "§a", "§b", "§9", "§d"
    };

    private static volatile int rainbowOffset = 0;

    public static String parseColors(String input) {
        if (input == null || input.isEmpty()) return input;

        String result = convertRgb(input);
        result = convertStandardCodes(result);

        return result;
    }

    private static String convertStandardCodes(String input) {
        if (input == null || input.isEmpty()) return input;

        StringBuilder sb = new StringBuilder();
        Matcher matcher = COLOR_CODE_PATTERN.matcher(input);
        int last = 0;
        while (matcher.find()) {
            sb.append(input, last, matcher.start());
            sb.append('§').append(matcher.group(1).toLowerCase());
            last = matcher.end();
        }
        sb.append(input.substring(last));
        return sb.toString();
    }

    public static String convertRgb(String input) {
        if (input == null || input.isEmpty()) return input;

        StringBuffer sb = new StringBuffer();
        Matcher matcher = RGB_PATTERN.matcher(input);
        while (matcher.find()) {
            String hex = matcher.group(1);
            StringBuilder replacement = new StringBuilder("§x");
            for (char c : hex.toCharArray()) {
                replacement.append('§').append(c);
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement.toString()));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    public static String applyRainbow(String input) {
        if (input == null || input.isEmpty() || !input.contains("§z")) return input;

        StringBuilder sb = new StringBuilder();
        int colorIndex = rainbowOffset;
        boolean inRainbow = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (c == '§' && i + 1 < input.length()) {
                char next = input.charAt(i + 1);
                if (next == 'z') {
                    inRainbow = true;
                    colorIndex = rainbowOffset;
                    i++;
                    continue;
                } else if (next == 'r') {
                    inRainbow = false;
                    sb.append("§r");
                    i++;
                    continue;
                }
            }

            if (inRainbow && c != '§') {
                sb.append(RAINBOW_COLORS[colorIndex % RAINBOW_COLORS.length]);
                colorIndex++;
            }

            sb.append(c);
        }

        return sb.toString();
    }

    public static String stripRainbowMarker(String input) {
        if (input == null) return null;
        return input.replace("&z", "§z");
    }

    public static void shiftRainbowOffset() {
        rainbowOffset = (rainbowOffset + 1) % RAINBOW_COLORS.length;
    }
}
