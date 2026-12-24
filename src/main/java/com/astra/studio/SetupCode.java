package com.astra.studio;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.astra.studio.glow.GlintColor;

public final class SetupCode {
   private static final String PREFIX = "MAX-";
   private static final String ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";
   private static final Pattern CODE = Pattern.compile("(?i)MAX-([0-9A-Z]+)");
   private static final int TOKEN_CHARS = 4;
   private static final int TOKEN_BITS = 20;
   private static final int CHECK_CHARS = 2;
   private static final int CHECK_BITS = 10;
   private static final int SALT = 7;
   private static Map<Integer, StyleCatalog.Style> table;
   private static Map<Integer, GlintColor.Old> oldGlints;
   private static Map<Integer, String> glintColors;

   public static SetupCode.Exported encode(List<String> packIds) {
      String prefix = "astrax:";
      Set<String> tokens = new LinkedHashSet<>();
      int skipped = 0;

      for (String id : packIds) {
         if (!GlintColor.isColorId(id)) {
            StyleCatalog.Style style = id.startsWith(prefix) ? table().get(hash(id.substring(prefix.length()))) : null;
            if (style != null && StyleSwitcher.packId(style).equals(id)) {
               tokens.add(chars(hash(style.packName()), 4));
            } else {
               skipped++;
            }
         }
      }

      int styles = tokens.size();
      String color = GlintColor.colorIn(packIds);
      if (color != null) {
         tokens.add(chars(colorToken(color), 4));
      }

      String body = String.join("", tokens);
      return new SetupCode.Exported("MAX-" + body + chars(check(body), 2), styles, skipped);
   }

   public static SetupCode.Imported decode(String text) {
      if (text == null) {
         return null;
      } else {
         Matcher m = CODE.matcher(text);
         if (!m.find()) {
            return null;
         } else {
            String all = m.group(1).toUpperCase(Locale.ROOT).replace('O', '0').replace('I', '1').replace('L', '1');
            int bodyLength = all.length() - 2;
            if (bodyLength >= 0 && bodyLength % 4 == 0) {
               String body = all.substring(0, bodyLength);
               int given = value(all.substring(bodyLength));
               if (given >= 0 && given == check(body)) {
                  Set<String> ids = new LinkedHashSet<>();
                  int unknown = 0;

                  for (int i = 0; i < bodyLength; i += 4) {
                     int token = value(body.substring(i, i + 4));
                     StyleCatalog.Style style = table().get(token);
                     if (style != null) {
                        ids.add(StyleSwitcher.packId(style));
                     } else if (oldGlints().containsKey(token)) {
                        ids.addAll(GlintColor.ids(oldGlints().get(token)));
                     } else if (glintColors().containsKey(token)) {
                        ids.add(GlintColor.colorId(glintColors().get(token)));
                     } else {
                        unknown++;
                     }
                  }

                  return new SetupCode.Imported(new ArrayList<>(ids), unknown);
               } else {
                  return null;
               }
            } else {
               return null;
            }
         }
      }
   }

   static int collisions() {
      return StyleCatalog.ALL.size() - table().size();
   }

   private static Map<Integer, StyleCatalog.Style> table() {
      if (table == null) {
         Map<Integer, StyleCatalog.Style> map = new HashMap<>();

         for (StyleCatalog.Style s : StyleCatalog.ALL) {
            map.putIfAbsent(hash(s.packName()), s);
         }

         table = map;
      }

      return table;
   }

   private static Map<Integer, GlintColor.Old> oldGlints() {
      if (oldGlints == null) {
         Map<Integer, GlintColor.Old> map = new HashMap<>();
         GlintColor.old().forEach((name, glint) -> map.putIfAbsent(hash(name), glint));
         oldGlints = map;
      }

      return oldGlints;
   }

   static List<String> oldForTest(List<String> names) {
      List<String> out = new ArrayList<>();

      for (String n : names) {
         String body = chars(hash(n), 4);
         out.add(n + " -> " + decode("MAX-" + body + chars(check(body), 2)).packIds());
      }

      return out;
   }

   private static Map<Integer, String> glintColors() {
      if (glintColors == null) {
         Map<Integer, String> map = new HashMap<>();
         putColor(map, "rainbow");

         for (int i = 0; i < 4096; i++) {
            putColor(map, GlintColor.hex((i >> 8) * 17 << 16 | (i >> 4 & 15) * 17 << 8 | (i & 15) * 17));
         }

         glintColors = map;
      }

      return glintColors;
   }

   private static void putColor(Map<Integer, String> map, String color) {
      int token = hash("glintcolor_" + color);
      if (!table().containsKey(token) && !oldGlints().containsKey(token)) {
         map.putIfAbsent(token, color);
      }
   }

   private static int colorToken(String color) {
      int best = 0;
      double least = Double.MAX_VALUE;

      for (Entry<Integer, String> e : glintColors().entrySet()) {
         boolean rainbow = "rainbow".equals(e.getValue());
         if (rainbow == "rainbow".equals(color)) {
            double d = rainbow ? 0.0 : GlintColor.distance(GlintColor.rgb(color), GlintColor.rgb(e.getValue()));
            if (d < least) {
               least = d;
               best = e.getKey();
            }
         }
      }

      return best;
   }

   private static int hash(String name) {
      int h = fnv(-2128831038, name);
      return (h ^ h >>> 20) & 1048575;
   }

   private static int check(String body) {
      int h = fnv(-2128831035, body);
      return (h ^ h >>> 10) & 1023;
   }

   private static int fnv(int start, String text) {
      int h = start;

      for (byte b : text.getBytes(StandardCharsets.UTF_8)) {
         h ^= b & 255;
         h *= 16777619;
      }

      return h;
   }

   private static String chars(int value, int count) {
      char[] out = new char[count];

      for (int i = count - 1; i >= 0; i--) {
         out[i] = "0123456789ABCDEFGHJKMNPQRSTVWXYZ".charAt(value & 31);
         value >>>= 5;
      }

      return new String(out);
   }

   private static int value(String text) {
      int v = 0;

      for (int i = 0; i < text.length(); i++) {
         int c = "0123456789ABCDEFGHJKMNPQRSTVWXYZ".indexOf(text.charAt(i));
         if (c < 0) {
            return -1;
         }

         v = v << 5 | c;
      }

      return v;
   }

   private SetupCode() {
   }

   public record Exported(String code, int styles, int skipped) {
   }

   public record Imported(List<String> packIds, int unknown) {
   }
}
