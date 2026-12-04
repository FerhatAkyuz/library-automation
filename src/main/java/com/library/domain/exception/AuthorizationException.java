package com.library.domain.exception;

/**
 * Yetki hatası: oturum açmış kullanıcının rolü, istenen işlem için yeterli değil.
 *
 * <p>{@link AuthenticationException} "sen kimsin?" sorusunun, bu sınıf "bunu yapmaya iznin var mı?"
 * sorusunun hatasıdır.</p>
 */
public class AuthorizationException extends AppException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message kullanıcıya gösterilebilir açıklama
     */
    public AuthorizationException(String message) {
        super(message);
    }
}
