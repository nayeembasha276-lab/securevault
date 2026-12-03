package com.securevault.util;

public final class InputSanitizer {

    private InputSanitizer() {
    }

    public static String sanitize(String input) {

        if (input == null) {
            return null;
        }

        return input
                .replaceAll("[\\p{Cntrl}&&[^\r\n\t]]", "")
                .trim();
    }
}