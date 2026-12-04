package com.library.ui;

import com.library.domain.model.Loan;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Ödünç tablosunda bir satır: ödünç kaydının tabloda gösterilecek düz (metin) özeti.
 *
 * @param id           ödünç kimliği
 * @param member       üye (numara ve ad)
 * @param book         kitap başlığı
 * @param barcode      nüsha barkodu
 * @param loanDate     ödünç tarihi (gg.aa.yyyy)
 * @param dueDate      son teslim tarihi (gg.aa.yyyy)
 * @param returnDate   iade tarihi; iade edilmediyse boş metin
 * @param renewCount   yapılan uzatma sayısı
 * @param statusText   "Ödünçte", "Gecikmiş (N gün)" veya "İade edildi"
 * @param returned     iade edilmiş mi
 * @param dueDateValue son teslim tarihi (hesaplamalar için ham değer)
 */
public record LoanRow(Long id, String member, String book, String barcode, String loanDate,
                      String dueDate, String returnDate, int renewCount, String statusText,
                      boolean returned, LocalDate dueDateValue) {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    /**
     * @param loan    ödünç kaydı
     * @param member  üye metni (ör. "M-001 - Zeynep Kaya")
     * @param barcode nüsha barkodu
     * @param title   kitap başlığı
     * @param today   gecikme hesabında "bugün" (test edilebilirlik için dışarıdan verilir)
     * @return tablo satırı
     */
    public static LoanRow from(Loan loan, String member, String barcode, String title, LocalDate today) {
        boolean returned = loan.getReturnDate() != null;
        String status;
        if (returned) {
            status = "İade edildi";
        } else if (loan.getDueDate().isBefore(today)) {
            status = "Gecikmiş (" + ChronoUnit.DAYS.between(loan.getDueDate(), today) + " gün)";
        } else {
            status = "Ödünçte";
        }
        return new LoanRow(
                loan.getId(),
                member,
                title,
                barcode,
                loan.getLoanDate().format(DATE_FORMAT),
                loan.getDueDate().format(DATE_FORMAT),
                returned ? loan.getReturnDate().format(DATE_FORMAT) : "",
                loan.getRenewCount(),
                status,
                returned,
                loan.getDueDate());
    }
}
