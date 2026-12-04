package com.library.ui;

import java.util.List;
import java.util.stream.Collectors;

/**
 * CSV metni üretir. Türkçe yerelli Excel'in doğrudan açabilmesi için ayırıcı noktalı virgüldür;
 * alanlar gerektiğinde tırnak içine alınır. Dosya yazımı {@link CsvExport} içindedir.
 *
 * <p>Güvenlik: Excel'de formül olarak çalışabilecek hücreler ({@code =}, {@code +}, {@code -},
 * {@code @} ile başlayanlar) başına kesme işareti eklenerek etkisiz hale getirilir (CSV enjeksiyonu).</p>
 */
final class CsvWriter {

    static final char SEPARATOR = ';';

    private CsvWriter() {
    }

    /**
     * @param headers sütun başlıkları
     * @param rows    satırlar (her satırın hücre sayısı başlık sayısıyla aynı olmalı)
     * @return satır sonları {@code \r\n} olan CSV metni
     */
    static String toCsv(List<String> headers, List<List<String>> rows) {
        StringBuilder out = new StringBuilder();
        out.append(line(headers)).append("\r\n");
        for (List<String> row : rows) {
            out.append(line(row)).append("\r\n");
        }
        return out.toString();
    }

    private static String line(List<String> cells) {
        return cells.stream().map(CsvWriter::cell).collect(Collectors.joining(String.valueOf(SEPARATOR)));
    }

    static String cell(String value) {
        String text = value == null ? "" : value;
        if (!text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        boolean needsQuotes = text.indexOf(SEPARATOR) >= 0 || text.indexOf('"') >= 0
                || text.indexOf('\n') >= 0 || text.indexOf('\r') >= 0;
        return needsQuotes ? "\"" + text.replace("\"", "\"\"") + "\"" : text;
    }
}
