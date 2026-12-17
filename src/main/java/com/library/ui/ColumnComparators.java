package com.library.ui;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;

/**
 * Tablo sütunlarında metin olarak tutulan değerler için doğru sıralama: tarihler (gg.aa.yyyy)
 * takvim sırasına, para tutarları ("1.234,50 ₺") ve sayılar değerlerine göre sıralanır. Metin
 * sıralamasıyla "02.03.2026" gibi tarihlerin yanlış dizilmesi böylece önlenir. Saf mantıktır.
 */
final class ColumnComparators {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private ColumnComparators() {
    }

    /** @return Türkçe alfabeye göre metin karşılaştırıcısı */
    static Comparator<String> text() {
        return TurkishCollation.comparator();
    }

    /** @return gg.aa.yyyy metinlerini tarih olarak karşılaştırır; boş veya geçersiz değer en başa gelir */
    static Comparator<String> date() {
        return Comparator.comparing(ColumnComparators::parseDate);
    }

    /** @return "1.234,50 ₺" gibi tutarları sayı olarak karşılaştırır; boş değer 0 sayılır */
    static Comparator<String> money() {
        return Comparator.comparing(ColumnComparators::parseMoney);
    }

    /** @return tam sayı metinlerini sayı olarak karşılaştırır; boş veya geçersiz değer 0 sayılır */
    static Comparator<String> number() {
        return Comparator.comparingLong(ColumnComparators::parseNumber);
    }

    static LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return LocalDate.MIN;
        }
        try {
            return LocalDate.parse(value.strip(), DATE);
        } catch (DateTimeParseException invalid) {
            return LocalDate.MIN;
        }
    }

    static BigDecimal parseMoney(String value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        String cleaned = value.replaceAll("[^0-9,]", "").replace(',', '.');
        if (cleaned.isEmpty() || cleaned.equals(".")) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException invalid) {
            return BigDecimal.ZERO;
        }
    }

    static long parseNumber(String value) {
        if (value == null) {
            return 0;
        }
        try {
            return Long.parseLong(value.strip());
        } catch (NumberFormatException invalid) {
            return 0;
        }
    }
}
