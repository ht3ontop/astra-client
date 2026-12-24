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

      // One lock per file: two different files never wait for each other.
      synchronized (LOCKS.computeIfAbsent(target.toAbsolutePath().normalize(), k -> new Object())) {
         WRITES.incrementAndGet();
         WRITTEN.merge(String.valueOf(target.getFileName()), 1, Integer::sum);
         return writeNow(target, data);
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
      try {
         Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException e) {
         Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
      }
      return target;
   }
}
