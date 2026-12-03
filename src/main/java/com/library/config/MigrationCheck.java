package com.library.config;

import com.library.domain.exception.AppException;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Geliştirme sırasında migration'ları çalıştırıp sonucu gösteren küçük araç. Uygulamanın parçası
 * değildir. Birden çok kez çalıştırılabilir; ikinci çalıştırmada "0 yeni migration" görülmelidir.
 *
 * <p>Çalıştırma: {@code mvn compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java
 * "-Dexec.mainClass=com.library.config.MigrationCheck"}</p>
 *
 * <p>Windows konsolunda Türkçe karakterler bozulabildiği için çıktı ASCII yazılmıştır.</p>
 */
public final class MigrationCheck {

    private MigrationCheck() {
        // Yalnızca main metodu içerir.
    }

    /**
     * @param args kullanılmaz
     */
    public static void main(String[] args) {
        try {
            AppProperties properties = AppProperties.load();
            DatabaseConfig config = DatabaseConfig.from(properties);

            try (ConnectionPool pool = new ConnectionPool(config)) {
                int applied = new DatabaseMigrator(pool.getDataSource(), properties).migrate();
                System.out.println("Uygulanan yeni migration sayisi: " + applied);

                try (Connection connection = pool.getConnection();
                     Statement statement = connection.createStatement()) {
                    printHistory(statement);
                    printTables(statement);
                    printTriggerCount(statement);
                }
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

    private static void printHistory(Statement statement) throws SQLException {
        System.out.println("--- flyway_schema_history ---");
        try (ResultSet rs = statement.executeQuery(
                "SELECT installed_rank, version, description, success "
                        + "FROM flyway_schema_history ORDER BY installed_rank")) {
            while (rs.next()) {
                System.out.println("  #" + rs.getInt(1) + "  V" + rs.getString(2) + "  "
                        + rs.getString(3) + "  basarili=" + rs.getBoolean(4));
            }
        }
    }

    private static void printTables(Statement statement) throws SQLException {
        System.out.println("--- tablolar (public) ---");
        int count = 0;
        try (ResultSet rs = statement.executeQuery(
                "SELECT table_name FROM information_schema.tables "
                        + "WHERE table_schema = 'public' AND table_type = 'BASE TABLE' "
                        + "ORDER BY table_name")) {
            while (rs.next()) {
                System.out.println("  " + rs.getString(1));
                count++;
            }
        }
        System.out.println("  toplam: " + count + " (beklenen: 16 = 15 tablo + flyway_schema_history)");
    }

    private static void printTriggerCount(Statement statement) throws SQLException {
        try (ResultSet rs = statement.executeQuery(
                "SELECT count(*) FROM pg_trigger "
                        + "WHERE NOT tgisinternal AND tgname LIKE 'trg_%_updated_at'")) {
            rs.next();
            System.out.println("updated_at tetikleyici sayisi: " + rs.getInt(1) + " (beklenen: 10)");
        }
    }
}
