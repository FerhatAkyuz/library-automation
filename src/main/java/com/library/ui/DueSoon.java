package com.library.ui;

import com.library.domain.model.Loan;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Yakında teslim edilmesi gereken ödünçleri seçen saf yardımcı sınıf: henüz iade edilmemiş ve son
 * teslim tarihi bugünden itibaren belirli gün içinde olan kayıtlar. JavaFX'e bağlı değildir.
 */
final class DueSoon {

    private DueSoon() {
    }

    /**
     * @param loans  ödünç kayıtları
     * @param today  bugün
     * @param days   kaç gün ileriye bakılacağı (bugün dahil; negatifse boş döner)
     * @return son teslim tarihine göre sıralı (en yakın önce) yaklaşan ödünçler
     */
    static List<Loan> within(List<Loan> loans, LocalDate today, int days) {
        if (days < 0) {
            return List.of();
        }
        LocalDate limit = today.plusDays(days);
        return loans.stream()
                .filter(loan -> loan.getReturnDate() == null)
                .filter(loan -> loan.getDueDate() != null
                        && !loan.getDueDate().isBefore(today)
                        && !loan.getDueDate().isAfter(limit))
                .sorted(Comparator.comparing(Loan::getDueDate))
                .toList();
    }

    /**
     * @param dueDate son teslim tarihi
     * @param today   bugün
     * @return "Bugün", "Yarın" veya "N gün" biçiminde kalan süre metni
     */
    static String remainingText(LocalDate dueDate, LocalDate today) {
        long days = java.time.temporal.ChronoUnit.DAYS.between(today, dueDate);
        if (days <= 0) {
            return "Bugün";
        }
        return days == 1 ? "Yarın" : days + " gün";
    }
}
