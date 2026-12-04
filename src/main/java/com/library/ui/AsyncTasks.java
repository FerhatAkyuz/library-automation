package com.library.ui;

import javafx.concurrent.Task;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Yavaş işleri (veritabanı, BCrypt) arayüz thread'i dışında çalıştırır.
 *
 * <p>{@code onSuccess} ve {@code onFailure} geri çağrıları JavaFX arayüz thread'inde çalışır; bu
 * yüzden içlerinde doğrudan kontrollere dokunulabilir.</p>
 */
public final class AsyncTasks {

    private AsyncTasks() {
    }

    /**
     * @param work      arka planda çalışacak iş
     * @param onSuccess iş başarılı bitince (arayüz thread'inde) çağrılır
     * @param onFailure iş hata verince (arayüz thread'inde) çağrılır
     * @param <T>       işin sonuç türü
     */
    public static <T> void run(Callable<T> work, Consumer<T> onSuccess, Consumer<Throwable> onFailure) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        task.setOnSucceeded(event -> onSuccess.accept(task.getValue()));
        task.setOnFailed(event -> onFailure.accept(task.getException()));
        Thread worker = new Thread(task, "ui-worker");
        worker.setDaemon(true);
        worker.start();
    }
}
