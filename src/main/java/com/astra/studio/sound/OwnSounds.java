package com.astra.studio.sound;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletionException;
import java.util.stream.Stream;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import javax.sound.sampled.AudioFormat.Encoding;
import net.fabricmc.loader.api.FabricLoader;
import com.astra.studio.config.ModConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.client.sounds.JOrbisAudioStream;
import com.mojang.blaze3d.audio.SoundBuffer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class OwnSounds {
   private static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public static final float MAX_SECONDS = 8.0F;
   public static final float MAX_IMPORT_SECONDS = 120.0F;
   public static final String STYLE_PREFIX = "own_";
   public static final String PREVIEW = "_preview";
   private static volatile List<OwnSounds.Entry> cache;
   private static volatile OwnSounds.Pcm preview;
   private static volatile long previewStamp;

   public static Path dir() {
      return FabricLoader.getInstance().getConfigDir().resolve("astrax").resolve("sounds");
   }

   public static List<OwnSounds.Entry> list() {
      List<OwnSounds.Entry> c = cache;
      if (c != null) {
         return c;
      } else {
         List<OwnSounds.Entry> out = new ArrayList<>();
         Path dir = dir();
         if (Files.isDirectory(dir)) {
            try (Stream<Path> files = Files.list(dir)) {
               for (Path p : files.filter(f -> f.getFileName().toString().endsWith(".json")).toList()) {
                  try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
                     OwnSounds.Entry e = (OwnSounds.Entry)GSON.fromJson(r, OwnSounds.Entry.class);
                     if (e != null && e.id != null && validId(e.id) && Files.isRegularFile(dir.resolve(e.id + ".wav"))) {
                        if (e.name == null || e.name.isBlank()) {
                           e.name = e.id;
                        }

                        out.add(e);
                     }
                  } catch (Exception var12) {
                     LOGGER.warn("Eigener Sound {} nicht lesbar: {}", p.getFileName(), var12.toString());
                  }
               }
            } catch (IOException var14) {
               LOGGER.warn("Sound-Ordner nicht lesbar: {}", var14.toString());
            }
         }

         out.sort(Comparator.comparingLong(exx -> exx.created));
         cache = List.copyOf(out);
         return cache;
      }
   }

   public static OwnSounds.Entry get(String id) {
      for (OwnSounds.Entry e : list()) {
         if (e.id.equals(id)) {
            return e;
         }
      }

      return null;
   }

   private static boolean validId(String id) {
      return id.matches("[a-z0-9]{1,24}");
   }

   private static String newId() {
      int i = 0;

      String id;
      do {
         id = Long.toString(System.currentTimeMillis() + i++, 36);
      } while (Files.exists(dir().resolve(id + ".json")));

      return id;
   }

   public static String nextName(String base) {
      Set<String> used = new HashSet<>();

      for (OwnSounds.Entry e : list()) {
         used.add(e.name);
      }

      if (!used.contains(base)) {
         return base;
      } else {
         int i = 2;

         while (used.contains(base + " " + i)) {
            i++;
         }

         return base + " " + i;
      }
   }

   public static boolean isAudio(Path p) {
      String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
      return n.endsWith(".ogg")
         || n.endsWith(".wav")
         || n.endsWith(".aif")
         || n.endsWith(".aiff")
         || n.endsWith(".au")
         || n.endsWith(".mp3")
         || n.endsWith(".m4a")
         || n.endsWith(".flac")
         || n.endsWith(".opus");
   }

   public static OwnSounds.Pcm decode(Path file) throws IOException {
      String n = file.getFileName().toString().toLowerCase(Locale.ROOT);
      if (!n.endsWith(".mp3") && !n.endsWith(".m4a") && !n.endsWith(".flac") && !n.endsWith(".opus")) {
         if (Files.size(file) > 209715200L) {
            throw new IOException("zu gross");
         } else {
            byte[] head;
            try (InputStream in = Files.newInputStream(file)) {
               head = in.readNBytes(4);
            }

            boolean ogg = head.length == 4 && head[0] == 79 && head[1] == 103 && head[2] == 103 && head[3] == 83;
            return ogg ? decodeOgg(file) : decodeSampled(file);
         }
      } else {
         throw new OwnSounds.UnsupportedSound("format", n.endsWith(".mp3"));
      }
   }

   private static OwnSounds.Pcm decodeOgg(Path file) throws IOException {
      OwnSounds.Pcm var11;
      try (InputStream raw = new BufferedInputStream(Files.newInputStream(file))) {
         JOrbisAudioStream s = new JOrbisAudioStream(raw);

         try {
            AudioFormat f = s.getFormat();
            int ch = Math.max(1, f.getChannels());
            int rate = Math.round(f.getSampleRate());
            int max = Math.round(120.0F * rate);
            OwnSounds.ShortList out = new OwnSounds.ShortList(rate);
            float[] frame = new float[ch];
            int[] k = new int[]{0};
            boolean more = true;

            while (more && out.size < max) {
               more = s.readChunk(v -> {
                  frame[k[0]++] = v;
                  if (k[0] == ch) {
                     float sum = 0.0F;

                     for (float x : frame) {
                        sum += x;
                     }

                     out.add(toShort(sum / ch));
                     k[0] = 0;
                  }
               });
            }

            var11 = new OwnSounds.Pcm(out.toArray(max), rate);
         } catch (Throwable var14) {
            try {
               s.close();
            } catch (Throwable var13) {
               var14.addSuppressed(var13);
            }

            throw var14;
         }

         s.close();
      }

      return var11;
   }

   private static OwnSounds.Pcm decodeSampled(Path file) throws IOException {
      try {
         OwnSounds.Pcm var21;
         try (AudioInputStream src = AudioSystem.getAudioInputStream(file.toFile())) {
            AudioFormat f = src.getFormat();
            int ch = Math.max(1, f.getChannels());
            float rate = f.getSampleRate();
            AudioFormat target = new AudioFormat(Encoding.PCM_SIGNED, rate, 16, ch, 2 * ch, rate, false);

            try (AudioInputStream in = AudioSystem.getAudioInputStream(target, src)) {
               int r = Math.round(rate);
               int max = Math.round(120.0F * r);
               byte[] bytes = in.readNBytes(max * 2 * ch);
               int frames = bytes.length / (2 * ch);
               short[] out = new short[frames];
               ByteBuffer b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);

               for (int i = 0; i < frames; i++) {
                  int sum = 0;

                  for (int c = 0; c < ch; c++) {
                     sum += b.getShort((i * ch + c) * 2);
                  }

                  out[i] = (short)(sum / ch);
               }

               var21 = new OwnSounds.Pcm(out, r);
            }
         }

         return var21;
      } catch (IllegalArgumentException | UnsupportedAudioFileException var20) {
         throw new OwnSounds.UnsupportedSound("format", false);
      }
   }

   private static short toShort(float v) {
      return (short)Math.max(-32768, Math.min(32767, Math.round(v * 32767.0F)));
   }

   public static OwnSounds.Entry fresh(OwnSounds.Pcm src, String name) {
      OwnSounds.Entry e = new OwnSounds.Entry();
      e.name = name;
      float[] cut = autoTrim(src);
      e.start = cut[0];
      e.end = cut[1];
      e.fadeOut = e.end - e.start > 1.5F ? 0.15F : 0.0F;
      return e;
   }

   public static float[] autoTrim(OwnSounds.Pcm src) {
      short[] s = src.samples();
      int peak = 1;

      for (short v : s) {
         peak = Math.max(peak, Math.abs((int)v));
      }

      int threshold = Math.max(180, Math.round(peak * 0.04F));
      int a = 0;
      int b = s.length - 1;

      while (a < s.length && Math.abs(s[a]) < threshold) {
         a++;
      }

      while (b > a && Math.abs(s[b]) < threshold) {
         b--;
      }

      if (a >= s.length) {
         return new float[]{0.0F, Math.min(src.seconds(), 8.0F)};
      } else {
         float start = Math.max(0.0F, (float)a / src.rate() - 0.004F);
         float end = Math.min(src.seconds(), (float)b / src.rate() + 0.04F);
         end = Math.min(end, start + 8.0F);
         return new float[]{start, Math.max(start + 0.02F, end)};
      }
   }

   public static short[] bake(OwnSounds.Pcm src, OwnSounds.Entry e) {
      int rate = src.rate();
      short[] s = src.samples();
      int a = Math.max(0, Math.min(s.length, Math.round(e.start * rate)));
      int b = Math.max(a, Math.min(s.length, Math.round(Math.min(e.end, e.start + 8.0F) * rate)));
      int n = b - a;
      if (n <= 1) {
         return new short[0];
      } else {
         float pitch = Math.max(0.5F, Math.min(2.0F, e.pitch));
         int outN = Math.max(1, (int)(n / pitch));
         float[] out = new float[outN];

         for (int i = 0; i < outN; i++) {
            float pos = i * pitch;
            int p0 = Math.min(n - 1, (int)pos);
            int p1 = Math.min(n - 1, p0 + 1);
            float t = pos - p0;
            out[i] = (s[a + p0] * (1.0F - t) + s[a + p1] * t) / 32768.0F;
         }

         float scale = Math.max(0.0F, Math.min(2.0F, e.gain));
         if (e.normalize) {
            float peak = 1.0E-4F;

            for (float v : out) {
               peak = Math.max(peak, Math.abs(v));
            }

            scale *= Math.min(8.0F, 0.95F / peak);
         }

         int fin = Math.max(Math.round(0.003F * rate), Math.round(e.fadeIn / pitch * rate));
         int fout = Math.max(Math.round(0.003F * rate), Math.round(e.fadeOut / pitch * rate));
         short[] res = new short[outN];

         for (int i = 0; i < outN; i++) {
            float g = scale;
            if (i < fin) {
               g = scale * ((float)i / fin);
            }

            int fromEnd = outN - 1 - i;
            if (fromEnd < fout) {
               g *= (float)fromEnd / fout;
            }

            float v = out[i] * g;
            if (Math.abs(v) > 0.9F) {
               v = Math.signum(v) * (0.9F + 0.1F * (float)Math.tanh((Math.abs(v) - 0.9F) / 0.1F));
            }

            res[i] = toShort(v);
         }

         return res;
      }
   }

   public static synchronized OwnSounds.Entry save(OwnSounds.Entry e, OwnSounds.Pcm src) throws IOException {
      Files.createDirectories(dir());
      boolean isNew = e.id == null || e.id.isEmpty() || !validId(e.id);
      if (isNew) {
         e.id = newId();
         e.created = System.currentTimeMillis();
      }

      if (e.name == null || e.name.isBlank()) {
         e.name = nextName("Sound");
      }

      e.name = e.name.strip();
      if (e.name.length() > 32) {
         e.name = e.name.substring(0, 32);
      }

      Path srcFile = dir().resolve(e.id + ".src.wav");
      if (isNew || !Files.isRegularFile(srcFile)) {
         writeWav(srcFile, src.samples(), src.rate());
      }

      writeWav(dir().resolve(e.id + ".wav"), bake(src, e), src.rate());
      e.saved = System.currentTimeMillis();
      ModConfig.writeSafely(dir().resolve(e.id + ".json"), GSON.toJson(e));
      cache = null;
      SoundStyles.refresh();
      return e;
   }

   public static synchronized void delete(String id) {
      if (id != null && validId(id)) {
         for (String suffix : new String[]{".wav", ".src.wav", ".json"}) {
            try {
               Files.deleteIfExists(dir().resolve(id + suffix));
            } catch (IOException var6) {
               LOGGER.warn("Eigener Sound {} nicht geloescht: {}", id, var6.toString());
            }
         }

         cache = null;
         ModConfig cfg = ModConfig.get();
         cfg.soundStyles.values().removeIf(v -> v.equals("own_" + id));
         if (cfg.killSound.equals("own:" + id)) {
            cfg.killSound = "levelup";
         }

         cfg.save();
         SoundStyles.refresh();
      }
   }

   public static OwnSounds.Pcm source(OwnSounds.Entry e) throws IOException {
      Path f = dir().resolve(e.id + ".src.wav");
      if (!Files.isRegularFile(f)) {
         f = dir().resolve(e.id + ".wav");
      }

      return readWav(f);
   }

   private static void writeWav(Path file, short[] samples, int rate) throws IOException {
      ByteBuffer b = ByteBuffer.allocate(44 + samples.length * 2).order(ByteOrder.LITTLE_ENDIAN);
      b.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + samples.length * 2).put("WAVE".getBytes(StandardCharsets.US_ASCII));
      b.put("fmt ".getBytes(StandardCharsets.US_ASCII))
         .putInt(16)
         .putShort((short)1)
         .putShort((short)1)
         .putInt(rate)
         .putInt(rate * 2)
         .putShort((short)2)
         .putShort((short)16);
      b.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(samples.length * 2);

      for (short v : samples) {
         b.putShort(v);
      }

      Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
      Files.write(tmp, b.array());
      Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
   }

   private static OwnSounds.Pcm readWav(Path file) throws IOException {
      byte[] all = Files.readAllBytes(file);
      ByteBuffer b = ByteBuffer.wrap(all).order(ByteOrder.LITTLE_ENDIAN);
      if (all.length >= 44 && b.getInt(0) == 1179011410 && b.getShort(22) == 1 && b.getShort(34) == 16) {
         int rate = b.getInt(24);
         int pos = 12;

         while (pos + 8 <= all.length) {
            int id = b.getInt(pos);
            int len = b.getInt(pos + 4);
            if (id == 1635017060) {
               int n = Math.max(0, Math.min(len, all.length - pos - 8)) / 2;
               short[] s = new short[n];

               for (int i = 0; i < n; i++) {
                  s[i] = b.getShort(pos + 8 + i * 2);
               }

               return new OwnSounds.Pcm(s, rate);
            }

            pos += 8 + Math.max(0, len) + (len & 1);
         }

         throw new IOException("keine Tondaten");
      } else {
         return decode(file);
      }
   }

   public static Identifier bufferKey(Identifier path) {
      if (!path.getNamespace().equals("astrax")) {
         return null;
      } else {
         String p = path.getPath();
         if (!p.startsWith("sounds/s/")) {
            return null;
         } else {
            String[] parts = p.split("/", 5);
            if (parts.length >= 4 && parts[3].startsWith("own_")) {
               String id = parts[3].substring("own_".length());
               if (id.equals("_preview")) {
                  return Identifier.fromNamespaceAndPath("astrax", "own_sound/preview/" + previewStamp);
               } else {
                  OwnSounds.Entry e = get(id);
                  return e == null ? null : Identifier.fromNamespaceAndPath("astrax", "own_sound/" + id + "/" + e.saved);
               }
            } else {
               return null;
            }
         }
      }
   }

   public static SoundBuffer buffer(Identifier key) {
      String[] parts = key.getPath().split("/");

      try {
         OwnSounds.Pcm pcm = parts[1].equals("preview") ? preview : readWav(dir().resolve(parts[1] + ".wav"));
         if (pcm == null) {
            throw new IOException("keine Vorschau");
         } else {
            ByteBuffer data = ByteBuffer.allocateDirect(pcm.samples().length * 2).order(ByteOrder.LITTLE_ENDIAN);

            for (short v : pcm.samples()) {
               data.putShort(v);
            }

            data.flip();
            return new SoundBuffer(data, new AudioFormat(pcm.rate(), 16, 1, true, false));
         }
      } catch (IOException var8) {
         throw new CompletionException(var8);
      }
   }

   public static void setPreview(short[] samples, int rate) {
      preview = new OwnSounds.Pcm(samples, rate);
      previewStamp++;
   }

   public static SoundCatalog.SoundStyle previewStyle() {
      return new SoundCatalog.SoundStyle(SoundCatalog.Category.OTHER, "own__preview", "Preview", new String[]{"preview"});
   }

   public static List<SoundCatalog.SoundStyle> styles(SoundCatalog.Category category) {
      if (category == SoundCatalog.Category.OTHER) {
         return List.of();
      } else {
         String[] files = SoundStyles.ownFiles(category);
         if (files.length == 0) {
            return List.of();
         } else {
            List<SoundCatalog.SoundStyle> out = new ArrayList<>();

            for (OwnSounds.Entry e : list()) {
               out.add(new SoundCatalog.SoundStyle(category, "own_" + e.id, "★ " + e.name, files));
            }

            return out;
         }
      }
   }

   public static SoundCatalog.SoundStyle playStyle(OwnSounds.Entry e) {
      return new SoundCatalog.SoundStyle(SoundCatalog.Category.OTHER, "own_" + e.id, e.name, new String[]{"play"});
   }

   public static boolean isOwn(SoundCatalog.SoundStyle s) {
      return s != null && s.id().startsWith("own_");
   }

   public static boolean usedIn(SoundCatalog.Category category, OwnSounds.Entry e) {
      return ("own_" + e.id).equals(ModConfig.get().soundStyles.get(category.id));
   }

   public static void use(SoundCatalog.Category category, OwnSounds.Entry e, boolean on) {
      ModConfig cfg = ModConfig.get();
      if (on) {
         cfg.soundStyles.put(category.id, "own_" + e.id);
      } else {
         cfg.soundStyles.remove(category.id);
      }

      cfg.save();
      SoundStyles.refresh();
   }

   private OwnSounds() {
   }

   public static final class Entry {
      public String id = "";
      public String name = "";
      public float start;
      public float end;
      public float gain = 1.0F;
      public float pitch = 1.0F;
      public float fadeIn;
      public float fadeOut;
      public boolean normalize = true;
      public long created;
      public long saved;

      public OwnSounds.Entry copy() {
         OwnSounds.Entry e = new OwnSounds.Entry();
         e.id = this.id;
         e.name = this.name;
         e.start = this.start;
         e.end = this.end;
         e.gain = this.gain;
         e.pitch = this.pitch;
         e.fadeIn = this.fadeIn;
         e.fadeOut = this.fadeOut;
         e.normalize = this.normalize;
         e.created = this.created;
         e.saved = this.saved;
         return e;
      }
   }

   public record Pcm(short[] samples, int rate) {
      public float seconds() {
         return (float)this.samples.length / this.rate;
      }
   }

   private static final class ShortList {
      short[] data;
      int size;

      ShortList(int capacity) {
         this.data = new short[Math.max(16, capacity)];
      }

      void add(short v) {
         if (this.size == this.data.length) {
            this.data = Arrays.copyOf(this.data, this.data.length * 2);
         }

         this.data[this.size++] = v;
      }

      short[] toArray(int max) {
         return Arrays.copyOf(this.data, Math.min(this.size, max));
      }
   }

   public static final class UnsupportedSound extends IOException {
      public final boolean mp3;

      UnsupportedSound(String msg, boolean mp3) {
         super(msg);
         this.mp3 = mp3;
      }
   }
}
