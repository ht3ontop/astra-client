package com.astra.studio.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import com.astra.studio.config.ModConfig;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class HubCards {
   private static final Set<String> NEW = Set.of(
      "glowores", "totempop", "deco", "design", "pocketplayer", "badge", "tiktok", "discord", "rolesign", "emotes", "creators", "friends", "ownsun"
   );
   private static final Map<String, String[]> EXTRA = Map.ofEntries(
      Map.entry(
         "VIP & Premium",
         new String[]{
            "Extras for the VIP and Premium roles: ride pets, throne, own wings and more.",
            "Extras für die Rollen VIP und Premium: auf Tieren reiten, Thron, eigene Flügel und mehr."
         }
      ),
      Map.entry(
         "Friends & messages",
         new String[]{"Add friends with the mod and write them short messages. Key: J.", "Freunde mit der Mod hinzufügen und ihnen kurz schreiben. Taste: J."}
      ),
      Map.entry("Own sun & moon", new String[]{"Your own pictures as the sun and the moon.", "Deine eigenen Bilder als Sonne und Mond."}),
      Map.entry(
         "Category bar",
         new String[]{
            "Choose which categories show in the bar and in which order.", "Wähle, welche Kategorien in der Leiste stehen und in welcher Reihenfolge."
         }
      ),
      Map.entry(
         "Archive", new String[]{"Styles you put away. Bring them back whenever you want.", "Styles, die du weggelegt hast. Hol sie zurück, wann du willst."}
      ),
      Map.entry(
         "Open textures",
         new String[]{"Styles for ores, particles, arrows, water & lava and potions.", "Styles für Erze, Partikel, Pfeile, Wasser & Lava und Tränke."}
      ),
      Map.entry(
         "Texture packs",
         new String[]{"Import your own texture packs and use their parts as styles.", "Eigene Texturepacks importieren und ihre Teile als Styles nutzen."}
      ),
      Map.entry(
         "Auto-import packs",
         new String[]{"New texture packs in your folder become styles on their own.", "Neue Texturepacks in deinem Ordner werden von selbst zu Styles."}
      ),
      Map.entry(
         "Pixel editor",
         new String[]{
            "Paint your own totem, pearl, sword or block pixel by pixel.",
            "Mal dein eigenes Totem, deine Perle, dein Schwert oder einen Block Pixel für Pixel."
         }
      ),
      Map.entry(
         "Crystal builder", new String[]{"Build your own end crystal from colors and patterns.", "Bau dir deinen eigenen End-Crystal aus Farben und Mustern."}
      ),
      Map.entry("Skin → Totem", new String[]{"Turn your skin (or any skin) into a totem of undying.", "Mach aus deinem Skin (oder einem anderen) ein Totem."}),
      Map.entry(
         "Cosmetics & auras",
         new String[]{"Hats, glasses, wings, capes, companions and auras for you.", "Hüte, Brillen, Flügel, Capes, Begleiter und Auras für dich."}
      ),
      Map.entry("Capes (images)", new String[]{"Turn your own pictures into capes.", "Mach aus deinen eigenen Bildern Capes."}),
      Map.entry(
         "Sound maker (own sounds)",
         new String[]{
            "Make your own sounds from OGG or WAV files: cut, louder, higher - then use them.",
            "Mach eigene Sounds aus OGG- oder WAV-Dateien: schneiden, lauter, höher - dann benutzen."
         }
      ),
      Map.entry(
         "Own sky (your images)",
         new String[]{
            "Build a sky from up to 4 of your own pictures, for day, night and sunset.",
            "Bau einen Himmel aus bis zu 4 eigenen Bildern, für Tag, Nacht und Sonnenuntergang."
         }
      ),
      Map.entry(
         "Own cape & wings (VIP)",
         new String[]{"Paint your own cape and build your own wings (VIP).", "Mal dein eigenes Cape und bau dir eigene Flügel (VIP)."}
      ),
      Map.entry(
         "GUI maker",
         new String[]{
            "Design your own buttons: shape, colors, frame and shine for every Minecraft button.",
            "Gestalte eigene Knöpfe: Form, Farben, Rand und Glanz für jeden Minecraft-Knopf."
         }
      ),
      Map.entry("Nothing found", new String[]{"Try another word.", "Versuch ein anderes Wort."})
   );

   public static String describe(String id, String en, String de) {
      boolean german = Lang.german();
      if (id != null && id.startsWith("sound_")) {
         return german
            ? "Wähle, wie " + de + " klingt: eigener Sound-Style, Lautstärke und Vorschau."
            : "Pick how " + en + " sounds: own sound style, volume and preview.";
      } else {
         String[] extra = EXTRA.get(en);
         if (extra != null) {
            return german ? extra[1] : extra[0];
         } else if (id != null && Help.has(id)) {
            String[] text = Help.text(id, german);
            return text.length == 0 ? "" : text[0];
         } else {
            return "";
         }
      }
   }

   public static boolean isNew(String id) {
      return id != null && NEW.contains(id) && ModConfig.get().cardNewBadge;
   }

   public static int cardHeight() {
      ModConfig c = ModConfig.get();
      return !c.cardDescriptions ? new int[]{24, 30, 38}[c.cardSize] : new int[]{34, 46, 58}[c.cardSize];
   }

   public static int columns() {
      return Math.max(1, Math.min(3, ModConfig.get().cardColumns));
   }

   public static int background(boolean on, boolean hover) {
      ModConfig c = ModConfig.get();
      int col = c.cardColor | 0xFF000000;
      int base = on ? Theme.lerpColor(-15724268, col, hover ? 0.32F : 0.24F) : Theme.lerpColor(hover ? -14803165 : -15461096, col, 0.05F);
      float alpha = (on ? (hover ? 0.82F : 0.75F) : (hover ? 0.78F : 0.72F)) * c.cardOpacity * (1.0F - 0.25F * Theme.GLASS);
      return Theme.withAlpha(base, alpha);
   }

   public static int border(boolean on, boolean hover) {
      int color = ModConfig.get().cardColor | 0xFF000000;
      if (on) {
         return hover ? Theme.lerpColor(color, -1, 0.35F) : color;
      } else {
         int off = Theme.lerpColor(hover ? -9539466 : -12960960, color, 0.12F);
         return Theme.GLASS > 0.0F ? Theme.lerpColor(off, -1, 0.12F * Theme.GLASS) : off;
      }
   }

   public static int descColor(boolean on) {
      return on ? Theme.lerpColor(-3618097, ModConfig.get().cardColor | 0xFF000000, 0.25F) : -8026227;
   }

   public static String title(String name) {
      return ModConfig.get().cardUppercase ? name.toUpperCase(Locale.ROOT) : name;
   }

   public static boolean drawCard(
      GuiGraphics ctx,
      Font font,
      int x,
      int y,
      int w,
      int h,
      boolean toggle,
      boolean on,
      boolean hover,
      boolean isNew,
      String name,
      String desc,
      HubCards.IconPainter icon
   ) {
      ModConfig c = ModConfig.get();
      Theme.round(ctx, x, y, x + w, y + h, background(on, hover));
      Theme.outline(ctx, x, y, x + w, y + h, border(on, hover));
      Theme.shine(ctx, x, y, x + w, y + h, hover);
      int size = c.cardSize;
      float iconSize = new float[]{14.0F, 18.0F, 22.0F}[size];
      float iconCx = x + 6 + iconSize / 2.0F + 2.0F;
      icon.paint(iconCx, y + h / 2.0F + (c.cardDescriptions ? 2 : 0), iconSize);
      if (isNew) {
         Theme.smallText(ctx, font, "NEW", x + 4, y + 3, -10163, 0.7F, true);
      }

      int tx = Math.round(iconCx + iconSize / 2.0F + 7.0F);
      int tw = x + w - 8 - tx;
      String title = title(name);
      float scale = size == 2 ? 1.15F : 1.0F;
      String shownTitle = Theme.ellipsize(font, title, Math.round(tw / scale));
      int titleColor = on ? -1 : (toggle ? -7432799 : (hover ? -1 : -2828065));
      if (!c.cardDescriptions) {
         Theme.smallText(ctx, font, shownTitle, tx, y + (h - 8.0F * scale) / 2.0F + 0.5F, titleColor, scale, false);
         return !shownTitle.equals(title);
      } else {
         int titleY = size == 0 ? y + 6 : y + 8;
         Theme.smallText(ctx, font, shownTitle, tx, titleY, titleColor, scale, false);
         int lines = new int[]{1, 2, 3}[size];
         List<String> rows = wrap(font, desc, Math.round(tw / 0.75F), lines);
         int dy = titleY + Math.round(9.0F * scale) + (size == 0 ? 2 : 4);

         for (int l = 0; l < rows.size(); l++) {
            Theme.smallText(ctx, font, rows.get(l), tx, dy + l * 9, descColor(on), 0.75F, false);
         }

         return !shownTitle.equals(title);
      }
   }

   public static List<String> wrap(Font font, String text, int maxW, int maxLines) {
      List<String> out = new ArrayList<>();
      if (text != null && !text.isBlank() && maxLines > 0) {
         String[] words = text.split(" ");
         StringBuilder line = new StringBuilder();

         for (int i = 0; i < words.length; i++) {
            String test = line.isEmpty() ? words[i] : line + " " + words[i];
            if (font.width(test) > maxW && !line.isEmpty()) {
               out.add(line.toString());
               if (out.size() == maxLines - 1) {
                  StringBuilder rest = new StringBuilder(words[i]);

                  for (int k = i + 1; k < words.length; k++) {
                     rest.append(' ').append(words[k]);
                  }

                  out.add(dots(font, rest.toString(), maxW));
                  return out;
               }

               line = new StringBuilder(words[i]);
            } else {
               line = new StringBuilder(test);
            }
         }

         if (!line.isEmpty()) {
            if (out.size() >= maxLines) {
               return out;
            }

            out.add(dots(font, line.toString(), maxW));
         }

         return out;
      } else {
         return out;
      }
   }

   public static String dots(Font font, String text, int maxW) {
      if (font.width(text) <= maxW) {
         return text;
      } else {
         String d = "...";
         int end = text.length();

         while (end > 0 && font.width(text.substring(0, end).stripTrailing() + d) > maxW) {
            end--;
         }

         return text.substring(0, end).stripTrailing() + d;
      }
   }

   private HubCards() {
   }

   @FunctionalInterface
   public interface IconPainter {
      void paint(float var1, float var2, float var3);
   }
}
