package com.astra.studio.preview;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import com.astra.studio.StyleCatalog;
import com.astra.studio.StyleSwitcher;
import com.astra.studio.config.ModConfig;
import com.astra.studio.ground.ItemGlow;
import com.astra.studio.ui.ItemIcons;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.Theme;
import com.astra.studio.view.RealSky;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceKey;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.minecraft.core.component.DataComponents;
import org.joml.Matrix3x2fStack;

public final class SettingsPreviews {
   private static final String TEX = "assets/minecraft/textures/";
   private static final int LABEL = -788529153;
   private static final Map<StyleCatalog.Category, String> ACTIVE = new EnumMap<>(StyleCatalog.Category.class);
   private static long activeAt;
   private static ItemStack[] glintStacks;
   private static Object glintWorld;
   private static ItemStack[] enchantStacks;
   private static Object enchantWorld;
   private static ItemStack[] trimStacks;
   private static Object trimWorld;
   private static final String[][] GROUND = new String[][]{
      {"end_crystal", "minecraft:end_crystal"}, {"totem_of_undying", "minecraft:totem_of_undying"}, {"golden_apple", "minecraft:golden_apple"}
   };

   private static Font font() {
      return Minecraft.getInstance().font;
   }

   private static void title(GuiGraphics ctx, int x, int y) {
      Theme.smallText(ctx, font(), Lang.t("Preview", "Vorschau"), x + 4, y + 3, -788529153, 0.75F, true);
   }

   private static void caption(GuiGraphics ctx, String text, int x1, int x2, int bottom, int color) {
      float sc = 0.75F;
      Theme.smallText(ctx, font(), text, (x1 + x2) / 2.0F - font().width(text) * sc / 2.0F, bottom - 9, color, sc, true);
   }

   private static void scene(GuiGraphics ctx, int x1, int y1, int x2, int y2) {
      int horizon = y1 + (y2 - y1) * 3 / 5;
      ctx.fillGradient(x1, y1, x2, horizon, -12623985, -9333822);
      ctx.fillGradient(x1, horizon, x2, y2, -11831757, -13676769);
   }

   private static PreviewTextures.Lookup vanilla(String path) {
      return PreviewTextures.get(null, "assets/minecraft/textures/" + path);
   }

   private static boolean square(GuiGraphics ctx, PreviewTextures.Lookup l, float x, float y, float size, int color) {
      if (!l.ready()) {
         return false;
      } else {
         PreviewTextures.Tex t = l.tex();
         int s = t.width();
         Matrix3x2fStack m = ctx.pose();
         m.pushMatrix();
         m.translate(x, y);
         m.scale(size / s, size / s);
         ctx.blit(RenderPipelines.GUI_TEXTURED, t.id(), 0, 0, 0.0F, 0.0F, s, s, s, s, t.width(), t.height(), color);
         m.popMatrix();
         return true;
      }
   }

   private static void region(GuiGraphics ctx, Identifier id, int texW, int texH, float x, float y, float w, float h, int u, int v, int rw, int rh, int color) {
      Matrix3x2fStack m = ctx.pose();
      m.pushMatrix();
      m.translate(x, y);
      m.scale(w / rw, h / rh);
      ctx.blit(RenderPipelines.GUI_TEXTURED, id, 0, 0, u, v, rw, rh, rw, rh, texW, texH, color);
      m.popMatrix();
   }

   private static void tiles(GuiGraphics ctx, PreviewTextures.Lookup l, int x1, int y1, int x2, int y2, int tile, int color, int fallback) {
      if (!l.ready()) {
         ctx.fill(x1, y1, x2, y2, fallback);
      } else {
         ctx.enableScissor(x1, y1, x2, y2);
         int ty = y1;

         while (ty < y2) {
            for (int tx = x1; tx < x2; tx += tile) {
               square(ctx, l, tx, ty, tile, color);
            }

            ty += tile;
         }

         ctx.disableScissor();
      }
   }

   private static int mix(int a, int b, float t) {
      return Theme.lerpColor(a, b, Math.max(0.0F, Math.min(1.0F, t)));
   }

   public static String activePack(StyleCatalog.Category category) {
      long now = Util.getMillis();
      if (now - activeAt > 1000L) {
         ACTIVE.clear();
         activeAt = now;
      }

      String pack = ACTIVE.computeIfAbsent(category, cat -> {
         Minecraft mc = Minecraft.getInstance();

         for (StyleCatalog.Style s : StyleCatalog.of(cat)) {
            if (StyleSwitcher.isActive(mc, s)) {
               return s.packName();
            }
         }

         return "";
      });
      return pack.isEmpty() ? null : pack;
   }

   public static int glint(GuiGraphics ctx, int x1, int y, int x2) {
      int h = 52;
      ctx.fillGradient(x1, y, x2, y + h, -13946558, -15197146);
      Item[] items = new Item[]{
         Items.NETHERITE_SWORD, Items.DIAMOND_CHESTPLATE, Items.NETHERITE_PICKAXE, Items.ENCHANTED_BOOK, Items.BOW
      };
      int size = 32;
      int gap = Math.max(4, Math.min(18, (x2 - x1 - items.length * size) / (items.length + 1)));
      int total = items.length * size + (items.length - 1) * gap;
      int sx = (x1 + x2 - total) / 2;
      int sy = y + 12;
      ItemStack[] stacks = glintStacks();

      for (int i = 0; i < items.length; i++) {
         Matrix3x2fStack m = ctx.pose();
         m.pushMatrix();
         m.translate(sx + i * (size + gap), sy);
         m.scale(2.0F, 2.0F);
         if (stacks != null) {
            ctx.renderItem(stacks[i], 0, 0);
         } else {
            ItemIcons.draw(ctx, items[i], 0, 0);
         }

         m.popMatrix();
      }

      title(ctx, x1, y);
      if (stacks == null) {
         caption(ctx, Lang.t("The glint shows up once you are in a world", "Den Glint siehst du hier, sobald du in einer Welt bist"), x1, x2, y + h, -10525067);
      }

      return h;
   }

