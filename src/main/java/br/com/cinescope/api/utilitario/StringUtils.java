package br.com.cinescope.api.utilitario;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class StringUtils {

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    private StringUtils() {
    }

    public static String normalizarTexto(String texto) {
        if (texto == null) {
            return "";
        }
        String semAcentos = COMBINING_MARKS.matcher(
                Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
        ).replaceAll("");

        return semAcentos
                .toUpperCase(Locale.ROOT)
                .replaceAll("[\\s-]+", "_");
    }
}
