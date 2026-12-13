package com.drmarut.feature.rulesearch.domain;

import java.text.Normalizer;
import java.util.Locale;

/** Single normalization used for both stored titles/aliases and incoming queries. */
public final class QueryNormalizer {

    private QueryNormalizer() {
    }

    public static String normalize(String value) {
        if (value == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
        return decomposed.replaceAll("[^a-z0-9]+", " ").trim().replaceAll("\\s+", " ");
    }
}
