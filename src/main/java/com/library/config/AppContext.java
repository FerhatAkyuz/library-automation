package com.library.config;

import com.library.repository.jdbc.JdbcAuthorRepository;
import com.library.repository.jdbc.JdbcBookCopyRepository;
import com.library.repository.jdbc.JdbcBookRepository;
import com.library.repository.jdbc.JdbcCategoryRepository;
import com.library.repository.jdbc.JdbcLoanRepository;
import com.library.repository.jdbc.JdbcMemberRepository;
import com.library.repository.jdbc.JdbcPublisherRepository;
import com.library.repository.jdbc.JdbcTransactionManager;
import com.library.repository.jdbc.JdbcUserRepository;
import com.library.security.Authorizer;
import com.library.security.BCryptPasswordHasher;
import com.library.security.PasswordHasher;
import com.library.security.SessionContext;
import com.library.service.AuthService;
import com.library.service.AuthorService;
import com.library.service.BookCopyService;
import com.library.service.BookService;
import com.library.service.CategoryService;
import com.library.service.DashboardService;
import com.library.service.LoanService;
import com.library.service.MemberService;
import com.library.service.PublisherService;
import com.library.service.UserService;
import com.library.service.impl.AuthServiceImpl;
import com.library.service.impl.AuthorServiceImpl;
import com.library.service.impl.BookCopyServiceImpl;
import com.library.service.impl.BookServiceImpl;
import com.library.service.impl.CategoryServiceImpl;
import com.library.service.impl.DashboardServiceImpl;
import com.library.service.impl.InitialAdminInitializer;
import com.library.service.impl.LoanServiceImpl;
import com.library.service.impl.MemberServiceImpl;
import com.library.service.impl.PublisherServiceImpl;
import com.library.service.impl.UserServiceImpl;

import java.time.Clock;
import java.util.Objects;

/**
 * Uygulamanın <b>composition root</b>'u: tüm nesnelerin kurulduğu ve birbirine bağlandığı tek yer.
 *
 * <p>Başka hiçbir sınıf {@code new JdbcXxxRepository(...)} veya {@code new XxxServiceImpl(...)}
 * yazmaz; bağımlılıklar yalnızca burada, yapıcı enjeksiyonuyla verilir (DI konteyneri olmadan
 * Bağımlılığın Tersine Çevrilmesi). Arayüz katmanı yalnızca bu sınıfın verdiği servis
 * arayüzlerini bilir; JDBC, havuz ve repository'ler dışarı açılmaz.</p>
 *
 * <p>{@link #create(AppProperties)} sırasıyla: havuzu açar, Flyway migrasyonlarını uygular, nesneleri
 * kurar ve gerekirse ilk yöneticiyi oluşturur. Herhangi bir adım başarısız olursa havuz kapatılır ve
 * hata yükselir. Uygulama kapanırken {@link #close()} çağrılmalıdır.</p>
 */
public final class AppContext implements AutoCloseable {

    private static final int DEFAULT_BCRYPT_COST = BCryptPasswordHasher.DEFAULT_COST;

    private final ConnectionPool pool;
    private final SessionContext sessionContext = new SessionContext();

    private final AuthService authService;
    private final UserService userService;
    private final MemberService memberService;
    private final LoanService loanService;
    private final BookService bookService;
    private final BookCopyService bookCopyService;
    private final AuthorService authorService;
    private final CategoryService categoryService;
    private final PublisherService publisherService;
    private final DashboardService dashboardService;

