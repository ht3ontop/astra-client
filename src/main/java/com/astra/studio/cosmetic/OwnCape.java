package com.astra.studio.cosmetic;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.astra.studio.config.ModConfig;
import com.astra.studio.online.OwnCapes;

public final class OwnCape {
   public static final String ID = "vip_cape_own";
   private static final String REMOTE = "own_c_";
   public static final int W = 20;
   public static final int H = 32;
   public static final int COLORS = 64;
   private static final String DIGITS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";
   private static final int CLOTH = -15066590;
   private static final Map<String, Cosmetics.Def> OTHERS = new HashMap<>();

   private OwnCape() {
   }

   public static boolean valid(String design) {
      if (design != null && design.matches("([0-9a-f]{6}){1,64}\\.[A-Za-z0-9_-]{640}")) {
         int dot = design.indexOf(46);
         int n = dot / 6;

         for (int i = dot + 1; i < design.length(); i++) {
            if ("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_".indexOf(design.charAt(i)) >= n) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public static boolean painted() {
      return valid(ModConfig.get().ownCape);
   }

   public static String hash() {
      return painted() ? hash(ModConfig.get().ownCape) : "";
   }

   public static String hash(String design) {
      try {
         byte[] d = MessageDigest.getInstance("SHA-256").digest(design.getBytes(StandardCharsets.UTF_8));
         StringBuilder s = new StringBuilder();

         for (int i = 0; i < 8; i++) {
            s.append(String.format("%02x", d[i]));
         }

         return s.toString();
      } catch (NoSuchAlgorithmException var4) {
         throw new IllegalStateException(var4);
      }
   }

   public static int[] read(String design) {
      int dot = design.indexOf(46);
      int[] out = new int[640];

      for (int i = 0; i < out.length; i++) {
         int k = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_".indexOf(design.charAt(dot + 1 + i));
         out[i] = 0xFF000000 | Integer.parseInt(design.substring(k * 6, k * 6 + 6), 16);
      }

      return out;
   }

   public static int[] mine() {
      if (painted()) {
         return read(ModConfig.get().ownCape);
      } else {
         int[] out = new int[640];

         for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 20; x++) {
               int c = ArtCapes.mix(-10865208, -14996882, Math.round(y / 3.0F) * 3 / 32.0);
               if (x == 0 || x == 19 || y == 0 || y == 31) {
                  c = -1522598;
               }

               int dx = Math.abs(2 * x - 19);
               int dy = Math.abs(2 * y - 26);
               if (dx + dy <= 9) {
                  c = dx + dy <= 4 ? -1 : -1522598;
               }

               out[y * 20 + x] = c;
            }
         }

         return out;
      }
   }

   public static String write(int[] px) {
      int[] c = new int[640];

      for (int i = 0; i < c.length; i++) {
         c[i] = ArtCapes.mix(-15066590, px[i] | 0xFF000000, (px[i] >>> 24) / 255.0) & 16777215;
      }

      int[] pal = palette(c);
      StringBuilder s = new StringBuilder();

      for (int p : pal) {
         s.append(String.format("%06x", p));
      }

      s.append('.');

      for (int p : c) {
         int best = 0;
         int dist = Integer.MAX_VALUE;

         for (int k = 0; k < pal.length && dist > 0; k++) {
            int d = dist(p, pal[k]);
            if (d < dist) {
               dist = d;
               best = k;
            }
         }

         s.append("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_".charAt(best));
      }

      return s.toString();
   }

   private static int dist(int a, int b) {
      int r = (a >> 16 & 0xFF) - (b >> 16 & 0xFF);
      int g = (a >> 8 & 0xFF) - (b >> 8 & 0xFF);
      int l = (a & 0xFF) - (b & 0xFF);
      return 3 * r * r + 4 * g * g + 2 * l * l;
   }

   private static int[] palette(int[] px) {
      Map<Integer, Integer> count = new LinkedHashMap<>();

      for (int p : px) {
         count.merge(p, 1, Integer::sum);
      }

      if (count.size() <= 64) {
         return count.keySet().stream().mapToInt(i -> i).toArray();
      } else {
         List<List<Integer>> boxes = new ArrayList<>();
         boxes.add(new ArrayList<>(count.keySet()));

         while (boxes.size() < 64) {
            int at = -1;
            int shift = 0;
            int span = 0;

            for (int i = 0; i < boxes.size(); i++) {
               for (int s = 0; s <= 16; s += 8) {
                  int lo = 255;
                  int hi = 0;

                  for (int p : boxes.get(i)) {
                     lo = Math.min(lo, p >> s & 0xFF);
                     hi = Math.max(hi, p >> s & 0xFF);
                  }

                  if (hi - lo > span) {
                     span = hi - lo;
                     at = i;
                     shift = s;
                  }
               }
            }

            if (at < 0) {
               break;
            }

            int by = shift;
            List<Integer> b = boxes.remove(at);
            b.sort(Comparator.comparingInt(pxx -> pxx >> by & 0xFF));
            boxes.add(new ArrayList<>(b.subList(0, b.size() / 2)));
            boxes.add(new ArrayList<>(b.subList(b.size() / 2, b.size())));
         }

         int[] out = new int[boxes.size()];

         for (int i = 0; i < out.length; i++) {
            long r = 0L;
            long g = 0L;
            long l = 0L;
            long n = 0L;

            for (int p : boxes.get(i)) {
               int k = count.get(p);
               r += (long)(p >> 16 & 0xFF) * k;
               g += (long)(p >> 8 & 0xFF) * k;
               l += (long)(p & 0xFF) * k;
               n += k;
            }

            out[i] = (int)(r / n) << 16 | (int)(g / n) << 8 | (int)(l / n);
         }

         return out;
      }
   }

   static void register() {
      build("vip_cape_own", mine()).done();
      fx("vip_cape_own", mine(), ModConfig.get().ownCapeFx);
   }

   public static void refresh() {
      int[] px = mine();
      Cosmetics.replace(build("vip_cape_own", px).build());
      fx("vip_cape_own", px, ModConfig.get().ownCapeFx);
   }

   private static Cosmetics.Builder build(String id, int[] px) {
      return Cosmetics.ownCape(id, "Own Cape", "Eigenes Cape", ArtCapes.mix(average(px), -16777216, 0.45), art(px));
   }

   private static void fx(String id, int[] px, int fx) {
      OwnFx.set(id, fx, art(px), ArtCapes.mix(average(px), -1, 0.55));
   }

   private static int average(int[] px) {
      long r = 0L;
      long g = 0L;
      long b = 0L;

      for (int p : px) {
         r += p >> 16 & 0xFF;
         g += p >> 8 & 0xFF;
         b += p & 0xFF;
      }

      return 0xFF000000 | (int)(r / px.length) << 16 | (int)(g / px.length) << 8 | (int)(b / px.length);
   }

   private static ArtCapes.Art art(int[] px) {
      return c -> {
         for (int y = 0; y < c.h; y++) {
            for (int x = 0; x < c.w; x++) {
               c.px[y * c.w + x] = px[y * 32 / c.h * 20 + x * 20 / c.w];
            }
         }
      };
   }

   static Cosmetics.Def remote(String hash, int fx) {
      if (hash.isEmpty()) {
         return null;
      } else {
         String id = "own_c_" + hash + "_" + Math.min(fx, 6);
         Cosmetics.Def d = OTHERS.get(id);
         if (d != null) {
            return d;
         } else {
            String design = OwnCapes.design(hash);
            if (design == null) {
               return null;
            } else {
               int[] px = read(design);
               d = build(id, px).build();
               Cosmetics.hiddenDef(d);
               fx(id, px, fx);
               OTHERS.put(id, d);
               return d;
            }
         }
      }
   }

   static boolean isRemote(String id) {
      return id.startsWith("own_c_");
   }

   static void clearRemote() {
      for (Cosmetics.Def d : OTHERS.values()) {
         Cosmetics.forget(d.id());
      }

      OTHERS.clear();
   }
}
