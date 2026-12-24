package com.astra.studio.online;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.astra.studio.ui.Lang;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.MutableComponent;

public final class NameFx {
   public static final int OFF = 0;
   public static final int RAINBOW = 1;
   public static final int FIRE = 2;
   public static final int ICE = 3;
   public static final int GLITTER = 4;
   public static final int OWN = 5;
   public static final int OWN_MOVING = 6;
   public static final int COUNT = 7;
   private static final Pattern WORD = Pattern.compile("[A-Za-z0-9_]{3,16}");

   private NameFx() {
   }

   public static int limit(int kind) {
      return kind > 0 && kind < 7 ? kind : 0;
   }

   public static String label(int kind) {
      return switch (kind) {
         case 1 -> Lang.t("Rainbow", "Regenbogen");
         case 2 -> Lang.t("Fire", "Feuer");
         case 3 -> Lang.t("Ice", "Eis");
         case 4 -> Lang.t("Glitter", "Glitzer");
         case 5 -> Lang.t("Own gradient", "Eigener Verlauf");
         case 6 -> Lang.t("Own gradient, moving", "Eigener Verlauf, bewegt");
         default -> Lang.t("Off", "Aus");
      };
   }

   public static boolean own(int kind) {
      return kind == 5 || kind == 6;
   }

   public static Component apply(Component shown, String account, int kind, float time, int a, int b) {
      if (limit(kind) == 0) {
         return shown;
      } else {
         StringBuilder text = new StringBuilder();
         List<Style> styles = new ArrayList<>();
         shown.getVisualOrderText().accept((ix, style, cp) -> {
            text.appendCodePoint(cp);

            while (styles.size() < text.length()) {
               styles.add(style);
            }

            return true;
         });
         int from = -1;
         int to = -1;
         Matcher m = WORD.matcher(text);

         while (m.find()) {
            boolean real = m.group().equals(account);
            if (real || m.start() == 0 || text.charAt(m.start() - 1) != '[') {
               from = m.start();
               to = m.end();
            }

            if (real) {
               break;
            }
         }

         if (from < 0) {
            return shown;
         } else {
            MutableComponent out = Component.empty();
            int i = 0;

            while (i < text.length()) {
               Style s = styles.get(i);
               int end = i + 1;
               if (i >= from && i < to) {
                  s = s.withColor(
                     own(kind)
                        ? gradient(kind == 6, i - from, to - from, time, a, b)
                        : color(kind, i - from, time, s.getColor() == null ? 16777215 : s.getColor().getValue())
                  );
               } else {
                  while (end < text.length() && end != from && styles.get(end).equals(s)) {
                     end++;
                  }
               }

               out.append(Component.literal(text.substring(i, end)).setStyle(s));
               i = end;
            }

            return out;
         }
      }
   }

   private static int gradient(boolean moving, int i, int n, float time, int a, int b) {
      if (!moving) {
         return mix(a & 16777215, b & 16777215, n < 2 ? 0.0 : i / (n - 1.0));
      } else {
         double wave = 0.5 - 0.5 * Math.cos(((double)i / Math.max(6, n) * 0.9 - time * 0.45) * Math.PI * 2.0);
         return mix(a & 16777215, b & 16777215, wave);
      }
   }

   private static int color(int kind, int i, float time, int own) {
      return switch (kind) {
         case 1 -> {
            float h = time * 0.3F - i * 0.065F;
            yield Color.HSBtoRGB(h - (float)Math.floor(h), 0.72F, 1.0F) & 16777215;
         }
         case 2 -> {
            double v = 0.5 + 0.3 * Math.sin(time * 6.5 - i * 1.1) + 0.2 * Math.sin(time * 11.3 + i * 2.3);
            yield v < 0.55 ? mix(14690316, 16747038, v / 0.55) : mix(16747038, 16772746, (v - 0.55) / 0.45);
         }
         case 3 -> {
            double p = time * 0.55 - i * 0.07;
            double f = p - Math.floor(p);
            double band = Math.exp(-Math.pow((f - 0.5) * 7.0, 2.0));
            yield mix(mix(5223167, 10478335, 0.5 + 0.5 * Math.sin(time * 1.4 + i * 0.8)), 16777215, band);
         }
         default -> {
            int base = own == 16777215 ? 16763210 : own;
            double p = time * 1.15 + (i * 7919 + 13) % 97 / 97.0;
            double f = p - Math.floor(p);
            int round = (int)Math.floor(p) * 31 + i * 17;
            boolean on = (round * 1103515245 + 12345 >>> 16 & 3) == 0;
            yield mix(base, 16777215, on ? Math.max(0.0, 1.0 - Math.abs(f - 0.3) * 4.0) : 0.0);
         }
      };
   }

   private static int mix(int a, int b, double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      int r = (int)Math.round((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * t);
      int g = (int)Math.round((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * t);
      int l = (int)Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
      return r << 16 | g << 8 | l;
   }
}
