package com.example.audiomfccdemo.data;

import java.util.Locale;
import java.util.regex.Pattern;

public final class NameUtils {
    private static final Pattern VALID_NAME = Pattern.compile("^[a-zA-Z0-9_]+$");
    private static final Pattern TRAILING_DIGITS = Pattern.compile("\\d+$");

    private NameUtils() {}

    public static String normalizeName(String raw) {
        if (raw == null) return "";
        return raw.trim().toLowerCase(Locale.US);
    }

    public static void validateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Hãy nhập tên bản ghi, ví dụ: message1, facebook2.");
        }
        String normalized = normalizeName(name);
        if (!VALID_NAME.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Tên chỉ nên dùng chữ không dấu, số và dấu gạch dưới. Ví dụ: message1.");
        }
    }

    public static String groupFromName(String name) {
        String normalized = normalizeName(name);
        String group = TRAILING_DIGITS.matcher(normalized).replaceFirst("");
        if (group.isEmpty()) return normalized;
        return group;
    }
}
