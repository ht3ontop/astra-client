package com.astra;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

/**
 * Safe file writes: temp file + atomic move, so a crash never leaves a half-written file.
 * No fsync: on Windows it flushes the whole disk cache, and with a busy disk (a replay buffer, a download) that froze
 * the game for seconds - even a chat line waiting for the log file stalled behind it.
 */
public final class AtomicIo {
   private AtomicIo() {
   }

   public static Path writeString(Path target, CharSequence text) throws IOException {
      return writeString(target, text, StandardCharsets.UTF_8);
   }

   public static Path writeString(Path target, CharSequence text, Charset cs) throws IOException {
      return write(target, text.toString().getBytes(cs));
   }

   /** Game test: how many files were written, and which. */
   public static final java.util.concurrent.atomic.AtomicInteger WRITES = new java.util.concurrent.atomic.AtomicInteger();
   public static final java.util.Map<String, Integer> WRITTEN = new java.util.concurrent.ConcurrentHashMap<>();
   private static final java.util.Map<Path, Object> LOCKS = new java.util.concurrent.ConcurrentHashMap<>();

   /** Lag Spike Guard: writes waiting for the background thread (newest data per file wins). */
   private static final java.util.Map<Path, byte[]> PENDING = new java.util.concurrent.ConcurrentHashMap<>();
   private static final java.util.concurrent.ExecutorService WRITER = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "Astra file writer");
      t.setDaemon(true);
      return t;
   });

   private static boolean onGameThread() {
      try {
         net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
         return mc != null && mc.isSameThread();
      } catch (Throwable t) {
         return false;
      }
   }

   /** Writes everything still waiting (game closing). */
   public static void flush() {
      for (Path p : new java.util.ArrayList<>(PENDING.keySet())) {
         writePending(p);
      }
      // and wait for a write the background thread is doing right now
      for (Object lock : new java.util.ArrayList<>(LOCKS.values())) {
         synchronized (lock) {
         }
      }
   }

   /** Game test: files still waiting for the background writer. */
   public static int pendingForTest() {
      return PENDING.size();
   }

   private static void writePending(Path key) {
      synchronized (LOCKS.computeIfAbsent(key, k -> new Object())) {
         byte[] data = PENDING.remove(key);
         if (data == null) {
            return;
         }

         try {
            writeNow(key, data);
         } catch (IOException e) {
            AstraClient.LOGGER.warn("Couldn't save {}: {}", key.getFileName(), e.toString());
         }
      }
   }

   public static Path write(Path target, byte[] data) throws IOException {
      if (Effects.lagSpikeGuard && onGameThread()) {
         // On the game thread a slow disk would freeze the frame: the writer thread saves it instead.
         Path key = target.toAbsolutePath().normalize();
         WRITES.incrementAndGet();
         WRITTEN.merge(String.valueOf(target.getFileName()), 1, Integer::sum);
         if (PENDING.put(key, data) == null) {
            WRITER.execute(() -> writePending(key));
         }

         return target;
      }

      return writeSync(target, data);
   }

   /**
    * Writes right now, also on the game thread with Lag Spike Guard on: for files the game reads straight after (Astra's
    * resource pack). A deferred write there made Apply swap in the picture that was in the pack before (or vanilla),
    * and could even bring back a file deleted in the meantime.
    */
   public static Path writeSync(Path target, byte[] data) throws IOException {
      // One lock per file: two different files never wait for each other.
      Path key = target.toAbsolutePath().normalize();
      synchronized (LOCKS.computeIfAbsent(key, k -> new Object())) {
         WRITES.incrementAndGet();
         WRITTEN.merge(String.valueOf(target.getFileName()), 1, Integer::sum);
         // An older copy still waiting for the background writer must not land on top of this newer one.
         PENDING.remove(key);
         return writeNow(target, data);
      }
   }

   /**
    * A settings file that couldn't be read is kept as "name.broken" before the defaults are saved over it, so
    * one bad value (or a hand edit) never throws every setting away for good.
    */
   public static void keepBroken(Path file) {
      try {
         if (Files.isRegularFile(file)) {
            Path copy = file.resolveSibling(file.getFileName() + ".broken");
            Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING);
            AstraClient.LOGGER.warn("Kept the unreadable {} as {}", file.getFileName(), copy.getFileName());
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't keep a copy of {}: {}", file.getFileName(), e.toString());
      }
   }

   private static Path writeNow(Path target, byte[] data) throws IOException {
      Path dir = target.toAbsolutePath().getParent();
      if (dir != null) {
         Files.createDirectories(dir);
      }
      Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
      try (FileChannel ch = FileChannel.open(tmp, StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
         java.nio.ByteBuffer buf = java.nio.ByteBuffer.wrap(data);
         while (buf.hasRemaining()) {
            ch.write(buf);
         }

      }
      // Windows refuses to replace a file another program has open for a moment (a virus scanner, the search
      // indexer, the setup sync or a second game reading it): "AccessDeniedException ... .tmp -> ...". The save
      // used to be lost then; now it waits a moment and tries again.
      for (int attempt = 0; ; attempt++) {
         try {
            try {
               Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return target;
         } catch (java.nio.file.AccessDeniedException e) {
            if (attempt >= MOVE_RETRIES.length) {
               throw e;
            }
         } catch (java.nio.file.FileSystemException e) {
            // "being used by another process" is a plain FileSystemException
            if (attempt >= MOVE_RETRIES.length || e instanceof java.nio.file.NoSuchFileException) {
               throw e;
            }
         }

         try {
            Thread.sleep(MOVE_RETRIES[attempt]);
         } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new IOException("interrupted while saving " + target.getFileName(), ie);
         }
      }
   }

   /** Waits (ms) between tries when Windows has the file locked: about a third of a second in all. */
   private static final long[] MOVE_RETRIES = {15L, 40L, 90L, 180L};
}