   private static ItemStack[] glintStacks() {
      if (!ItemIcons.stacksReady()) {
         return null;
      } else {
         Object world = Minecraft.getInstance().level;
         if (glintStacks == null || glintWorld != world) {
            Item[] items = new Item[]{
               Items.NETHERITE_SWORD, Items.DIAMOND_CHESTPLATE, Items.NETHERITE_PICKAXE, Items.ENCHANTED_BOOK, Items.BOW
            };
            ItemStack[] out = new ItemStack[items.length];

            for (int i = 0; i < items.length; i++) {
               out[i] = new ItemStack(items[i]);
               out[i].set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            }

            glintStacks = out;
            glintWorld = world;
         }

         return glintStacks;
      }
   }

   /** Height of the Blast Prot / Prot glint preview. */
   public static final int ENCHANT_GLINT_H = 104;

   /**
    * Blast Prot / Prot glint: three columns (others, Prot, Blast Prot), each a stand-in in worn diamond armour with that
    * glint as in the world, and next to it the icons (in a world).
    */
   public static int enchantGlint(GuiGraphics ctx, int x1, int y, int x2) {
      int h = ENCHANT_GLINT_H;
      ctx.fillGradient(x1, y, x2, y + h, -13946558, -15197146);
      ItemStack[] stacks = enchantStacks();
      boolean icons = stacks != null && stacks.length == 6;
      int figW = 46;
      int colW = figW + (icons ? 38 : 0);
      int gap = Math.max(6, Math.min(30, (x2 - x1 - 3 * colW) / 4));
      int left = (x1 + x2) / 2 - (3 * colW + 2 * gap) / 2;
      float t = (Util.getMillis() % 1000000L) / 1000.0F;
      for (int p = 0; p < 3; p++) {
         int px = left + p * (colW + gap);
         int kind = p == 0 ? 0 : p == 1 ? 2 : 1;
         com.astra.looks.StylePreviews.armorGlintFigure(ctx, kind, px, y + 8, figW, h - 22, t + p * 1.3F);
         if (icons) {
            for (int i = 0; i < 2; i++) {
               Matrix3x2fStack m = ctx.pose();
               m.pushMatrix();
               m.translate(px + figW + 4, y + 16 + i * 36);
               m.scale(2.0F, 2.0F);
               ctx.renderItem(stacks[p * 2 + i], 0, 0);
               m.popMatrix();
            }
         }
         String name = p == 0 ? Lang.t("Others", "Andere") : p == 1 ? "Prot" : "Blast Prot";
         caption(ctx, name, px, px + colW, y + h - 2, p == 0 ? -10525067 : -1381654);
      }
      if (!icons) {
         caption(ctx, Lang.t("Items show here once you are in a world", "Items siehst du hier, sobald du in einer Welt bist"), x1, x2, y + 12, -10525067);
      }

      title(ctx, x1, y);
      return h;
   }

