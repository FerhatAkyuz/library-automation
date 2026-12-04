package com.library.service;

import com.library.dto.DashboardStats;

/**
 * Ana sayfadaki özet istatistikler. Yalnızca personele açıktır.
 */
public interface DashboardService {

    /**
     * @return güncel özet sayılar
     * @throws com.library.domain.exception.AuthorizationException kullanıcı personel değilse
     */
    DashboardStats getStats();
}