    private AppContext(AppProperties properties, ConnectionPool pool) {
        this.pool = pool;

        PasswordHasher hasher = new BCryptPasswordHasher(
                properties.getInt("security.bcrypt-cost", DEFAULT_BCRYPT_COST));
        Authorizer authorizer = new Authorizer(sessionContext);
        JdbcTransactionManager tx = new JdbcTransactionManager(pool);

        JdbcUserRepository users = new JdbcUserRepository(pool);
        JdbcMemberRepository members = new JdbcMemberRepository(pool);
        JdbcLoanRepository loans = new JdbcLoanRepository(pool);
        JdbcBookRepository books = new JdbcBookRepository(pool, tx);
        JdbcBookCopyRepository copies = new JdbcBookCopyRepository(pool);
        JdbcAuthorRepository authors = new JdbcAuthorRepository(pool);
        JdbcCategoryRepository categories = new JdbcCategoryRepository(pool);
        JdbcPublisherRepository publishers = new JdbcPublisherRepository(pool);

        ensureInitialAdmin(properties, users, hasher);

        this.authService = new AuthServiceImpl(users, hasher, sessionContext);
        this.userService = new UserServiceImpl(users, hasher, authorizer, sessionContext, tx);
        this.memberService = new MemberServiceImpl(members, tx, authorizer);
        this.loanService = new LoanServiceImpl(loans, members, copies, tx, Clock.systemDefaultZone(), authorizer);
        this.bookService = new BookServiceImpl(books, publishers, authors, categories, copies, tx, authorizer);
        this.bookCopyService = new BookCopyServiceImpl(copies, books, loans, tx, authorizer);
        this.authorService = new AuthorServiceImpl(authors, books, tx, authorizer);
        this.categoryService = new CategoryServiceImpl(categories, books, tx, authorizer);
        this.publisherService = new PublisherServiceImpl(publishers, books, tx, authorizer);
        this.dashboardService = new DashboardServiceImpl(books, copies, members, loans, authorizer,
                Clock.systemDefaultZone());
    }

    /**
     * Uygulamayı ayağa kaldırır.
     *
     * @param properties yapılandırma
     * @return hazır bağlam
     * @throws IllegalStateException yapılandırma eksikse, veritabanına ulaşılamazsa veya ilk kurulumda
     *                               yönetici şifresi verilmemişse
     */
    public static AppContext create(AppProperties properties) {
        Objects.requireNonNull(properties, "properties");
        ConnectionPool pool = new ConnectionPool(DatabaseConfig.from(properties));
        try {
            new DatabaseMigrator(pool.getDataSource(), properties).migrate();
            AppContext context = new AppContext(properties, pool);
            DemoDataSeeder.seedIfEnabled(properties, pool.getDataSource());
            return context;
        } catch (RuntimeException | Error failure) {
            pool.close();
            throw failure;
        }
    }

    /**
     * İlk kurulumda (hiç kullanıcı yokken) yöneticiyi oluşturur. Şifre verilmemişse, sistem kimse
     * giriş yapamayan bir durumda açılmasın diye açıklayıcı bir hatayla durur.
     */
    private static void ensureInitialAdmin(AppProperties properties, JdbcUserRepository users, PasswordHasher hasher) {
        String adminPassword = properties.find("admin.password").orElse(null);
        if (users.count() == 0 && adminPassword == null) {
            throw new IllegalStateException(
                    "İlk kurulum: sistemde kullanıcı yok. LIBRARY_ADMIN_PASSWORD ortam değişkeni veya "
                            + ".env girdisiyle yönetici şifresi verilmelidir.");
        }
        new InitialAdminInitializer(users, hasher).ensureInitialAdmin(adminPassword);
    }

    public SessionContext sessionContext() {
        return sessionContext;
    }

    public AuthService authService() {
        return authService;
    }

    public UserService userService() {
        return userService;
    }

    public MemberService memberService() {
        return memberService;
    }

    public LoanService loanService() {
        return loanService;
    }

    public BookService bookService() {
        return bookService;
    }

    public BookCopyService bookCopyService() {
        return bookCopyService;
    }

    public AuthorService authorService() {
        return authorService;
    }

    public CategoryService categoryService() {
        return categoryService;
    }

    public PublisherService publisherService() {
        return publisherService;
    }

    public DashboardService dashboardService() {
        return dashboardService;
    }

    /** Bağlantı havuzunu kapatır. */
    @Override
    public void close() {
        pool.close();
    }
}
