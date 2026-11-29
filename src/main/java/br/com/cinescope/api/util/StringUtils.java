package br.com.cinescope.api.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class StringUtils {

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    private StringUtils() {
    }

    public static String normalizeText(String text) {
        if (text == null) {
            return "";
        }
        String withoutAccents = COMBINING_MARKS.matcher(
                Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
        ).replaceAll("");

        return withoutAccents
                .toUpperCase(Locale.ROOT)
                .replaceAll("[\\s-]+", "_");
    }
}
