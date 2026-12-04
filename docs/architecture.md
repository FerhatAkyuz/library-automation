# Mimari Genel Bakis (Faz 1)

1. Domain ve Exception katmani veritabani surucusunden bagimsizdir.
2. ConnectionPool (HikariCP) ve Flyway baglanti ve sema surumlemesini yonetir.
3. JdbcTransactionManager, ConnectionPool uzerinde thread basina aktif transaction baglantisi tutar; basarida commit, RuntimeException veya Error durumunda rollback yapar.
4. AbstractJdbcRepository.execute() aktif transaction varsa ayni baglantiyi kullanir; JdbcBookRepository coktan coga iliskileri (book_authors, book_categories) esitler ve toplu okuma sorgulari calistirir.
