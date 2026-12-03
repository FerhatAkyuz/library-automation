package com.library.config;

import com.library.domain.exception.AppException;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Geliştirme sırasında "Veritabanına gerçekten bağlanabiliyor muyum?" sorusunu cevaplayan
 * küçük çalıştırılabilir araç. Uygulamanın parçası değildir; kurulum doğrulaması içindir.
 *
 * <p>Ayarları {@link AppProperties#load()} ile okur ({@code .env} dahil), havuzu kurar,
 * PostgreSQL sürümünü sorgular ve sonucu yazdırır. Şifre asla yazdırılmaz. Windows konsolunda
 * Türkçe karakterler bozulabildiği için çıktı ASCII karakterlerle yazılmıştır.</p>
 *
 * <p>Çalıştırma: {@code mvn compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java
 * "-Dexec.mainClass=com.library.config.ConnectionCheck"}</p>
 */
public final class ConnectionCheck {

    private ConnectionCheck() {
        // Yalnızca main metodu içerir.
    }

    /**
     * @param args kullanılmaz
     */
    public static void main(String[] args) {
        try {
            DatabaseConfig config = DatabaseConfig.from(AppProperties.load());
            System.out.println("Baglaniliyor: " + config.url() + " (kullanici: " + config.username() + ")");

            try (ConnectionPool pool = new ConnectionPool(config);
                 Connection connection = pool.getConnection();
                 Statement statement = connection.createStatement();
                 ResultSet rs = statement.executeQuery(
                         "SELECT version(), current_database(), current_user")) {
                rs.next();
                System.out.println("PostgreSQL : " + rs.getString(1));
                System.out.println("Veritabani : " + rs.getString(2));
                System.out.println("Kullanici  : " + rs.getString(3));
                System.out.println("Havuz saglikli mi: " + pool.isHealthy());
            }
            System.out.println("SONUC: BASARILI");
        } catch (IllegalStateException | AppException | SQLException e) {
            System.err.println("SONUC: BASARISIZ -> " + e.getMessage());
            if (e.getCause() != null) {
                System.err.println("Neden: " + e.getCause().getMessage());
            }
            System.exit(1);
        }
    }
}
