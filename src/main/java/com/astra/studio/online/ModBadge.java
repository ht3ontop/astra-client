package com.astra.studio.online;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.astra.studio.config.ModConfig;
import com.astra.studio.hit.HitColor;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.Theme;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.FontDescription.Resource;

public final class ModBadge {
   public static final int STYLES = 6;
   private static final int BOX = 4;
   private static final int NORMAL_SIZE = 1;
   private static final String[] FONTS = new String[]{"badge_small", "badge", "badge_big", "badge_huge"};
   private static final Style[][] STYLE = new Style[FONTS.length][6];
   private static final int AUTO = 16777214;
   private static final Pattern WORD;
   private static final HashMap<ModBadge.ColorKey, Integer> COLORS;

   private ModBadge() {
   }

   public static int sizes() {
      return FONTS.length;
   }

   public static String styleName(int i) {
      return switch (i) {
         case 1 -> Lang.t("Bold", "Fett");
         case 2 -> Lang.t("Underlined", "Unterstrichen");
         case 3 -> Lang.t("Italic", "Kursiv");
         case 4 -> Lang.t("Box", "Kasten");
         case 5 -> Lang.t("Outline", "Umriss");
         default -> "Minecraft";
      };
   }

   public static String sizeName(int i) {
      return switch (i) {
         case 0 -> Lang.t("Small", "Klein");
         default -> "Normal";
         case 2 -> Lang.t("Big", "Groß");
         case 3 -> Lang.t("Huge", "Riesig");
      };
   }

   public static ModBadge.Look own() {
      ModConfig c = ModConfig.get();
      return still().with(DiscordLink.has(32) ? c.nameFx : 0, c.nameFxColor1, c.nameFxColor2);
   }

   private static ModBadge.Look still() {
      ModConfig c = ModConfig.get();
      DiscordLink.Role r = DiscordLink.colorRole();
      if (r != null) {
         return new ModBadge.Look(false, r.color(), false, c.badgeSize, c.badgeStyle, r.color2());
      } else {
         return !DiscordLink.fixed() && !DiscordLink.pickedTaken() ? settings(c) : new ModBadge.Look(true, 16777215, false, c.badgeSize, c.badgeStyle, -1);
      }
   }

   private static ModBadge.Look settings(ModConfig c) {
      return new ModBadge.Look(c.badgeAuto, c.badgeColor, c.badgeRainbow, c.badgeSize, c.badgeStyle, -1);
   }

   public static Component prefix(Component shown, ModBadge.Look l, String account) {
      int color = l.auto() ? nameColor(shown, account) : (l.rainbow() ? HitColor.rainbow((float)Util.getMillis() / 1000.0F) & 16777215 : l.color());
      Style style = STYLE[l.size()][l.style()];
      MutableComponent out = Component.empty();
      if (l.style() >= 4) {
         float wave = 0.5F - 0.5F * (float)Math.cos((float)(Util.getMillis() % 4000L) / 4000.0F * 2.0F * Math.PI);
         if (l.color2() >= 0) {
            color = Theme.lerpColor(0xFF000000 | color, 0xFF000000 | l.color2(), wave) & 16777215;
         }

         out.append(Component.literal(String.valueOf((char)(57346 + l.style()))).setStyle(style.withColor(color)));
      } else if (l.color2() >= 0) {
         out.append(Component.literal("0").setStyle(style.withColor(color)))
            .append(Component.literal("2").setStyle(style.withColor(l.color2())));
      } else {
         out.append(Component.literal("A").setStyle(style.withColor(color)));
      }

      return out.append(Component.literal(" "))
         .append(l.fx() == 0 ? shown : NameFx.apply(shown, account, l.fx(), (float)(Util.getMillis() % 3600000L) / 1000.0F, l.fxA(), l.fxB()));
   }

   public static int nameColor(Component shown, String account) {
      ModBadge.ColorKey key = new ModBadge.ColorKey(shown, account);
      Integer known = COLORS.get(key);
      if (known != null) {
         return known;
      } else {
         int c = findNameColor(shown, account);
         if (COLORS.size() > 512) {
            COLORS.clear();
         }

         COLORS.put(key, c);
         return c;
      }
   }

