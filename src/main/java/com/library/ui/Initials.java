package com.library.ui;

import java.util.Locale;

/** Ad soyaddan avatar için baş harfleri üretir. JavaFX'e bağlı değildir; birim testle sınanır. */
final class Initials {

    private static final Locale TR = Locale.forLanguageTag("tr");

    private Initials() {
    }

    /**
     * @param fullName ad soyad
     * @return ilk ve son sözcüğün baş harfleri (büyük, en çok iki harf); boşsa "?"
     */
    static String of(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "?";
        }
        String[] parts = fullName.strip().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase(TR);
    }
}
