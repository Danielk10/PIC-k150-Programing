package com.diamon.pic;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;

/** Reserva un perfil por proceso sin modificar los archivos internos de Chromium. */
final class WebViewProfile implements Closeable {
    private static final int MAX_PROFILES = 3;

    final String suffix;
    private final FileLock lock;

    private WebViewProfile(String suffix, FileLock lock) {
        this.suffix = suffix;
        this.lock = lock;
    }

    static WebViewProfile reserve(File directory, String name) throws IOException {
        // Android puede arrancar una segunda instancia del mismo proceso mientras
        // la primera aún conserva sus descriptores. Reutilizar el perfil habitual
        // al liberarse evita acumular una caché por PID.
        for (int slot = 0; slot < MAX_PROFILES; slot++) {
            String suffix = slot == 0 ? name : name + "_" + slot;
            File marker = new File(directory, "webview-profile-" + suffix + ".lock");
            RandomAccessFile file = new RandomAccessFile(marker, "rw");
            FileLock lock = null;
            try {
                lock = file.getChannel().tryLock();
                if (lock != null) return new WebViewProfile(suffix, lock);
            } catch (OverlappingFileLockException busy) {
                // Otro usuario del mismo proceso ya lo reservó.
            } finally {
                if (lock == null) file.close();
            }
        }
        throw new IOException("No hay un perfil WebView libre");
    }

    @Override
    public void close() throws IOException {
        lock.channel().close();
    }
}