   private static int findNameColor(Component shown, String account) {
      StringBuilder text = new StringBuilder();
      List<Integer> colors = new ArrayList<>();
      shown.getVisualOrderText().accept((i, style, cp) -> {
         text.appendCodePoint(cp);
         int c = style.getColor() == null ? 16777215 : style.getColor().getValue();

         while (colors.size() < text.length()) {
            colors.add(c);
         }

         return true;
      });
      int at = -1;
      Matcher m = WORD.matcher(text);

      while (m.find()) {
         if (m.group().equals(account)) {
            return colors.get(m.start());
         }

         if (m.start() == 0 || text.charAt(m.start() - 1) != '[') {
            at = m.start();
         }
      }

      int real = account != null && !account.isEmpty() ? text.indexOf(account) : -1;
      if (real >= 0) {
         at = real;
      }

      return at >= 0 ? colors.get(at) : (colors.isEmpty() ? 16777215 : colors.get(0));
   }

   static JsonObject write() {
      ModBadge.Look l = settings(ModConfig.get());
      JsonObject o = new JsonObject();
      o.addProperty("c", l.auto() ? 16777214 : l.color());
      o.addProperty("r", !l.auto() && l.rainbow() ? 1 : 0);
      o.addProperty("z", l.size());
      o.addProperty("f", l.style());
      return o;
   }

   static ModBadge.Look read(JsonObject p) {
      JsonObject e = p.has("e") && p.get("e").isJsonObject() ? p.getAsJsonObject("e") : new JsonObject();
      int fx = num(e, "f", 0);
      int a = num(e, "f1", 16777215);
      int b = num(e, "f2", 16777215);
      if (p.has("b") && p.get("b").isJsonObject()) {
         JsonObject o = p.getAsJsonObject("b");
         int c = num(o, "c", 16777214);
         boolean rainbow = num(o, "r", 0) == 1;
         return new ModBadge.Look(c == 16777214 && !rainbow, c, rainbow, num(o, "z", 1), num(o, "f", 0), num(o, "g", -1), fx, a, b);
      } else {
         return ModBadge.Look.DEFAULT.with(fx, a, b);
      }
   }

   private static int num(JsonObject o, String k, int other) {
      JsonElement e = o.get(k);
      return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber() ? e.getAsInt() : other;
   }

   static {
      for (int i = 0; i < FONTS.length; i++) {
         Style font = Style.EMPTY.withFont(new Resource(Identifier.fromNamespaceAndPath("astrax", FONTS[i])));

         for (int s = 0; s < 6; s++) {
            STYLE[i][s] = (i == 1 && s < 4 ? Style.EMPTY : font)
               .withBold(s == 1)
               .withUnderlined(s == 2)
               .withItalic(s == 3)
               .withStrikethrough(false)
               .withObfuscated(false);
         }
      }

      WORD = Pattern.compile("[A-Za-z0-9_]{3,16}");
      COLORS = new HashMap<>();
   }

   private record ColorKey(Component shown, String account) {
   }

   public record Look(boolean auto, int color, boolean rainbow, int size, int style, int color2, int fx, int fxA, int fxB) {
      public static final ModBadge.Look DEFAULT = new ModBadge.Look(true, 16777215, false, 1, 0, -1);

      public Look(boolean auto, int color, boolean rainbow, int size, int style, int color2) {
         this(auto, color, rainbow, size, style, color2, 0, 0, 0);
      }

      public Look(boolean auto, int color, boolean rainbow, int size, int style, int color2, int fx, int fxA, int fxB) {
         color &= 16777215;
         color2 = !auto && !rainbow && color2 >= 0 ? color2 & 16777215 : -1;
         size = Math.max(0, Math.min(ModBadge.FONTS.length - 1, size));
         style = Math.max(0, Math.min(5, style));
         fx = NameFx.limit(fx);
         fxA = NameFx.own(fx) ? fxA & 16777215 : 0;
         fxB = NameFx.own(fx) ? fxB & 16777215 : 0;
         this.auto = auto;
         this.color = color;
         this.rainbow = rainbow;
         this.size = size;
         this.style = style;
         this.color2 = color2;
         this.fx = fx;
         this.fxA = fxA;
         this.fxB = fxB;
      }

      ModBadge.Look with(int fx, int a, int b) {
         return new ModBadge.Look(this.auto, this.color, this.rainbow, this.size, this.style, this.color2, fx, a, b);
      }

      ModBadge.Look normal() {
         return new ModBadge.Look(this.auto, this.color, this.rainbow, 1, this.style, this.color2);
      }
   }
}
