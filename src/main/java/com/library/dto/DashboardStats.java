package com.library.dto;

/**
 * Kontrol paneli (ana sayfa) özet sayıları.
 *
 * @param books           kayıtlı kitap (başlık) sayısı
 * @param copies          toplam nüsha sayısı
 * @param availableCopies rafta olan (ödünç verilebilir) nüsha sayısı
 * @param members         kayıtlı üye sayısı
 * @param activeLoans     iade edilmemiş ödünç sayısı (gecikenler dahil)
 * @param overdueLoans    son teslim tarihi geçmiş ve iade edilmemiş ödünç sayısı
 */
public record DashboardStats(long books, long copies, long availableCopies, long members,
                             long activeLoans, long overdueLoans) {
}