   private static ItemStack[] enchantStacks() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && ItemIcons.stacksReady()) {
         if (enchantStacks == null || enchantWorld != mc.level) {
            Item[] items = new Item[]{
               Items.DIAMOND_SWORD, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.DIAMOND_CHESTPLATE, Items.NETHERITE_LEGGINGS
            };
            List<ResourceKey<Enchantment>> keys = List.of(
               Enchantments.SHARPNESS, Enchantments.UNBREAKING, Enchantments.PROTECTION, Enchantments.PROTECTION, Enchantments.BLAST_PROTECTION, Enchantments.BLAST_PROTECTION
            );

            ItemStack[] out;
            try {
               Registry<Enchantment> enchantments = mc.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
               out = new ItemStack[items.length];

               for (int i = 0; i < items.length; i++) {
                  out[i] = new ItemStack(items[i]);
                  out[i].enchant(enchantments.getOrThrow(keys.get(i)), i == 1 ? 3 : 4);
               }
            } catch (RuntimeException var6) {
               out = new ItemStack[0];
            }

            enchantStacks = out;
            enchantWorld = mc.level;
         }

         return enchantStacks;
      } else {
         return null;
      }
   }

   public static int trims(GuiGraphics ctx, int x1, int y, int x2) {
      int h = 52;
      ctx.fillGradient(x1, y, x2, y + h, -14867917, -15789541);
      ItemStack[] stacks = trimStacks();
      if (stacks != null && stacks.length > 0) {
         int size = 32;
         int gap = Math.max(4, Math.min(18, (x2 - x1 - stacks.length * size) / (stacks.length + 1)));
         int total = stacks.length * size + (stacks.length - 1) * gap;
         int sx = (x1 + x2 - total) / 2;
         int sy = y + 12;

         for (int i = 0; i < stacks.length; i++) {
            Matrix3x2fStack m = ctx.pose();
            m.pushMatrix();
            m.translate(sx + i * (size + gap), sy);
            m.scale(2.0F, 2.0F);
            ctx.renderItem(stacks[i], 0, 0);
            m.popMatrix();
         }
      } else {
         caption(
            ctx,
            Lang.t("You see the trims here once you are in a world", "Die Verzierungen siehst du hier, sobald du in einer Welt bist"),
            x1,
            x2,
            y + h / 2 + 5,
            -10525067
         );
      }

      title(ctx, x1, y);
      return h;
   }

   private static ItemStack[] trimStacks() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && ItemIcons.stacksReady()) {
         if (trimStacks == null || trimWorld != mc.level) {
            Item[] items = new Item[]{
               Items.NETHERITE_CHESTPLATE, Items.DIAMOND_HELMET, Items.DIAMOND_LEGGINGS, Items.NETHERITE_BOOTS, Items.IRON_CHESTPLATE
            };
            List<ResourceKey<TrimMaterial>> materials = List.of(
               TrimMaterials.AMETHYST, TrimMaterials.GOLD, TrimMaterials.REDSTONE, TrimMaterials.EMERALD, TrimMaterials.DIAMOND
            );
            List<ResourceKey<TrimPattern>> patterns = List.of(
               TrimPatterns.SILENCE, TrimPatterns.SENTRY, TrimPatterns.WILD, TrimPatterns.RIB, TrimPatterns.EYE
            );

            ItemStack[] out;
            try {
               Registry<TrimMaterial> mats = mc.level.registryAccess().lookupOrThrow(Registries.TRIM_MATERIAL);
               Registry<TrimPattern> pats = mc.level.registryAccess().lookupOrThrow(Registries.TRIM_PATTERN);
               out = new ItemStack[items.length];

               for (int i = 0; i < items.length; i++) {
                  out[i] = new ItemStack(items[i]);
                  out[i].set(DataComponents.TRIM, new ArmorTrim(mats.getOrThrow(materials.get(i)), pats.getOrThrow(patterns.get(i))));
               }
            } catch (RuntimeException var8) {
               out = new ItemStack[0];
            }

            trimStacks = out;
            trimWorld = mc.level;
         }

         return trimStacks;
      } else {
         return null;
      }
   }

   public static int crystal(GuiGraphics ctx, int x1, int y, int x2) {
      int h = 92;
      ctx.fillGradient(x1, y, x2, y + h, -15065034, -15986920);
      int w = Math.min(120, x2 - x1);
      StylePreviews.draw(
         ctx,
         StyleCatalog.Category.CRYSTAL,
         activePack(StyleCatalog.Category.CRYSTAL),
         (x1 + x2 - w) / 2,
         y + 4,
         w,
         h - 8,
         (float)Util.getMillis() / 1000.0F,
         0.0F
      );
      title(ctx, x1, y);
      return h;
   }

   public static int fullbright(GuiGraphics ctx, int x1, int y, int x2, ModConfig c) {
      int h = 60;
      int mid = (x1 + x2) / 2;

      for (int side = 0; side < 2; side++) {
         int a = side == 0 ? x1 : mid + 2;
         int b = side == 0 ? mid - 2 : x2;
         cave(ctx, a, y, b, y + h);
         float dark = 0.86F;
         if (side == 1 && c.fullbright) {
            dark *= 1.0F - (0.3F + 0.7F * c.fullbrightStrength);
         }

         if (dark > 0.005F) {
            ctx.fill(a, y, b, y + h, Math.round(dark * 255.0F) << 24);
         }

         String label = side == 0
            ? Lang.t("Normal", "Normal")
            : (c.fullbright ? "Fullbright " + Math.round(c.fullbrightStrength * 100.0F) + "%" : Lang.t("Fullbright off", "Fullbright aus"));
         caption(ctx, label, a, b, y + h, -1);
      }

      title(ctx, x1, y);
      return h;
   }

   private static void cave(GuiGraphics ctx, int x1, int y1, int x2, int y2) {
      PreviewTextures.Lookup stone = vanilla("block/stone.png");
      PreviewTextures.Lookup[] ores = new PreviewTextures.Lookup[]{
         vanilla("block/coal_ore.png"), vanilla("block/iron_ore.png"), vanilla("block/diamond_ore.png")
      };
      int tile = 15;
      ctx.enableScissor(x1, y1, x2, y2);
      int row = 0;

      for (int ty = y1; ty < y2; row++) {
         int col = 0;

         for (int tx = x1; tx < x2; col++) {
            int k = (col * 7 + row * 5) % 13;
            PreviewTextures.Lookup l = k < ores.length ? ores[k] : stone;
            if (!square(ctx, l, tx, ty, tile, -1)) {
               ctx.fill(tx, ty, tx + tile, ty + tile, -9474193);
            }

            tx += tile;
         }

         ty += tile;
      }

      ctx.disableScissor();
   }

   public static int world(GuiGraphics ctx, int x1, int y, int x2, ModConfig c) {
      int h = 64;
      int w = x2 - x1;
      int y2 = y + h;
      int horizon = y + h * 2 / 3;
      ModConfig.TimeMode mode = c.timeMode;
      boolean now = mode == ModConfig.TimeMode.NORMAL;
      if (now) {
         mode = phaseNow();
      }

      int top;
      int bottom;
      switch (mode) {
         case MORNING:
            top = -10980427;
            bottom = -806790;
            break;
         case EVENING:
            top = -13354894;
            bottom = -1149888;
            break;
         case NIGHT:
            top = -16447211;
            bottom = -15261377;
            break;
         default:
            top = -11894058;
            bottom = -5649424;
      }

      ctx.enableScissor(x1, y, x2, y2);
      ctx.fillGradient(x1, y, x2, horizon, top, bottom);
      if (mode == ModConfig.TimeMode.NIGHT) {
         for (int i = 0; i < 40; i++) {
            int sx = x1 + i * 73 % 997 * w / 997;
            int sy = y + i * 37 % 89 * (horizon - y - 6) / 89;
            ctx.fill(sx, sy, sx + 1, sy + 1, (i % 3 == 0 ? 255 : 160) << 24 | 16777215);
         }

         sun(ctx, x1 + w * 3 / 4, y + 14, 9, -1511691, 1086904560);
      } else if (mode == ModConfig.TimeMode.MORNING) {
         sun(ctx, x1 + w / 5, horizon - 9, 11, -11654, 1627369568);
      } else if (mode == ModConfig.TimeMode.EVENING) {
         sun(ctx, x1 + w * 4 / 5, horizon - 8, 11, -26038, 1895784496);
      } else {
         sun(ctx, x1 + w * 2 / 3, y + 12, 10, -2368, 1358950560);
      }

      float light = mode == ModConfig.TimeMode.NIGHT ? 0.35F : (mode == ModConfig.TimeMode.DAY ? 1.0F : 0.75F);

      for (int x = x1; x < x2; x += 3) {
         int hh = 4 + Math.round(3.0F * (float)Math.sin((x - x1) * 0.07F) + 2.0F * (float)Math.sin((x - x1) * 0.19F + 1.0F));
         ctx.fill(x, horizon - hh, x + 3, horizon, shade(-11174082, light));
      }

      ctx.fillGradient(x1, horizon, x2, y2, shade(-10641094, light), shade(-13279190, light));
      if (!c.hideWeather) {
         long t = Util.getMillis();

         for (int i = 0; i < 46; i++) {
            int rx = x1 + i * 131 % 1009 * w / 1009;
            int ry = y + (int)((t / 6L + i * 97L) % (h + 10)) - 8;
            ctx.fill(rx, ry, rx + 1, ry + 5, -1867987728);
         }
      }

      ctx.disableScissor();

      String time = switch (mode) {
         case MORNING -> Lang.t("Morning", "Morgens");
         case EVENING -> Lang.t("Evening", "Abends");
         case NIGHT -> Lang.t("Night", "Nacht");
         default -> Lang.t("Day", "Tag");
      };
      if (now) {
         time = Lang.t("Normal (now: ", "Normal (gerade: ") + time + ")";
      }

      String rain = c.hideWeather ? Lang.t("rain & snow hidden", "Regen & Schnee aus") : Lang.t("rain & snow visible", "Regen & Schnee sichtbar");
      caption(ctx, time + "  ·  " + rain, x1, x2, y2, -1);
      title(ctx, x1, y);
      return h;
   }

   private static ModConfig.TimeMode phaseNow() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return ModConfig.TimeMode.DAY;
      } else {
         long t = Math.floorMod(RealSky.dayTime(mc), 24000L);
         if (t >= 23000L || t < 1000L) {
            return ModConfig.TimeMode.MORNING;
         } else if (t < 11500L) {
            return ModConfig.TimeMode.DAY;
         } else {
            return t < 13500L ? ModConfig.TimeMode.EVENING : ModConfig.TimeMode.NIGHT;
         }
      }
   }

   private static void sun(GuiGraphics ctx, int cx, int cy, int size, int color, int glow) {
      int g = size + 6;
      ctx.fill(cx - g / 2, cy - g / 2, cx + g / 2, cy + g / 2, glow);
      ctx.fill(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2, color);
   }

   private static int shade(int color, float f) {
      int r = Math.round((color >> 16 & 0xFF) * f);
      int g = Math.round((color >> 8 & 0xFF) * f);
      int b = Math.round((color & 0xFF) * f);
      return color & 0xFF000000 | r << 16 | g << 8 | b;
   }

   public static int clearView(GuiGraphics ctx, int x1, int y, int x2, ModConfig c) {
      int h = 64;
      int gap = 4;
      int pw = (x2 - x1 - 2 * gap) / 3;

      for (int i = 0; i < 3; i++) {
         int a = x1 + i * (pw + gap);
         int b = i == 2 ? x2 : a + pw;
         ctx.enableScissor(a, y, b, y + h);
         switch (i) {
            case 0:
               distance(ctx, a, y, b, y + h, c.noFog);
               break;
            case 1:
               water(ctx, a, y, b, y + h, c.clearWater);
               break;
            default:
               lava(ctx, a, y, b, y + h, c.clearLava);
         }

         ctx.disableScissor();

         String label = switch (i) {
            case 0 -> c.noFog ? Lang.t("Far: no fog", "Ferne: kein Nebel") : Lang.t("Far: fog", "Ferne: Nebel");
            case 1 -> c.clearWater ? Lang.t("Water: clear", "Wasser: klar") : Lang.t("Water: normal", "Wasser: normal");
            default -> c.clearLava ? Lang.t("Lava: clear", "Lava: klar") : Lang.t("Lava: normal", "Lava: normal");
         };
         caption(ctx, label, a, b, y + h, -1);
      }

      title(ctx, x1, y);
      return h;
   }

   private static void distance(GuiGraphics ctx, int x1, int y1, int x2, int y2, boolean clear) {
      int fog = -4007438;
      int horizon = y1 + (y2 - y1) * 3 / 5;
      ctx.fillGradient(x1, y1, x2, horizon, -9461795, fog);
      int[] colors = new int[]{-9528747, -11107777, -12621267};
      float[] fogAmount = clear ? new float[]{0.08F, 0.04F, 0.0F} : new float[]{0.8F, 0.45F, 0.1F};
      int[] base = new int[]{horizon - 4, horizon + 4, horizon + 14};

      for (int layer = 0; layer < 3; layer++) {
         int col = mix(colors[layer], fog, fogAmount[layer]);

         for (int x = x1; x < x2; x += 2) {
            float k = (x - x1) * (0.05F + layer * 0.03F) + layer * 2.1F;
            int top = base[layer] - Math.round(5.0F * (float)Math.sin(k) + 3.0F * (float)Math.sin(k * 2.3F + 1.0F)) - 4;
            ctx.fill(x, top, x + 2, y2, col);
         }
      }
   }

   private static void water(GuiGraphics ctx, int x1, int y1, int x2, int y2, boolean clear) {
      int h = y2 - y1;
      int floor = y2 - h / 4;
      if (clear) {
         ctx.fillGradient(x1, y1, x2, y1 + 8, -6503184, -10643488);
         ctx.fillGradient(x1, y1 + 8, x2, floor, -11695142, -12880956);
      } else {
         ctx.fillGradient(x1, y1, x2, floor, -13739088, -14530930);
      }

      tiles(ctx, vanilla("block/sand.png"), x1, floor, x2, y2, 10, -1, -2570614);
      PreviewTextures.Lookup grass = vanilla("block/seagrass.png");
      int w = x2 - x1;

      for (int i = 0; i < 5; i++) {
         int gx = x1 + (i * 2 + 1) * w / 10 - 6;
         square(ctx, grass, gx, floor - 12, 12.0F, -1);
      }

      tiles(ctx, vanilla("block/stone.png"), x1 + w * 2 / 3, floor - 22, x1 + w * 2 / 3 + 8, floor, 8, -1, -8553091);
      if (!clear) {
         ctx.fill(x1, y1, x2, y2, -1709821842);
         ctx.fillGradient(x1, y1, x2, y2, 1056832, 1611142448);
      }
   }

   private static void lava(GuiGraphics ctx, int x1, int y1, int x2, int y2, boolean clear) {
      cave(ctx, x1, y1, x2, y2);
      PreviewTextures.Lookup lava = vanilla("block/lava_still.png");
      float alpha = clear ? 0.28F : 0.97F;
      int color = Math.round(alpha * 255.0F) << 24 | 16777215;
      tiles(ctx, lava, x1, y1, x2, y2, 16, color, Math.round(alpha * 255.0F) << 24 | 13981466);
      if (!clear) {
         ctx.fill(x1, y1, x2, y2, 1358912000);
      }
   }

   public static int groundItems(GuiGraphics ctx, int x1, int y, int x2, ModConfig c) {
      int h = 78;
      int ground = y + h - 18;
      scene(ctx, x1, y, x2, y + h);
      int outline = ItemGlow.outline();
      int w = x2 - x1;

      for (int i = 0; i < GROUND.length; i++) {
         float size = 14.0F * c.groundItemSize * c.groundItemSizes.getOrDefault(GROUND[i][1], 1.0F);
         size = Math.max(3.0F, Math.min(h - 22.0F, size));
         float bob = (float)Math.sin(Util.getMillis() / 500.0 + i * 1.7) * 1.5F;
         float cx = x1 + w * (i + 1) / 4.0F;
         float top = ground - size - 3.0F + bob;
         if (c.groundItemShadow) {
            float sw = Math.max(4.0F, size * 0.7F);
            ctx.fill(Math.round(cx - sw / 2.0F), ground - 1, Math.round(cx + sw / 2.0F), ground + 2, 1342177280);
            ctx.fill(Math.round(cx - sw / 3.0F), ground - 2, Math.round(cx + sw / 3.0F), ground + 3, 805306368);
         }

         String path = "item/" + GROUND[i][0] + ".png";
         if (outline != 0) {
            PreviewTextures.Lookup sil = PreviewTextures.silhouette(null, "assets/minecraft/textures/" + path);
            float o = Math.max(1.0F, size / 16.0F);

            for (int dx = -1; dx <= 1; dx++) {
               for (int dy = -1; dy <= 1; dy++) {
                  if (dx != 0 || dy != 0) {
                     square(ctx, sil, cx - size / 2.0F + dx * o, top + dy * o, size, outline);
                  }
               }
            }
         }

         square(ctx, vanilla(path), cx - size / 2.0F, top, size, -1);
      }

      title(ctx, x1, y);
      String info = Lang.t("Size ", "Größe ")
         + Math.round(c.groundItemSize * 100.0F)
         + "%"
         + (outline != 0 ? Lang.t("  ·  glow on", "  ·  Leuchten an") : "")
         + (c.groundItemShadow ? Lang.t("  ·  shadow", "  ·  Schatten") : "");
      caption(ctx, info, x1, x2, y + h, -1);
      return h;
   }

   public static int zoom(GuiGraphics ctx, int x1, int y, int x2, ModConfig c) {
      int h = 72;
      int mid = (x1 + x2) / 2;

      for (int side = 0; side < 2; side++) {
         int a = side == 0 ? x1 : mid + 2;
         int b = side == 0 ? mid - 2 : x2;
         float z = side == 1 && c.zoomEnabled ? c.zoomLevel : 1.0F;
         int cx = (a + b) / 2;
         int cy = y + 28;
         ctx.enableScissor(a, y, b, y + h);
         ctx.fillGradient(a, y, b, y + h, -10580010, -4927248);
         Matrix3x2fStack m = ctx.pose();
         m.pushMatrix();
         m.translate(cx, cy);
         m.scale(z, z);
         farScene(ctx);
         m.popMatrix();
         ctx.fill(cx - 3, cy, cx + 4, cy + 1, -520093697);
         ctx.fill(cx, cy - 3, cx + 1, cy + 4, -520093697);
         ctx.disableScissor();
         String label = side == 0
            ? Lang.t("Normal", "Normal")
            : (c.zoomEnabled ? "Zoom " + String.format(Locale.ROOT, "%.1fx", c.zoomLevel) : Lang.t("Zoom off", "Zoom aus"));
         caption(ctx, label, a, b, y + h, -1);
      }

      title(ctx, x1, y);
      return h;
   }

   private static void farScene(GuiGraphics ctx) {
      int horizon = 8;
      ctx.fillGradient(-400, horizon, 400, 160, -10839496, -13673950);

      for (int x = -120; x < 120; x += 2) {
         int hh = 1 + Math.round(2.0F * (float)Math.sin(x * 0.11F) + 1.2F * (float)Math.sin(x * 0.37F + 2.0F));
         ctx.fill(x, horizon - Math.max(0, hh), x + 2, horizon + 1, -11631564);
      }

      PreviewTextures.Lookup log = vanilla("block/oak_log.png");
      PreviewTextures.Lookup leaves = vanilla("block/oak_leaves.png");

      for (int tx : new int[]{-30, -17, 14, 26}) {
         for (int k = 1; k <= 3; k++) {
            square(ctx, log, tx, horizon - k * 1.2F, 1.2F, -1);
         }

         square(ctx, leaves, tx - 1.2F, horizon - 6.0F, 3.6F, -10772422);
      }

      PreviewTextures.Lookup obsidian = vanilla("block/obsidian.png");

      for (int i = 0; i < 3; i++) {
         int top = horizon - (i + 1) * 2;
         if (!square(ctx, obsidian, -1.0F, top, 2.0F, -1)) {
            ctx.fill(-1, top, 1, top + 2, -15002576);
         }
      }

      square(ctx, vanilla("item/end_crystal.png"), -1.5F, -1.5F, 3.0F, -1);
   }

   public static int handPosition(GuiGraphics ctx, int x1, int y, int x2, ModConfig c) {
      int bw = Math.min(x2 - x1, 200);
      int bh = bw * 9 / 16;
      int bx = (x1 + x2 - bw) / 2;
      int cx = bx + bw / 2;
      int cy = y + bh / 2;
      ctx.enableScissor(bx, y, bx + bw, y + bh);
      scene(ctx, bx, y, bx + bw, y + bh);
      float f = 1.428F;
      float aspect = 1.7777778F;
      float depth = Math.max(0.2F, 0.72F + c.handZ);
      float wx = 0.56F + c.handX - 0.1F * c.handSize;
      float wy = -0.52F + c.handY + 0.3F * c.handSize;
      float sx = cx + wx / depth * f / aspect * bw / 2.0F;
      float sy = cy - wy / depth * f * bh / 2.0F;
      float size = 0.45F * c.handSize / depth * f * bh / 2.0F;
      square(ctx, vanilla("item/netherite_sword.png"), sx - size / 2.0F, sy - size / 2.0F, size, -1);
      int slot = Math.max(6, bw / 22);
      int hx = cx - slot * 9 / 2;
      int hy = y + bh - slot - 2;

      for (int i = 0; i < 9; i++) {
         ctx.fill(hx + i * slot, hy, hx + (i + 1) * slot - 1, hy + slot, i == 0 ? -1325400065 : -1879048192);
      }

      ctx.fill(cx - 3, cy, cx + 4, cy + 1, -520093697);
      ctx.fill(cx, cy - 3, cx + 1, cy + 4, -520093697);
      ctx.disableScissor();
      title(ctx, bx, y);
      return bh;
   }

   private static Identifier skin() {
      LocalPlayer p = Minecraft.getInstance().player;
      return p != null ? p.getSkin().body().texturePath() : DefaultPlayerSkin.getDefaultTexture();
   }

   private static void figure(GuiGraphics ctx, float fx, float fy, float s, int tint, boolean armor, float alpha) {
      Identifier skin = skin();
      int col = Math.round(alpha * 255.0F) << 24 | tint & 16777215;
      float x = fx - 8.0F * s;
      float y = fy - 32.0F * s;
      region(ctx, skin, 64, 64, x + 4.0F * s, y, 8.0F * s, 8.0F * s, 8, 8, 8, 8, col);
      region(ctx, skin, 64, 64, x + 4.0F * s, y, 8.0F * s, 8.0F * s, 40, 8, 8, 8, col);
      region(ctx, skin, 64, 64, x + 4.0F * s, y + 8.0F * s, 8.0F * s, 12.0F * s, 20, 20, 8, 12, col);
      region(ctx, skin, 64, 64, x, y + 8.0F * s, 4.0F * s, 12.0F * s, 44, 20, 4, 12, col);
      region(ctx, skin, 64, 64, x + 12.0F * s, y + 8.0F * s, 4.0F * s, 12.0F * s, 36, 52, 4, 12, col);
      region(ctx, skin, 64, 64, x + 4.0F * s, y + 20.0F * s, 4.0F * s, 12.0F * s, 4, 20, 4, 12, col);
      region(ctx, skin, 64, 64, x + 8.0F * s, y + 20.0F * s, 4.0F * s, 12.0F * s, 20, 52, 4, 12, col);
      if (armor) {
         PreviewTextures.Lookup outer = vanilla("entity/equipment/humanoid/diamond.png");
         PreviewTextures.Lookup legs = vanilla("entity/equipment/humanoid_leggings/diamond.png");
         float g = 0.5F * s;
         if (legs.ready()) {
            PreviewTextures.Tex t = legs.tex();
            region(ctx, t.id(), t.width(), t.height(), x + 4.0F * s - g, y + 8.0F * s, 8.0F * s + 2.0F * g, 12.0F * s + g, 20, 20, 8, 12, col);
            region(ctx, t.id(), t.width(), t.height(), x + 4.0F * s - g, y + 20.0F * s, 4.0F * s + g, 12.0F * s, 4, 20, 4, 12, col);
            region(ctx, t.id(), t.width(), t.height(), x + 8.0F * s, y + 20.0F * s, 4.0F * s + g, 12.0F * s, 4, 20, 4, 12, col);
         }

         if (outer.ready()) {
            PreviewTextures.Tex t = outer.tex();
            region(ctx, t.id(), t.width(), t.height(), x + 4.0F * s - g, y + 20.0F * s, 4.0F * s + g, 12.0F * s + g, 4, 20, 4, 12, col);
            region(ctx, t.id(), t.width(), t.height(), x + 8.0F * s, y + 20.0F * s, 4.0F * s + g, 12.0F * s + g, 4, 20, 4, 12, col);
            region(ctx, t.id(), t.width(), t.height(), x + 4.0F * s - g, y + 8.0F * s - g, 8.0F * s + 2.0F * g, 12.0F * s + 2.0F * g, 20, 20, 8, 12, col);
            region(ctx, t.id(), t.width(), t.height(), x - g, y + 8.0F * s - g, 4.0F * s + g, 12.0F * s + 2.0F * g, 44, 20, 4, 12, col);
            region(ctx, t.id(), t.width(), t.height(), x + 12.0F * s, y + 8.0F * s - g, 4.0F * s + g, 12.0F * s + 2.0F * g, 44, 20, 4, 12, col);
            region(ctx, t.id(), t.width(), t.height(), x + 4.0F * s - g, y - g, 8.0F * s + 2.0F * g, 8.0F * s + 2.0F * g, 8, 8, 8, 8, col);
         }
      }
   }

   public static int death(GuiGraphics ctx, int x1, int y, int x2, ModConfig c) {
      int h = 80;
      int ground = y + h - 14;
      scene(ctx, x1, y, x2, y + h);
      float red = c.noDeathAnim ? c.deathRedSeconds : 1.0F;
      float alive = 1.4F;
      float gone = 0.9F;
      float period = alive + red + gone;
      float t = (float)Util.getMillis() / 1000.0F % period;
      float s = 1.6F;
      float fx = (x1 + x2) / 2.0F;
      ctx.enableScissor(x1, y, x2, y + h);
      if (t < alive) {
         figure(ctx, fx, ground, s, 16777215, false, 1.0F);
      } else if (t < alive + red) {
         float d = t - alive;
         if (c.noDeathAnim) {
            figure(ctx, fx, ground, s, 16738922, false, 1.0F);
         } else {
            float k = Math.min(1.0F, (float)Math.sqrt(d / 1.0F * 1.6F));
            Matrix3x2fStack m = ctx.pose();
            m.pushMatrix();
            m.translate(fx, ground - 8.0F * s * k);
            m.rotate((float)Math.toRadians(-90.0F * k));
            figure(ctx, 0.0F, 0.0F, s, 16738922, false, 1.0F);
            m.popMatrix();
         }
      } else if (!c.noDeathAnim) {
         float p = Math.min(1.0F, (t - alive - red) / 0.5F);
         if (p < 1.0F) {
            for (int i = 0; i < 8; i++) {
               float px = fx - 32.0F * s * (i * 37 % 29 / 29.0F) + (i % 2 == 0 ? -1 : 1) * p * 6.0F;
               float py = ground - 6 - p * 14.0F - i * 13 % 7;
               int a = Math.round((1.0F - p) * 200.0F);
               ctx.fill(Math.round(px), Math.round(py), Math.round(px) + 3, Math.round(py) + 3, a << 24 | 15263976);
            }
         }
      }

      ctx.disableScissor();
      String label = c.noDeathAnim
         ? Lang.t("Stays standing, red for ", "Bleibt stehen, rot für ") + String.format(Locale.ROOT, "%.1f s", c.deathRedSeconds)
         : Lang.t("Minecraft: falls over", "Minecraft: kippt um");
      caption(ctx, label, x1, x2, y + h, -1);
      title(ctx, x1, y);
      return h;
   }

   public static int armor(GuiGraphics ctx, int x1, int y, int x2, ModConfig c) {
      int h = 80;
      int mid = (x1 + x2) / 2;
      int ground = y + h - 14;

      for (int side = 0; side < 2; side++) {
         int a = side == 0 ? x1 : mid + 2;
         int b = side == 0 ? mid - 2 : x2;
         scene(ctx, a, y, b, y + h);
         boolean withArmor = side == 1 || !c.hideOwnArmor;
         figure(ctx, (a + b) / 2.0F, ground, 1.6F, 16777215, withArmor, 1.0F);
         caption(ctx, side == 0 ? Lang.t("You see", "Du siehst") : Lang.t("Others see", "Andere sehen"), a, b, y + h, -1);
      }

      title(ctx, x1, y);
      return h;
   }

   public static int colors(GuiGraphics ctx, int x1, int y, int x2, boolean on, IntUnaryOperator grade) {
      int h = 64;
      int mid = (x1 + x2) / 2;
      landscape(ctx, x1, y, mid - 2, y + h, IntUnaryOperator.identity());
      landscape(ctx, mid + 2, y, x2, y + h, on ? grade : IntUnaryOperator.identity());
      caption(ctx, Lang.t("Before", "Vorher"), x1, mid - 2, y + h, -1);
      caption(ctx, on ? Lang.t("After", "Nachher") : Lang.t("After (off)", "Nachher (aus)"), mid + 2, x2, y + h, -1);
      title(ctx, x1, y);
      return h;
   }

   private static void landscape(GuiGraphics ctx, int x1, int y1, int x2, int y2, IntUnaryOperator g) {
      int w = x2 - x1;
      int h = y2 - y1;
      int horizon = y1 + h * 3 / 5;
      ctx.enableScissor(x1, y1, x2, y2);
      int[] sky = new int[]{-12684088, -11499050, -9789985, -7949849, -6044178, -3876109};
      int band = Math.max(1, (horizon - y1) / (sky.length - 1));

      for (int i = 0; i < sky.length - 1; i++) {
         int a = y1 + i * band;
         int b = i == sky.length - 2 ? horizon : a + band;
         ctx.fillGradient(x1, a, x2, b, g.applyAsInt(sky[i]), g.applyAsInt(sky[i + 1]));
      }

      sun(ctx, x1 + w * 3 / 4, y1 + 12, 9, g.applyAsInt(-2896), g.applyAsInt(-530528) & 16777215 | 1342177280);

      for (int x = x1; x < x2; x += 3) {
         int hh = 5 + Math.round(4.0F * (float)Math.sin((x - x1) * 0.08F) + 2.0F * (float)Math.sin((x - x1) * 0.23F));
         ctx.fill(x, horizon - hh, x + 3, horizon, g.applyAsInt(-11567299));
      }

      ctx.fill(x1, horizon, x2, horizon + 6, g.applyAsInt(-10638790));
      ctx.fill(x1, horizon + 6, x2, y2, g.applyAsInt(-8760268));
      ctx.fill(x1 + w / 8, horizon + 1, x1 + w * 3 / 8, horizon + 6, g.applyAsInt(-12750895));
      int[] colors = new int[]{-3786194, -864213, -6599728, -1184275, -1537506};

      for (int i = 0; i < colors.length; i++) {
         int bx = x1 + w / 2 + i * 7 - 6;
         if (bx + 5 > x2) {
            break;
         }

         ctx.fill(bx, horizon - 5, bx + 5, horizon, g.applyAsInt(colors[i]));
      }

      ctx.disableScissor();
   }

   public static int shields(GuiGraphics ctx, int x1, int y, int x2, ModConfig c) {
      int h = 46;
      int mid = (x1 + x2) / 2;
      String pack = activePack(StyleCatalog.Category.SHIELD);
      PreviewTextures.Lookup tex = PreviewTextures.first(
         pack, true, "assets/minecraft/textures/entity/shield_base_nopattern.png", "assets/minecraft/textures/entity/shield/shield_base_nopattern.png"
      );

      for (int side = 0; side < 2; side++) {
         int a = side == 0 ? x1 : mid + 3;
         int b = side == 0 ? mid - 3 : x2;
         int color = (side == 0 ? c.shieldReadyColor : c.shieldBlockedColor) | 0xFF000000;
         Theme.round(ctx, a, y, b, y + h, Theme.withAlpha(color, 0.22F));
         float sh = h - 8;
         float sw = sh * 12.0F / 22.0F;
         if (tex.ready()) {
            PreviewTextures.Tex t = tex.tex();
            float k = t.width() / 64.0F;
            region(
               ctx,
               t.id(),
               t.width(),
               t.height(),
               a + 8,
               y + 4,
               sw,
               sh,
               Math.round(1.0F * k),
               Math.round(1.0F * k),
               Math.round(12.0F * k),
               Math.round(22.0F * k),
               c.shieldTint ? color : -1
            );
         }

         String label = side == 0 ? Lang.t("Ready", "Bereit") : Lang.t("Disabled", "Gesperrt");
         int lx = Math.round(a + 16 + sw);
         int ly = y + h / 2 - 4;
         int lc = color;
         com.astra.studio.ui.StudioText.plain(() -> ctx.drawString(font(), label, lx, ly, lc, true));
      }

      return h;
   }

   private SettingsPreviews() {
   }
}
