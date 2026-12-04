package com.library.ui;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Gecikme cezasını hesaplar (günlük sabit tutar). Yalnızca ekranda bilgi olarak gösterilir; tahsilat
 * ve ceza kaydı ayrı bir özelliktir. Saf mantıktır (JavaFX'e bağlı değil).
 */
final class FineCalculator {

    /** Varsayılan günlük gecikme cezası (₺); {@code fine.daily-rate} ayarıyla aynıdır. */
    static final BigDecimal DAILY_RATE = new BigDecimal("2.00");

    private FineCalculator() {
    }

    /**
     * @param dueDate  son teslim tarihi
     * @param today    bugün
     * @param returned iade edilmişse {@code true} (iade edilmiş kayıtlar için ceza gösterilmez)
     * @param rate     günlük tutar
     * @return gecikme günü × günlük tutar; gecikme yoksa veya iade edilmişse sıfır
     */
    static BigDecimal fine(LocalDate dueDate, LocalDate today, boolean returned, BigDecimal rate) {
        if (returned || dueDate == null || !today.isAfter(dueDate)) {
            return BigDecimal.ZERO;
        }
        long days = ChronoUnit.DAYS.between(dueDate, today);
        return rate.multiply(BigDecimal.valueOf(days));
    }

    /**
     * @param amount tutar
     * @return "24,00 ₺" biçiminde metin; sıfır için boş metin
     */
    static String format(BigDecimal amount) {
        if (amount.signum() == 0) {
            return "";
        }
        NumberFormat format = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR"));
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return format.format(amount) + " ₺";
    }
}
