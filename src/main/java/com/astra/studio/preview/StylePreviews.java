package com.astra.studio.preview;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import com.astra.studio.StyleCatalog;
import com.astra.studio.access.Vault;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.cosmetic.Cosmetics;
import com.astra.studio.glow.GlintColor;
import com.astra.studio.katana.KatanaTint;
import com.astra.studio.mixin.GuiGraphicsAccessor;
import com.astra.studio.ui.ItemIcons;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.Theme;
import com.astra.studio.view.BreakColor;
import com.astra.studio.view.GrassColor;
import com.astra.studio.view.SnowColor;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Vector2f;

public final class StylePreviews {
   private static final String TEX = "assets/minecraft/textures/";
   private static final String CRYSTAL_ENTITY = "assets/minecraft/textures/entity/end_crystal/end_crystal.png";
   private static final String ANCHOR_TOP = "assets/minecraft/textures/block/respawn_anchor_top.png";
   private static final String ANCHOR_TOP_OFF = "assets/minecraft/textures/block/respawn_anchor_top_off.png";
   private static final String ANCHOR_SIDE = "assets/minecraft/textures/block/respawn_anchor_side4.png";
   private static final String FIRE = "assets/minecraft/textures/block/fire_0.png";
   private static final String FIRE_1 = "assets/minecraft/textures/block/fire_1.png";
   private static final String NETHERRACK = "assets/minecraft/textures/block/netherrack.png";
   private static final String ARMOR = "assets/minecraft/textures/entity/equipment/humanoid/";
   private static final String LEGGINGS = "assets/minecraft/textures/entity/equipment/humanoid_leggings/";
   private static final String[] ARMOR_MATERIALS = new String[]{"netherite", "diamond", "iron", "gold", "chainmail", "leather"};
   private static final String SHIELD = "assets/minecraft/textures/entity/shield_base_nopattern.png";
   private static final String SHIELD_BASE = "assets/minecraft/textures/entity/shield_base.png";
   private static final String SHIELD_PATTERN = "assets/minecraft/textures/entity/shield/";
   private static final String SHIELD_26 = "assets/minecraft/textures/entity/shield/shield_base_nopattern.png";
   private static final String SHIELD_BASE_26 = "assets/minecraft/textures/entity/shield/shield_base.png";
   private static final String GLINT = "assets/minecraft/textures/misc/enchanted_glint_armor.png";
   private static final String INVENTORY = "assets/minecraft/textures/gui/container/inventory.png";
   private static final String CHEST_GUI = "assets/minecraft/textures/gui/container/generic_54.png";
   private static final String CROSSHAIR = "assets/minecraft/textures/gui/sprites/hud/crosshair.png";
   private static final String HOTBAR = "assets/minecraft/textures/gui/sprites/hud/hotbar.png";
   private static final String BUTTON = "assets/minecraft/textures/gui/sprites/widget/button.png";
   private static final String BUTTON_HL = "assets/minecraft/textures/gui/sprites/widget/button_highlighted.png";
   private static final String HOTBAR_SELECTION = "assets/minecraft/textures/gui/sprites/hud/hotbar_selection.png";
   private static final String HEART = "assets/minecraft/textures/gui/sprites/hud/heart/";
   private static final String GRASS_TOP = "assets/minecraft/textures/block/grass_block_top.png";
   private static final String GRASS_SIDE = "assets/minecraft/textures/block/grass_block_side.png";
   private static final String GRASS_OVERLAY = "assets/minecraft/textures/block/grass_block_side_overlay.png";
   private static final String GRASS_SNOW = "assets/minecraft/textures/block/grass_block_snow.png";
   private static final String ELYTRA_WINGS = "assets/minecraft/textures/entity/equipment/wings/elytra.png";
   private static final String FONT_ASCII = "assets/minecraft/textures/font/ascii.png";
   private static final String SNOW = "assets/minecraft/textures/block/snow.png";
   private static final String SHIELD_ITEM = "assets/minecraft/textures/item/shield_base_nopattern.png";
   private static final String SHIELD_ITEM_BASE = "assets/minecraft/textures/item/shield_base.png";
   private static final int GRASS_GREEN = -7226023;
   private static final String KATANA_HANDLE = "assets/astrax/textures/item/katana_handle.png";
   private static final String KATANA_BLADE = "assets/astrax/textures/item/katana_blade.png";
   private static final int WHITE = -1;
   private static final String[] ORES = new String[]{
      "diamond_ore",
      "deepslate_diamond_ore",
      "emerald_ore",
      "deepslate_emerald_ore",
      "gold_ore",
      "iron_ore",
      "redstone_ore",
      "lapis_ore",
      "coal_ore",
      "copper_ore",
      "deepslate_gold_ore",
      "deepslate_iron_ore",
      "deepslate_redstone_ore",
      "deepslate_lapis_ore",
      "deepslate_coal_ore",
      "deepslate_copper_ore",
      "nether_gold_ore",
      "nether_quartz_ore"
   };
   private static final String[] PARTICLES = new String[]{
      "critical_hit",
      "enchanted_hit",
      "damage",
      "heart",
      "glint",
      "angry",
      "explosion_0",
      "sweep_0",
      "flash",
      "totem_0",
      "generic_0",
      "spell_0",
      "effect_0",
      "flame",
      "soul_fire_flame",
      "note",
      "lava",
      "big_smoke_0",
      "glow",
      "spark_0",
      "bubble"
   };
   private static final Map<String, StylePreviews.ParticleInfo> PARTICLE_INFO = new ConcurrentHashMap<>();
   private static final StylePreviews.ParticleInfo COUNTING = new StylePreviews.ParticleInfo(List.of(), 0);
   private static final ExecutorService PARTICLE_SCAN = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "Astra Partikel-Vorschau");
      t.setDaemon(true);
      return t;
   });
   private static final int WATER_BLUE = -12618012;
   private static final String[] OTHER_ARMOR = new String[]{"iron", "gold", "chainmail", "leather", "copper", "turtle_scute"};
   private static final int SPOT = 64;
   private static PreviewTextures.Tex spotTex;
   public static Set<String> missingForTest;
   private static String currentForTest;

   public static void draw(GuiGraphics ctx, StyleCatalog.Category category, String pack, int x, int y, int w, int h, float time, float hover) {
      if (missingForTest != null) {
         currentForTest = category.id + ":" + pack;
      }

      switch (category) {
         default:
            float d = Math.min(w, h) * 1.15F;
            blit(ctx, spot(), x + (w - d) / 2.0F, y + (h - d) / 2.0F, d, d, 0, 0, 64, 64, Theme.withAlpha(-1, 0.09F + 0.05F * hover));
         case HOTBAR:
         case HEARTS:
         case HUNGER:
         case CROSSHAIR:
         case SKY:
         case INVENTORY:
         case GUI:
            switch (category) {
               case HOTBAR:
                  hotbar(ctx, pack, x, y, w, h, time);
                  break;
               case HEARTS:
                  hearts(ctx, pack, x, y, w, h, time);
                  break;
               case HUNGER:
                  hunger(ctx, pack, x, y, w, h, time);
                  break;
               case CROSSHAIR:
                  crosshair(ctx, pack, x, y, w, h, time);
                  break;
               case SKY:
                  sky(ctx, pack, x, y, w, h, time);
                  break;
               case INVENTORY:
                  inventory(ctx, pack, x, y, w, h, time);
                  break;
               case GUI:
                  gui(ctx, pack, x, y, w, h, time);
                  break;
               case CRYSTAL:
                  crystal(ctx, pack, x, y, w, h, time, hover);
                  break;
               case ANCHOR:
                  anchor(ctx, pack, x, y, w, h, time, hover);
                  break;
               case OBSIDIAN:
                  block(ctx, pack, "obsidian", x, y, w, h, time, hover);
                  break;
               case GLOWSTONE:
                  block(ctx, pack, "glowstone", x, y, w, h, time, hover);
                  break;
               case GRASS:
                  grassBlock(ctx, pack, x, y, w, h, time);
                  break;
               case STONE:
                  block(ctx, pack, "stone", x, y, w, h, time, hover);
                  break;
               case DEEPSLATE:
                  block(ctx, pack, "deepslate", x, y, w, h, time, hover);
                  break;
               case TOTEM:
                  item(ctx, pack, "totem_of_undying", x, y, w, h, time, hover);
                  break;
               case PEARL:
                  item(ctx, pack, "ender_pearl", x, y, w, h, time, hover);
                  break;
               case XPBOTTLE:
                  item(ctx, pack, "experience_bottle", x, y, w, h, time, hover);
                  break;
               case GAPPLE:
                  item(ctx, pack, "golden_apple", x, y, w, h, time, hover);
                  break;
               case EGAPPLE:
                  item(ctx, pack, "enchanted_golden_apple", x, y, w, h, time, hover);
                  break;
               case MACE:
                  if ("mace_astra_katana".equals(pack)) {
                     katana(ctx, pack, x, y, w, h, time);
                  } else {
                     item(ctx, pack, "mace", x, y, w, h, time, hover);
                  }
                  break;
               case WINDCHARGE:
                  item(ctx, pack, "wind_charge", x, y, w, h, time, hover);
                  break;
               case TRIDENT:
                  item(ctx, pack, "trident", x, y, w, h, time, hover);
                  break;
               case COBWEB:
                  cobweb(ctx, pack, x, y, w, h, time);
                  break;
               case BLOCKBREAK:
                  blockBreak(ctx, pack, x, y, w, h, time);
                  break;
               case SNOW:
                  snow(ctx, pack, x, y, w, h, time);
                  break;
               case NETHERITE_SWORD:
                  item(ctx, pack, "netherite_sword", x, y, w, h, time, hover);
                  break;
               case DIAMOND_SWORD:
                  item(ctx, pack, "diamond_sword", x, y, w, h, time, hover);
                  break;
               case NETHERITE_AXE:
                  item(ctx, pack, "netherite_axe", x, y, w, h, time, hover);
                  break;
               case DIAMOND_AXE:
                  item(ctx, pack, "diamond_axe", x, y, w, h, time, hover);
                  break;
               case NETHERITE_PICKAXE:
                  item(ctx, pack, "netherite_pickaxe", x, y, w, h, time, hover);
                  break;
               case DIAMOND_PICKAXE:
                  item(ctx, pack, "diamond_pickaxe", x, y, w, h, time, hover);
                  break;
               case NETHERITE_SHOVEL:
                  item(ctx, pack, "netherite_shovel", x, y, w, h, time, hover);
                  break;
               case DIAMOND_SHOVEL:
                  item(ctx, pack, "diamond_shovel", x, y, w, h, time, hover);
                  break;
               case BOW:
                  item(ctx, pack, "bow", x, y, w, h, time, hover);
                  break;
               case CROSSBOW:
                  modelItem(ctx, pack, "minecraft:item/crossbow", x, y, w, h, time, hover);
                  break;
               case NETHERITE_ARMOR:
                  armor(ctx, pack, new String[]{"netherite"}, x, y, w, h, time, hover);
                  break;
               case DIAMOND_ARMOR:
                  armor(ctx, pack, new String[]{"diamond"}, x, y, w, h, time, hover);
                  break;
               case ELYTRA:
                  elytra(ctx, pack, x, y, w, h, time, hover);
                  break;
               case FIREWORK:
                  item(ctx, pack, "firework_rocket", x, y, w, h, time, hover);
                  break;
               case FONT:
                  font(ctx, pack, x, y, w, h, time);
                  break;
               case FIRE:
                  fire(ctx, pack, x, y, w, h, time);
                  break;
               case ARMOR:
                  armor(ctx, pack, OTHER_ARMOR, x, y, w, h, time, hover);
                  break;
               case GLINT:
                  glint(ctx, pack, x, y, w, h, time, hover);
                  break;
               case SHIELD:
                  shield(ctx, pack, x, y, w, h, time, hover);
                  break;
               case ORE:
                  ore(ctx, pack, x, y, w, h, time, hover);
                  break;
               case PARTICLE:
                  particles(ctx, pack, x, y, w, h, time);
                  break;
               case ARROW:
                  pair(ctx, pack, "arrow", "spectral_arrow", x, y, w, h, time, hover);
                  break;
               case LIQUID:
                  liquid(ctx, pack, x, y, w, h, time);
                  break;
               case POTION:
                  pair(ctx, pack, "splash_potion", "potion", x, y, w, h, time, hover);
                  break;
               case TNT:
                  block(ctx, pack, "tnt", x, y, w, h, time, hover);
                  break;
               case LEVER:
                  item(ctx, pack, "lever", x, y, w, h, time, hover);
            }
      }
   }

   private static void ore(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time, float hover) {
      String[] paths = new String[ORES.length];

      for (int i = 0; i < ORES.length; i++) {
         paths[i] = "assets/minecraft/textures/block/" + ORES[i] + ".png";
      }

      PreviewTextures.Lookup l = PreviewTextures.first(pack, true, paths);
      if (l.loading()) {
         loading(ctx, x, y, w, h, time);
      } else if (!l.ready()) {
         missing(ctx, x, y, w, h);
      } else {
         isoBlock(ctx, l.tex(), l.tex(), x, y, w, h, time, hover);
      }
   }

   private static StylePreviews.ParticleInfo particleInfo(String pack) {
      if (pack == null) {
         return new StylePreviews.ParticleInfo(List.of(PARTICLES), 0);
      } else {
         StylePreviews.ParticleInfo info = PARTICLE_INFO.get(pack);
         if (info != null) {
            return info;
         } else {
            PARTICLE_INFO.put(pack, COUNTING);
            PARTICLE_SCAN.execute(() -> PARTICLE_INFO.put(pack, scanParticles(pack)));
            return COUNTING;
         }
      }
   }

   private static StylePreviews.ParticleInfo scanParticles(String pack) {
      List<String> visible = new ArrayList<>();
      List<String> hidden = new ArrayList<>();
      Path root = PreviewTextures.packRootOf(pack).orElse(null);
      if (root != null) {
         Set<String> files = new TreeSet<>();
         Path dir = root.resolve("assets/minecraft/textures/particle");

         try (Stream<Path> s = Files.list(dir)) {
            s.<String>map(f -> f.getFileName().toString()).filter(n -> n.endsWith(".png")).forEach(n -> files.add(n.substring(0, n.length() - 4)));
         } catch (Exception var19) {
         }

         List<String> ordered = new ArrayList<>();

         for (String p : PARTICLES) {
            if (files.remove(p)) {
               ordered.add(p);
            }
         }

         ordered.addAll(files);

         for (String name : ordered) {
            boolean any = true;

            try (InputStream in = Vault.open(dir.resolve(name + ".png"))) {
               BufferedImage img = ImageIO.read(in);
               any = false;
               if (img != null) {
                  for (int y = 0; y < img.getHeight() && !any; y++) {
                     for (int x = 0; x < img.getWidth(); x++) {
                        if (img.getRGB(x, y) >>> 24 > 20) {
                           any = true;
                           break;
                        }
                     }
                  }
               }
            } catch (Exception var17) {
               any = true;
            }

            (any ? visible : hidden).add(name);
         }
      }

      return visible.isEmpty() && hidden.isEmpty()
         ? new StylePreviews.ParticleInfo(List.of(PARTICLES), 0)
         : new StylePreviews.ParticleInfo(List.copyOf(visible), hidden.size());
   }

   private static void particles(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
      StylePreviews.ParticleInfo info = particleInfo(pack);
      if (info == COUNTING) {
         loading(ctx, x, y, w, h, time);
      } else {
         List<PreviewTextures.Tex> shown = new ArrayList<>();
         boolean loading = false;

         for (String p : info.names()) {
            if (shown.size() >= 4) {
               break;
            }

            PreviewTextures.Lookup l = PreviewTextures.get(pack, "assets/minecraft/textures/particle/" + p + ".png");
            if (l.loading()) {
               loading = true;
            } else if (l.ready()) {
               shown.add(l.tex());
            }
         }

         Font font = Minecraft.getInstance().font;
         if (shown.isEmpty()) {
            if (loading) {
               loading(ctx, x, y, w, h, time);
               return;
            }

            if (info.invisible() == 0) {
               missing(ctx, x, y, w, h);
               return;
            }

            float s = Math.min(w, h) * 0.34F;
            float cx = x + w / 2.0F;
            float cy = y + h / 2.0F;
            Theme.smallText(ctx, font, "✦", cx - font.width("✦") * 1.5F, cy - 12.0F, 1627389951, 3.0F, false);
            ctx.fill(Math.round(cx - s / 2.0F), Math.round(cy - 1.0F), Math.round(cx + s / 2.0F), Math.round(cy + 1.0F), -1057008299);
         } else {
            int n = shown.size();
            int cols = n == 1 ? 1 : 2;
            int rows = (n + 1) / 2;
            float cell = Math.min((float)w / cols, (float)h / rows) * 0.8F;
            float ox = x + (w - cols * cell) / 2.0F;
            float oy = y + (h - rows * cell) / 2.0F;

            for (int i = 0; i < n; i++) {
               PreviewTextures.Tex t = shown.get(i);
               float bob = (float)Math.sin(time * 2.0F + i) * 1.2F;
               int side = Math.min(t.width(), t.height());
               blit(ctx, t, ox + i % cols * cell + cell * 0.1F, oy + i / cols * cell + cell * 0.1F + bob, cell * 0.8F, cell * 0.8F, 0, 0, side, side, -1);
            }
         }
      }
   }

   private static void liquid(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
      PreviewTextures.Lookup water = PreviewTextures.first(pack, true, "assets/minecraft/textures/block/water_still.png");
      PreviewTextures.Lookup lava = PreviewTextures.first(pack, true, "assets/minecraft/textures/block/lava_still.png");
      if (!water.loading() && !lava.loading()) {
         if (!water.ready() && !lava.ready()) {
            missing(ctx, x, y, w, h);
         } else {
            float s = Math.min(w / 2.0F, (float)h) * 0.78F;
            float gap = s * 0.08F;
            float ox = x + (w - 2.0F * s - gap) / 2.0F;
            float oy = y + (h - s) / 2.0F;
            PreviewTextures.Lookup[] both = new PreviewTextures.Lookup[]{water, lava};

            for (int i = 0; i < 2; i++) {
               if (both[i].ready()) {
                  PreviewTextures.Tex t = both[i].tex();
                  int v = frame(t, time, 8.0F) * t.width();
                  blit(ctx, t, ox + i * (s + gap), oy, s, s, 0, v, t.width(), t.width(), i == 0 ? -12618012 : -1);
               }
            }
         }
      } else {
         loading(ctx, x, y, w, h, time);
      }
   }

   private static void crystal(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time, float hover) {
      PreviewTextures.Lookup entity = PreviewTextures.get(pack, "assets/minecraft/textures/entity/end_crystal/end_crystal.png");
      if (entity.loading()) {
         loading(ctx, x, y, w, h, time);
      } else if (!entity.ready()) {
         item(ctx, pack, "end_crystal", x, y, w, h, time, hover);
      } else {
         float scale = Math.min(w, h) * 0.95F;
         model(ctx, ModelPreviewState.Kind.CRYSTAL, entity.tex().id(), null, null, -1, time, hover, x, y, w, h, scale);
         hotbarSlot(ctx, pack, "end_crystal", x, y, w, h);
      }
   }

   public static void crystalTexture(GuiGraphics ctx, Identifier tex, int x, int y, int w, int h, float time, float hover) {
      model(ctx, ModelPreviewState.Kind.CRYSTAL, tex, null, null, -1, time, hover, x, y, w, h, Math.min(w, h) * 0.95F);
   }

   private static void hotbarSlot(GuiGraphics ctx, String pack, String itemId, int x, int y, int w, int h) {
      PreviewTextures.Lookup icon = PreviewTextures.itemIcon(pack, itemId);
      if (icon.ready()) {
         int s = 18;
         int sx = x + w - s - 2;
         int sy = y + h - s - 2;
         ctx.fill(sx, sy, sx + s, sy + s, -1073741824);
         Theme.outline(ctx, sx, sy, sx + s, sy + s, -7631979);
         PreviewTextures.Tex t = icon.tex();
         blit(ctx, t, sx + 1, sy + 1, 16.0F, 16.0F, 0, 0, t.width(), t.width(), -1);
      }
   }

   private static void anchor(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time, float hover) {
      PreviewTextures.Lookup top = PreviewTextures.first(
         pack, true, "assets/minecraft/textures/block/respawn_anchor_top.png", "assets/minecraft/textures/block/respawn_anchor_top_off.png"
      );
      PreviewTextures.Lookup side = PreviewTextures.first(pack, true, "assets/minecraft/textures/block/respawn_anchor_side4.png");
      if (top.loading() || side.loading()) {
         loading(ctx, x, y, w, h, time);
      } else if (top.ready() && side.ready()) {
         isoBlock(ctx, top.tex(), side.tex(), x, y, w, h, time, hover);
      } else {
         missing(ctx, x, y, w, h);
      }
   }

   private static void block(GuiGraphics ctx, String pack, String blockId, int x, int y, int w, int h, float time, float hover) {
      PreviewTextures.Lookup top = PreviewTextures.blockFace(pack, blockId, "top");
      PreviewTextures.Lookup side = PreviewTextures.blockFace(pack, blockId, "side");
      if (top.loading() || side.loading()) {
         loading(ctx, x, y, w, h, time);
      } else if (top.ready() && side.ready()) {
         isoBlock(ctx, top.tex(), side.tex(), x, y, w, h, time, hover);
      } else {
         missing(ctx, x, y, w, h);
      }
   }

   private static void crosshair(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
      PreviewTextures.Lookup l = PreviewTextures.crosshair(pack, "assets/minecraft/textures/gui/sprites/hud/crosshair.png");
      if (l.loading()) {
         loading(ctx, x, y, w, h, time);
      } else {
         int horizon = y + h * 3 / 5;
         ctx.fillGradient(x, y, x + w, horizon, -12623985, -9333822);
         ctx.fillGradient(x, horizon, x + w, y + h, -11831757, -13676769);
         if (!l.ready()) {
            missing(ctx, x, y, w, h);
         } else {
            PreviewTextures.Tex t = l.tex();
            float s = Math.max(15.0F, Math.round(Math.min(w, h) * 0.6F / 15.0F) * 15.0F);
            float cx = x + w / 2.0F;
            float cy = y + h / 2.0F;
            blit(ctx, t, cx - s / 2.0F + 1.0F, cy - s / 2.0F + 1.0F, s, s, 0, 0, t.width(), t.height(), -1879048192);
            blit(ctx, t, cx - s / 2.0F, cy - s / 2.0F, s, s, 0, 0, t.width(), t.height(), -1);
         }
      }
   }

   private static void gui(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
      PreviewTextures.Lookup normal = PreviewTextures.first(pack, true, "assets/minecraft/textures/gui/sprites/widget/button.png");
      PreviewTextures.Lookup hover = PreviewTextures.first(pack, true, "assets/minecraft/textures/gui/sprites/widget/button_highlighted.png");
      if (!normal.loading() && !hover.loading()) {
         hudScene(ctx, x, y, w, h);
         ctx.fill(x, y, x + w, y + h, -1877995498);
         if (!normal.ready()) {
            missing(ctx, x, y, w, h);
         } else {
            float k = Math.max(0.5F, Math.min(1.0F, h / 64.0F));
            int bh = Math.round(20.0F * k);
            int bw = w - 8;
            int bx = x + 4;
            int gap = Math.max(3, Math.round(4.0F * k));
            int top = y + (h - 2 * bh - gap) / 2;
            String[] labels = new String[]{Lang.t("Back to Game", "Zurück zum Spiel"), Lang.t("Options...", "Optionen...")};

            for (int i = 0; i < 2; i++) {
               PreviewTextures.Tex t = (i == 1 && hover.ready() ? hover : normal).tex();
               int by = top + i * (bh + gap);
               nineSlice(ctx, t, bx, by, bw, bh, k);
               Font tr = Minecraft.getInstance().font;
               float ts = Math.min(k, (float)(bw - 6) / Math.max(1, tr.width(labels[i])));
               Theme.smallText(ctx, tr, labels[i], bx + (bw - tr.width(labels[i]) * ts) / 2.0F, by + (bh - 8.0F * ts) / 2.0F + 0.5F, -1, ts, true);
            }
         }
      } else {
         loading(ctx, x, y, w, h, time);
      }
   }

   private static void nineSlice(GuiGraphics ctx, PreviewTextures.Tex t, int x, int y, int w, int h, float k) {
      int sx = Math.max(1, t.width() / 200);
      int sy = Math.max(1, t.height() / 20);
      float b = 3.0F * k;
      int[] us = new int[]{0, 3 * sx, 197 * sx};
      int[] uw = new int[]{3 * sx, 194 * sx, 3 * sx};
      int[] vs = new int[]{0, 3 * sy, 17 * sy};
      int[] vh = new int[]{3 * sy, 14 * sy, 3 * sy};
      float[] xs = new float[]{x, x + b, x + w - b};
      float[] ws = new float[]{b, w - 2.0F * b, b};
      float[] ys = new float[]{y, y + b, y + h - b};
      float[] hs = new float[]{b, h - 2.0F * b, b};

      for (int r = 0; r < 3; r++) {
         for (int c = 0; c < 3; c++) {
            if (!(ws[c] <= 0.0F) && !(hs[r] <= 0.0F)) {
               blit(ctx, t, xs[c], ys[r], ws[c], hs[r], us[c], vs[r], uw[c], vh[r], -1);
            }
         }
      }
   }

   private static void hudScene(GuiGraphics ctx, int x, int y, int w, int h) {
      int horizon = y + h * 3 / 5;
      ctx.fillGradient(x, y, x + w, horizon, -12623985, -9333822);
      ctx.fillGradient(x, horizon, x + w, y + h, -11831757, -13676769);
   }

   private static void hotbar(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
      PreviewTextures.Lookup bar = PreviewTextures.first(pack, true, "assets/minecraft/textures/gui/sprites/hud/hotbar.png");
      PreviewTextures.Lookup sel = PreviewTextures.first(pack, true, "assets/minecraft/textures/gui/sprites/hud/hotbar_selection.png");
      if (!bar.loading() && !sel.loading()) {
         hudScene(ctx, x, y, w, h);
         if (!bar.ready()) {
            missing(ctx, x, y, w, h);
         } else {
            int slots = 4;
            int cut = 1 + 20 * slots + 1;
            float k = (float)(w - 10) / (cut + 1);
            float bw = cut * k;
            float bh = 22.0F * k;
            float bx = x + (w - bw - k) / 2.0F;
            float by = y + (h - bh) / 2.0F + 2.0F;
            PreviewTextures.Tex t = bar.tex();
            float px = t.width() / 182.0F;
            blit(ctx, t, bx, by, bw, bh, 0, 0, Math.round(cut * px), t.height(), -1);
            blit(ctx, t, bx + bw, by, k, bh, Math.round(181.0F * px), 0, Math.max(1, Math.round(px)), t.height(), -1);
            Item[] items = new Item[]{Items.NETHERITE_SWORD, Items.END_CRYSTAL, Items.TOTEM_OF_UNDYING, Items.ENDER_PEARL};
            Matrix3x2fStack m = ctx.pose();

            for (int i = 0; i < items.length; i++) {
               m.pushMatrix();
               m.translate(bx + (3 + 20 * i) * k, by + 3.0F * k);
               m.scale(k, k);
               ItemIcons.draw(ctx, items[i], 0, 0);
               m.popMatrix();
            }

            if (sel.ready()) {
               PreviewTextures.Tex s = sel.tex();
               float sw = 24.0F * k;
               float sh = s.height() * 24.0F / s.width() * k;
               blit(ctx, s, bx - k, by - k, sw, sh, 0, 0, s.width(), s.height(), -1);
            }
         }
      } else {
         loading(ctx, x, y, w, h, time);
      }
   }

   private static void hearts(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
      PreviewTextures.Lookup full = PreviewTextures.first(pack, true, "assets/minecraft/textures/gui/sprites/hud/heart/full.png");
      PreviewTextures.Lookup half = PreviewTextures.first(pack, true, "assets/minecraft/textures/gui/sprites/hud/heart/half.png");
      PreviewTextures.Lookup cont = PreviewTextures.first(pack, true, "assets/minecraft/textures/gui/sprites/hud/heart/container.png");
      if (!full.loading() && !half.loading() && !cont.loading()) {
         hudScene(ctx, x, y, w, h);
         if (full.ready() && cont.ready()) {
            float cell = Math.min((w - 8) / 5.0F, h * 0.36F);
            float size = cell * 9.0F / 8.0F;
            float sx = x + (w - cell * 4.0F - size) / 2.0F;
            float sy = y + (h - size) / 2.0F;
            float wobble = (float)Math.sin(time * 6.0F) * cell * 0.04F;

            for (int i = 0; i < 5; i++) {
               float hx = sx + i * cell;
               float hy = sy + (i % 2 == 0 ? wobble : -wobble);
               PreviewTextures.Tex c = cont.tex();
               blit(ctx, c, hx, hy, size, size, 0, 0, c.width(), c.height(), -1);
               PreviewTextures.Lookup fill = i < 3 ? full : (i == 3 ? half : null);
               if (fill != null && fill.ready()) {
                  PreviewTextures.Tex f = fill.tex();
                  blit(ctx, f, hx, hy, size, size, 0, 0, f.width(), f.height(), -1);
               }
            }
         } else {
            missing(ctx, x, y, w, h);
         }
      } else {
         loading(ctx, x, y, w, h, time);
      }
   }

   private static void hunger(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
      String hud = "assets/minecraft/textures/gui/sprites/hud/";
      PreviewTextures.Lookup full = PreviewTextures.first(pack, true, hud + "food_full.png");
      PreviewTextures.Lookup half = PreviewTextures.first(pack, true, hud + "food_half.png");
      PreviewTextures.Lookup empty = PreviewTextures.first(pack, true, hud + "food_empty.png");
      if (!full.loading() && !half.loading() && !empty.loading()) {
         hudScene(ctx, x, y, w, h);
         if (full.ready() && empty.ready()) {
            float cell = Math.min((w - 8) / 5.0F, h * 0.36F);
            float size = cell * 9.0F / 8.0F;
            float sx = x + (w - cell * 4.0F - size) / 2.0F;
            float sy = y + (h - size) / 2.0F;

            for (int i = 0; i < 5; i++) {
               float hx = sx + i * cell;
               PreviewTextures.Tex e = empty.tex();
               blit(ctx, e, hx, sy, size, size, 0, 0, e.width(), e.height(), -1);
               PreviewTextures.Lookup fill = i >= 2 ? full : (i == 1 ? half : null);
               if (fill != null && fill.ready()) {
                  PreviewTextures.Tex f = fill.tex();
                  blit(ctx, f, hx, sy, size, size, 0, 0, f.width(), f.height(), -1);
               }
            }
         } else {
            missing(ctx, x, y, w, h);
         }
      } else {
         loading(ctx, x, y, w, h, time);
      }
   }

   private static void katana(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
      PreviewTextures.Lookup handle = PreviewTextures.get(pack, "assets/astrax/textures/item/katana_handle.png");
      PreviewTextures.Lookup blade = PreviewTextures.get(pack, "assets/astrax/textures/item/katana_blade.png");
      if (handle.loading() || blade.loading()) {
         loading(ctx, x, y, w, h, time);
      } else if (handle.ready() && blade.ready()) {
         float s = Math.min(w, h) * 0.8F;
         float bob = (float)Math.sin(time * 2.0F) * 1.5F;
         PreviewTextures.Tex a = handle.tex();
         PreviewTextures.Tex b = blade.tex();
         blitRotated(ctx, a, 0, 0, a.width(), a.width(), x + w / 2.0F, y + h / 2.0F + bob, s, s, 0.0F, -1);
         blitRotated(ctx, b, 0, 0, b.width(), b.width(), x + w / 2.0F, y + h / 2.0F + bob, s, s, 0.0F, KatanaTint.color());
      } else {
         missing(ctx, x, y, w, h);
      }
   }

   private static void blockBreak(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
      PreviewTextures.Lookup stone = PreviewTextures.get(null, "assets/minecraft/textures/block/stone.png");
      PreviewTextures.Lookup[] stages = new PreviewTextures.Lookup[10];
      boolean loading = stone.loading();
      boolean flat = ModConfig.get().breakColorOn;

      for (int i = 0; i < 10; i++) {
         String path = "assets/minecraft/textures/block/destroy_stage_" + i + ".png";
         stages[i] = flat ? PreviewTextures.flatMask(pack, path) : PreviewTextures.first(pack, true, path);
         loading |= stages[i].loading();
      }

      if (loading) {
         loading(ctx, x, y, w, h, time);
      } else {
         PreviewTextures.Lookup crack = stages[(int)(time * 3.0F) % 10];
         if (stone.ready() && crack.ready()) {
            float s = Math.min(w, h) * 0.72F;
            float bx = x + (w - s) / 2.0F;
            float by = y + (h - s) / 2.0F;
            PreviewTextures.Tex st = stone.tex();
            PreviewTextures.Tex ct = crack.tex();
            blit(ctx, st, bx, by, s, s, 0, 0, st.width(), st.width(), -1);
            blit(ctx, ct, bx, by, s, s, 0, 0, ct.width(), ct.width(), BreakColor.previewColor());
         } else {
            missing(ctx, x, y, w, h);
         }
      }
   }

   private static void snow(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
      PreviewTextures.Lookup l = PreviewTextures.first(pack, true, "assets/minecraft/textures/block/snow.png");
      if (l.loading()) {
         loading(ctx, x, y, w, h, time);
      } else if (!l.ready()) {
         missing(ctx, x, y, w, h);
      } else {
         isoBlock(ctx, l.tex(), l.tex(), x, y, w, h, time, 0.0F, SnowColor.previewColor());
      }
   }

   private static void cobweb(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
      PreviewTextures.Lookup l = PreviewTextures.itemIcon(pack, "cobweb");
      if (l.loading()) {
         loading(ctx, x, y, w, h, time);
      } else if (!l.ready()) {
         missing(ctx, x, y, w, h);
      } else {
         PreviewTextures.Tex t = l.tex();
         float s = Math.min(w, h) * 0.72F;
         blitRotated(ctx, t, 0, 0, t.width(), t.width(), x + w / 2.0F, y + h / 2.0F, s, s, 0.0F, -1);
      }
   }

   private static void grassBlock(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
      if (pack != null) {
         PreviewTextures.Lookup snowSide = PreviewTextures.get(pack, "assets/minecraft/textures/block/grass_block_snow.png");
         PreviewTextures.Lookup ownSide = PreviewTextures.get(pack, "assets/minecraft/textures/block/grass_block_side.png");
         PreviewTextures.Lookup ownTop = PreviewTextures.get(pack, "assets/minecraft/textures/block/grass_block_top.png");
         PreviewTextures.Lookup ownOverlay = PreviewTextures.get(pack, "assets/minecraft/textures/block/grass_block_side_overlay.png");
         if (snowSide.loading() || ownSide.loading() || ownTop.loading() || ownOverlay.loading()) {
            loading(ctx, x, y, w, h, time);
            return;
         }

         if (snowSide.ready() && !ownSide.ready() && !ownTop.ready() && !ownOverlay.ready()) {
            PreviewTextures.Lookup snow = PreviewTextures.first(pack, true, "assets/minecraft/textures/block/snow.png");
            if (snow.loading()) {
               loading(ctx, x, y, w, h, time);
               return;
            }

            if (snow.ready()) {
               isoBlock(ctx, snow.tex(), snowSide.tex(), x, y, w, h, time, 0.0F);
               return;
            }
         }
      }

      PreviewTextures.Lookup top = PreviewTextures.first(pack, true, "assets/minecraft/textures/block/grass_block_top.png");
      PreviewTextures.Lookup side = PreviewTextures.first(pack, true, "assets/minecraft/textures/block/grass_block_side.png");
      PreviewTextures.Lookup overlay = PreviewTextures.first(pack, true, "assets/minecraft/textures/block/grass_block_side_overlay.png");
      if (top.loading() || side.loading() || overlay.loading()) {
         loading(ctx, x, y, w, h, time);
      } else if (top.ready() && side.ready()) {
         float size = Math.min(w * 0.62F, h * 0.8F / 1.06F);
         float topH = size * 0.5F;
         float sideH = size * 0.56F;
         float cx = x + w / 2.0F;
         float y0 = y + (h - topH - sideH) / 2.0F;
         float lx = cx - size / 2.0F;
         float rx = cx + size / 2.0F;
         float my = y0 + topH / 2.0F;
         float by = y0 + topH;
         PreviewTextures.Tex s = side.tex();
         PreviewTextures.Tex t = top.tex();
         int sw = s.width();
         int tw = t.width();
         blitAffine(ctx, s, 0, 0, sw, sw, lx, my, cx - lx, by - my, 0.0F, sideH, -2960686);
         blitAffine(ctx, s, 0, 0, sw, sw, cx, by, rx - cx, my - by, 0.0F, sideH, -6513508);
         if (overlay.ready()) {
            PreviewTextures.Tex o = overlay.tex();
            int ow = o.width();
            int green = GrassColor.previewColor(-7226023);
            blitAffine(ctx, o, 0, 0, ow, ow, lx, my, cx - lx, by - my, 0.0F, sideH, multiply(green, -2960686));
            blitAffine(ctx, o, 0, 0, ow, ow, cx, by, rx - cx, my - by, 0.0F, sideH, multiply(green, -6513508));
         }

         blitAffine(ctx, t, 0, 0, tw, tw, lx, my, cx - lx, y0 - my, cx - lx, by - my, GrassColor.previewColor(-7226023));
      } else {
         missing(ctx, x, y, w, h);
      }
   }

   private static int multiply(int a, int b) {
      int r = (a >> 16 & 0xFF) * (b >> 16 & 0xFF) / 255;
      int g = (a >> 8 & 0xFF) * (b >> 8 & 0xFF) / 255;
      int bl = (a & 0xFF) * (b & 0xFF) / 255;
      return 0xFF000000 | r << 16 | g << 8 | bl;
   }

   private static void isoBlock(GuiGraphics ctx, PreviewTextures.Tex top, PreviewTextures.Tex side, int x, int y, int w, int h, float time, float hover) {
      isoBlock(ctx, top, side, x, y, w, h, time, hover, -1);
   }

   private static void isoBlock(GuiGraphics ctx, PreviewTextures.Tex top, PreviewTextures.Tex side, int x, int y, int w, int h, float time, float hover, int tint) {
      float size = Math.min(w * 0.62F, h * 0.8F / 1.06F);
      float topH = size * 0.5F;
      float sideH = size * 0.56F;
      float cx = x + w / 2.0F;
      float y0 = y + (h - topH - sideH) / 2.0F;
      float lx = cx - size / 2.0F;
      float rx = cx + size / 2.0F;
      float my = y0 + topH / 2.0F;
      float by = y0 + topH;
      int sf = frame(side, time, 6.0F);
      int tf = frame(top, time, 8.0F);
      int sw = side.width();
      int tw = top.width();
      blitAffine(ctx, side, 0, sf * sw, sw, sw, lx, my, cx - lx, by - my, 0.0F, sideH, multiply(tint, -2960686));
      blitAffine(ctx, side, 0, sf * sw, sw, sw, cx, by, rx - cx, my - by, 0.0F, sideH, multiply(tint, -6513508));
      blitAffine(ctx, top, 0, tf * tw, tw, tw, lx, my, cx - lx, y0 - my, cx - lx, by - my, tint);
   }

   private static void item(GuiGraphics ctx, String pack, String itemId, int x, int y, int w, int h, float time, float hover) {
      PreviewTextures.Lookup l = PreviewTextures.itemIcon(pack, itemId);
      if (l.loading()) {
         loading(ctx, x, y, w, h, time);
      } else if (!l.ready()) {
         missing(ctx, x, y, w, h);
      } else {
         PreviewTextures.Tex t = l.tex();
         float s = Math.min(w, h) * 0.72F;
         float bob = (float)Math.sin(time * 2.0F) * 1.5F;
         float tilt = (float)Math.sin(time * 2.6F) * 0.12F * hover;
         int v = frame(t, time, 10.0F) * t.width();
         blitRotated(ctx, t, 0, v, t.width(), t.width(), x + w / 2.0F, y + h / 2.0F + bob, s, s, tilt, -1);
      }
   }

   private static void tool(GuiGraphics ctx, String pack, String kind, int x, int y, int w, int h, float time, float hover) {
      pair(ctx, pack, "netherite_" + kind, "diamond_" + kind, x, y, w, h, time, hover);
   }

   private static void pair(GuiGraphics ctx, String pack, String front, String back, int x, int y, int w, int h, float time, float hover) {
      PreviewTextures.Lookup a = PreviewTextures.itemIcon(pack, front);
      PreviewTextures.Lookup b = PreviewTextures.itemIcon(pack, back);
      if (a.loading() || b.loading()) {
         loading(ctx, x, y, w, h, time);
      } else if (!a.ready() && !b.ready()) {
         missing(ctx, x, y, w, h);
      } else {
         float wiggle = (float)Math.sin(time * 3.0F) * 0.12F * hover;
         float cx = x + w / 2.0F;
         float cy = y + h / 2.0F;
         float s = Math.min(w * 0.56F, h * 0.8F);
         if (b.ready()) {
            PreviewTextures.Tex d = b.tex();
            blitRotated(ctx, d, 0, 0, d.width(), d.width(), cx - s * 0.26F, cy - s * 0.06F, s * 0.86F, s * 0.86F, -wiggle, -3618616);
         }

         if (a.ready()) {
            PreviewTextures.Tex n = a.tex();
            blitRotated(ctx, n, 0, 0, n.width(), n.width(), cx + s * 0.22F, cy + s * 0.06F, s, s, wiggle, -1);
         }
      }
   }

   private static void elytra(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time, float hover) {
      PreviewTextures.Lookup l = PreviewTextures.elytraWing(pack);
      if (l.loading()) {
         loading(ctx, x, y, w, h, time);
      } else if (!l.ready()) {
         item(ctx, pack, "elytra", x, y, w, h, time, hover);
      } else {
         PreviewTextures.Tex t = l.tex();
         float wingH = Math.min(h * 0.72F, w * 0.8F);
         float wingW = wingH * 0.5F;
         float flap = 0.16F + (float)Math.sin(time * (2.0F + 6.0F * hover)) * (0.03F + 0.07F * hover);
         float cx = x + w / 2.0F;
         float cy = y + h / 2.0F;
         blitRotated(ctx, t, 0, 0, t.width(), t.height(), cx - wingW * 0.52F, cy, -wingW, wingH, flap, -1);
         blitRotated(ctx, t, 0, 0, t.width(), t.height(), cx + wingW * 0.52F, cy, wingW, wingH, -flap, -1);
      }
   }

   private static void font(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
      PreviewTextures.Lookup l = PreviewTextures.font(pack);
      if (l.loading()) {
         loading(ctx, x, y, w, h, time);
      } else {
         int[] widths = PreviewTextures.glyphWidths(pack);
         if (l.ready() && widths != null) {
            fontText(ctx, l.tex(), widths, x, y, w, h, -1, -12632257);
         } else if (pack == null) {
            missing(ctx, x, y, w, h);
         } else {
            PreviewTextures.Lookup v = PreviewTextures.font(null);
            int[] vw = PreviewTextures.glyphWidths(null);
            if (v.loading()) {
               loading(ctx, x, y, w, h, time);
            } else if (v.ready() && vw != null) {
               fontText(ctx, v.tex(), vw, x, y, w, h - 8, -9539976, -14277076);
               Font tr = Minecraft.getInstance().font;
               String tag = Lang.t("symbols only", "nur Symbole");
               float sc = 0.6F;
               Theme.smallText(ctx, tr, tag, x + (w - tr.width(tag) * sc) / 2.0F, y + h - 8, -6511697, sc, true);
            } else {
               missing(ctx, x, y, w, h);
            }
         }
      }
   }

   private static void fontText(GuiGraphics ctx, PreviewTextures.Tex t, int[] widths, int x, int y, int w, int h, int color, int shadowColor) {
      int cell = Math.max(1, t.width() / 16);
      String[] lines = new String[]{"Abc", "123!"};
      float gap = cell / 8.0F;
      float widest = 0.0F;

      for (String line : lines) {
         float lw = 0.0F;

         for (char ch : line.toCharArray()) {
            lw += widths[ch & 255] + gap;
         }

         widest = Math.max(widest, lw);
      }

      float s = Math.min(w * 0.82F / widest, h * 0.8F / (cell * 2.2F));
      float lineH = cell * s * 1.15F;
      float y0 = y + (h - lineH * 2.0F + cell * s * 0.15F) / 2.0F;
      float shadow = gap * s;

      for (int i = 0; i < lines.length; i++) {
         float lw = 0.0F;

         for (char ch : lines[i].toCharArray()) {
            lw += widths[ch & 255] + gap;
         }

         float cx = x + (w - lw * s) / 2.0F;
         float cy = y0 + i * lineH;

         for (char ch : lines[i].toCharArray()) {
            int code = ch & 255;
            int gw = Math.max(1, widths[code]);
            int u = code % 16 * cell;
            int v = code / 16 * cell;
            blit(ctx, t, cx + shadow, cy + shadow, gw * s, cell * s, u, v, gw, cell, shadowColor);
            blit(ctx, t, cx, cy, gw * s, cell * s, u, v, gw, cell, color);
            cx += (widths[code] + gap) * s;
         }
      }
   }

   private static void fire(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
      PreviewTextures.Lookup fire0 = PreviewTextures.first(
         pack, false, "assets/minecraft/textures/block/fire_0.png", "assets/minecraft/textures/block/fire_1.png"
      );
      PreviewTextures.Lookup fire1 = PreviewTextures.first(
         pack, false, "assets/minecraft/textures/block/fire_1.png", "assets/minecraft/textures/block/fire_0.png"
      );
      PreviewTextures.Lookup rack = PreviewTextures.get(null, "assets/minecraft/textures/block/netherrack.png");
      if (fire0.loading() || fire1.loading() || rack.loading()) {
         loading(ctx, x, y, w, h, time);
      } else if (fire0.ready() && rack.ready()) {
         float size = Math.min(w * 0.6F, h * 0.94F / 1.72F);
         float topH = size * 0.5F;
         float sideH = size * 0.56F;
         float fireH = sideH * 1.15F;
         float cx = x + w / 2.0F;
         float y0 = y + (h - fireH - topH - sideH) / 2.0F + fireH;
         float lx = cx - size / 2.0F;
         float rx = cx + size / 2.0F;
         float my = y0 + topH / 2.0F;
         float by = y0 + topH;
         PreviewTextures.Tex r = rack.tex();
         int rs = r.width();
         blitAffine(ctx, r, 0, 0, rs, rs, lx, my, cx - lx, by - my, 0.0F, sideH, -3618616);
         blitAffine(ctx, r, 0, 0, rs, rs, cx, by, rx - cx, my - by, 0.0F, sideH, -6908266);
         blitAffine(ctx, r, 0, 0, rs, rs, lx, my, cx - lx, y0 - my, cx - lx, by - my, -1);
         PreviewTextures.Tex a = fire0.tex();
         PreviewTextures.Tex b = fire1.ready() ? fire1.tex() : a;
         flame(ctx, a, time, lx, my, cx, y0, fireH, -4934476);
         flame(ctx, b, time + 0.37F, cx, y0, rx, my, fireH, -4934476);
         flame(ctx, b, time + 0.71F, lx, my, cx, by, fireH, -1);
         flame(ctx, a, time + 0.19F, cx, by, rx, my, fireH, -1);
      } else {
         missing(ctx, x, y, w, h);
      }
   }

   private static void flame(GuiGraphics ctx, PreviewTextures.Tex t, float time, float x1, float y1, float x2, float y2, float height, int color) {
      int v = frame(t, time, 18.0F) * t.width();
      blitAffine(ctx, t, 0, v, t.width(), t.width(), x1, y1 - height, x2 - x1, y2 - y1, 0.0F, height, color);
   }

   private static final Map<String, String[]> ARMOR_PATHS = new java.util.HashMap<>();
   private static final Map<String, Identifier[]> VANILLA_ARMOR = new java.util.HashMap<>();

   /** The pack paths of a material's armour sheets {body, leggings}, made once (not every frame). */
   private static String[] armorPaths(String m) {
      return ARMOR_PATHS.computeIfAbsent(m, k -> new String[]{
         "assets/minecraft/textures/entity/equipment/humanoid/" + k + ".png", "assets/minecraft/textures/entity/equipment/humanoid_leggings/" + k + ".png"});
   }

   /** Minecraft's own armour sheets of a material {body, leggings}; no leggings for turtle. */
   private static Identifier[] vanillaArmor(String m) {
      return VANILLA_ARMOR.computeIfAbsent(m, k -> new Identifier[]{
         Identifier.withDefaultNamespace("textures/entity/equipment/humanoid/" + k + ".png"),
         k.startsWith("turtle") ? null : Identifier.withDefaultNamespace("textures/entity/equipment/humanoid_leggings/" + k + ".png")});
   }

   private static void armor(GuiGraphics ctx, String pack, String[] materials, int x, int y, int w, int h, float time, float hover) {
      String[] var9 = materials;
      int var10 = materials.length;
      int var11 = 0;

      while (var11 < var10) {
         String m = var9[var11];
         String[] paths = armorPaths(m);
         PreviewTextures.Lookup body = PreviewTextures.get(pack, paths[0]);
         PreviewTextures.Lookup legs = PreviewTextures.get(pack, paths[1]);
         if (!body.loading() && !legs.loading()) {
            if (!body.ready() && !legs.ready()) {
               var11++;
               continue;
            }

            int tint = "leather".equals(m) ? -6264769 : -1;
            float scale = Math.min(h * 0.96F / 2.0F, w * 0.9F);
            model(
               ctx,
               ModelPreviewState.Kind.ARMOR,
               // only one sheet in the style: the other pieces are Minecraft's own (before, the bare skin showed)
               body.ready() ? body.tex().id() : vanillaArmor(m)[0],
               legs.ready() ? legs.tex().id() : vanillaArmor(m)[1],
               DefaultPlayerSkin.getDefaultTexture(),
               tint,
               time,
               hover,
               x,
               y,
               w,
               h,
               scale
            );
            return;
         }

         loading(ctx, x, y, w, h, time);
         return;
      }

      missing(ctx, x, y, w, h);
   }

   private static void modelItem(GuiGraphics ctx, String pack, String model, int x, int y, int w, int h, float time, float hover) {
      PreviewTextures.Lookup l = PreviewTextures.modelIcon(pack, model);
      if (l.loading()) {
         loading(ctx, x, y, w, h, time);
      } else if (!l.ready()) {
         missing(ctx, x, y, w, h);
      } else {
         PreviewTextures.Tex t = l.tex();
         float s = Math.min(w, h) * 0.72F;
         float bob = (float)Math.sin(time * 2.0F) * 1.5F;
         float tilt = (float)Math.sin(time * 2.6F) * 0.12F * hover;
         blitRotated(ctx, t, 0, 0, t.width(), t.width(), x + w / 2.0F, y + h / 2.0F + bob, s, s, tilt, -1);
      }
   }

   private static void glint(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time, float hover) {
      Identifier texture;
      if (GlintColor.value(pack) != null) {
         texture = GlintColor.preview(pack);
         if (texture == null) {
            loading(ctx, x, y, w, h, time);
            return;
         }
      } else {
         PreviewTextures.Lookup l = PreviewTextures.get(pack, "assets/minecraft/textures/misc/enchanted_glint_armor.png");
         if (l.loading()) {
            loading(ctx, x, y, w, h, time);
            return;
         }

         if (!l.ready()) {
            missing(ctx, x, y, w, h);
            return;
         }

         texture = l.tex().id();
      }

      float scale = Math.min(h * 0.96F / 2.0F, w * 0.9F);
      model(ctx, ModelPreviewState.Kind.GLINT, texture, null, DefaultPlayerSkin.getDefaultTexture(), -1, time, hover, x, y, w, h, scale);
   }

   private static void inventory(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
      PreviewTextures.Lookup inv = PreviewTextures.get(pack, "assets/minecraft/textures/gui/container/inventory.png");
      PreviewTextures.Lookup chest = PreviewTextures.get(pack, "assets/minecraft/textures/gui/container/generic_54.png");
      if (!inv.loading() && !chest.loading()) {
         PreviewTextures.Tex t;
         int rw;
         int rh;
         if (inv.ready()) {
            t = inv.tex();
            rw = 176;
            rh = 166;
         } else {
            if (!chest.ready()) {
               hudScene(ctx, x, y, w, h);
               ctx.fill(x, y, x + w, y + h, -1609560044);
               Font tr = Minecraft.getInstance().font;
               String msg = Lang.t("details only", "nur Details");
               float sc = 0.75F;
               Theme.smallText(ctx, tr, msg, x + (w - tr.width(msg) * sc) / 2.0F, y + h / 2.0F - 3.0F, -6511697, sc, false);
               return;
            }

            t = chest.tex();
            rw = 176;
            rh = 222;
         }

         hudScene(ctx, x, y, w, h);
         ctx.fill(x, y, x + w, y + h, -1609560044);
         float k = t.width() / 256.0F;
         float s = Math.min((float)(w - 4) / rw, (float)(h - 4) / rh);
         float dw = rw * s;
         float dh = rh * s;
         float gx = x + (w - dw) / 2.0F;
         float gy = y + (h - dh) / 2.0F;
         blit(ctx, t, gx, gy, dw, dh, 0, 0, Math.round(rw * k), Math.round(rh * k), -1);
         boolean chestGui = rh == 222;
         Item[] hotbar = new Item[]{
            Items.NETHERITE_SWORD, Items.END_CRYSTAL, Items.OBSIDIAN, Items.TOTEM_OF_UNDYING, Items.ENDER_PEARL, Items.GOLDEN_APPLE
         };
         int hotbarY = chestGui ? 198 : 142;

         for (int i = 0; i < hotbar.length; i++) {
            slotItem(ctx, hotbar[i], gx, gy, s, 8 + 18 * i, hotbarY);
         }

         if (!chestGui) {
            Item[] armor = new Item[]{Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};

            for (int i = 0; i < armor.length; i++) {
               slotItem(ctx, armor[i], gx, gy, s, 8, 8 + 18 * i);
            }

            slotItem(ctx, Items.TOTEM_OF_UNDYING, gx, gy, s, 77, 62);
         }
      } else {
         loading(ctx, x, y, w, h, time);
      }
   }

   private static void slotItem(GuiGraphics ctx, Item item, float gx, float gy, float s, int sx, int sy) {
      Matrix3x2fStack m = ctx.pose();
      m.pushMatrix();
      m.translate(gx + sx * s, gy + sy * s);
      m.scale(s, s);
      ItemIcons.draw(ctx, item, 0, 0);
      m.popMatrix();
   }

   public static void hitPreview(GuiGraphics ctx, int x, int y, int w, int h) {
      float time = (float)Util.getMillis() / 1000.0F;
      float scale = Math.min(h * 0.92F / 2.0F, w * 0.9F);
      model(ctx, ModelPreviewState.Kind.HIT, null, null, DefaultPlayerSkin.getDefaultTexture(), -1, time, 0.0F, x, y, w, h, scale);
   }

   /** A player with your skin for the kill / death / mace previews (see ModelPreviewRenderer.renderVictim). */
   public static void victimPreview(GuiGraphics ctx, int x, int y, int w, int h, float loopTime, float yaw, String what) {
      Identifier skin = DefaultPlayerSkin.getDefaultTexture();
      int slim = 0;
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         PlayerSkin s = player.getSkin();
         skin = s.body().texturePath();
         slim = s.model() == PlayerModelType.SLIM ? 1 : 0;
      }

      model(ctx, ModelPreviewState.Kind.HIT, null, null, skin, slim, loopTime, yaw, x, y, w, h, Math.min(h / 2.2F, w * 0.9F), what);
   }

   public static void cosmeticPreview(GuiGraphics ctx, int x, int y, int w, int h, String ids, float yaw) {
      float time = (float)Util.getMillis() / 1000.0F;
      Identifier skin = DefaultPlayerSkin.getDefaultTexture();
      int slim = 0;
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         PlayerSkin s = player.getSkin();
         skin = s.body().texturePath();
         slim = s.model() == PlayerModelType.SLIM ? 1 : 0;
      }

      float scale = ids.startsWith("!")
         ? Math.min(h * 0.85F / 1.25F, w * 0.62F)
         : (ids.startsWith("^") ? Math.min(h * 0.92F / 2.9F, w * 0.7F) : Math.min(h * 0.92F / 2.6F, w * 0.7F));
      for (String id : ids.split(",")) {
         String clean = id.startsWith("^") || id.startsWith("!") ? id.substring(1) : id;
         Cosmetics.Def def = Cosmetics.byId(clean);
         if (def != null && def.wings() && !ids.startsWith("!")) {
            // wings are wide: keep both tips on the card (a close-up fits itself to the card)
            scale = Math.min(scale, w * 0.385F);
         }
      }

      model(ctx, ModelPreviewState.Kind.COSMETIC, null, null, skin, slim, time, yaw, x, y, w, h, scale, ids);
   }

   public static void petHatPreview(GuiGraphics ctx, int x, int y, int w, int h, String pet, String hat, String extra, float yaw) {
      float time = (float)Util.getMillis() / 1000.0F;
      model(
         ctx,
         ModelPreviewState.Kind.COSMETIC,
         null,
         null,
         DefaultPlayerSkin.getDefaultTexture(),
         0,
         time,
         yaw,
         x,
         y,
         w,
         h,
         Math.min(w, h),
         "%" + pet + "|" + (hat == null ? "" : hat) + "|" + (extra == null ? "" : extra)
      );
   }

   public static void emotePreview(GuiGraphics ctx, int x, int y, int w, int h, String emote, float time, float yaw) {
      Identifier skin = DefaultPlayerSkin.getDefaultTexture();
      int slim = 0;
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         PlayerSkin s = player.getSkin();
         skin = s.body().texturePath();
         slim = s.model() == PlayerModelType.SLIM ? 1 : 0;
      }

      model(ctx, ModelPreviewState.Kind.EMOTE, null, null, skin, slim, time, yaw, x, y, w, h, Math.min(h / 2.62F, w / 2.25F), emote);
   }

   private static void model(
      GuiGraphics ctx,
      ModelPreviewState.Kind kind,
      Identifier tex,
      Identifier tex2,
      Identifier skin,
      int tint,
      float time,
      float hover,
      int x,
      int y,
      int w,
      int h,
      float scale
   ) {
      model(ctx, kind, tex, tex2, skin, tint, time, hover, x, y, w, h, scale, null);
   }

   private static void model(
      GuiGraphics ctx,
      ModelPreviewState.Kind kind,
      Identifier tex,
      Identifier tex2,
      Identifier skin,
      int tint,
      float time,
      float hover,
      int x,
      int y,
      int w,
      int h,
      float scale,
      String extra
   ) {
      Matrix3x2f m = ctx.pose();
      Vector2f a = m.transformPosition(x, y, new Vector2f());
      Vector2f b = m.transformPosition(x + w, y + h, new Vector2f());
      float s = (float)Math.sqrt(m.m00() * m.m00() + m.m01() * m.m01());
      ((GuiGraphicsAccessor)ctx)
         .astra$guiRenderState()
         .submitPicturesInPictureState(
            new ModelPreviewState(
               kind,
               tex,
               tex2,
               skin,
               tint,
               time,
               hover,
               Math.round(a.x),
               Math.round(a.y),
               Math.round(b.x),
               Math.round(b.y),
               scale * s,
               extra,
               ctx.scissorStack.peek()
            )
         );
   }

   private static void shield(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time, float hover) {
      PreviewTextures.Lookup l = PreviewTextures.first(
         pack,
         false,
         "assets/minecraft/textures/entity/shield_base_nopattern.png",
         "assets/minecraft/textures/entity/shield/shield_base_nopattern.png",
         "assets/minecraft/textures/entity/shield_base.png",
         "assets/minecraft/textures/entity/shield/shield_base.png",
         "assets/minecraft/textures/item/shield_base_nopattern.png",
         "assets/minecraft/textures/item/shield_base.png"
      );
      if (l.loading()) {
         loading(ctx, x, y, w, h, time);
      } else {
         float tilt = (float)Math.sin(time * 2.0F) * 0.1F * hover;
         if (l.ready()) {
            shieldLayer(ctx, l.tex(), x, y, w, h, tilt, -1);
         } else {
            PreviewTextures.Lookup frame = PreviewTextures.first(
               null, false, "assets/minecraft/textures/entity/shield_base.png", "assets/minecraft/textures/entity/shield/shield_base.png"
            );
            PreviewTextures.Lookup base = PreviewTextures.get(pack, "assets/minecraft/textures/entity/shield/base.png");
            PreviewTextures.Lookup icon = PreviewTextures.get(pack, "assets/minecraft/textures/entity/shield/creeper.png");
            if (frame.loading() || base.loading() || icon.loading()) {
               loading(ctx, x, y, w, h, time);
            } else if (!frame.ready()) {
               missing(ctx, x, y, w, h);
            } else {
               String tag;
               if (base.ready()) {
                  shieldLayer(ctx, frame.tex(), x, y, w, h, tilt, -1);
                  shieldLayer(ctx, base.tex(), x, y, w, h, tilt, -986896);
                  if (icon.ready()) {
                     shieldLayer(ctx, icon.tex(), x, y, w, h, tilt, -14013903);
                  }

                  tag = Lang.t("Banner patterns", "Banner-Muster");
               } else {
                  if (!PreviewTextures.has(pack, "assets/minecraft/models/item/shield.json")
                     && !PreviewTextures.has(pack, "assets/minecraft/items/shield.json")) {
                     missing(ctx, x, y, w, h);
                     return;
                  }

                  PreviewTextures.Lookup plain = PreviewTextures.first(
                     null,
                     false,
                     "assets/minecraft/textures/entity/shield_base_nopattern.png",
                     "assets/minecraft/textures/entity/shield/shield_base_nopattern.png"
                  );
                  if (plain.loading()) {
                     loading(ctx, x, y, w, h, time);
                     return;
                  }

                  if (!plain.ready()) {
                     missing(ctx, x, y, w, h);
                     return;
                  }

                  shieldLayer(ctx, plain.tex(), x, y, w, h, tilt, -5197640);
                  tag = Lang.t("Position in hand", "Lage in der Hand");
               }

               Font tr = Minecraft.getInstance().font;
               float sc = 0.6F;
               Theme.smallText(ctx, tr, tag, x + (w - tr.width(tag) * sc) / 2.0F, y + h - 6, -6511697, sc, true);
            }
         }
      }
   }

   private static void shieldLayer(GuiGraphics ctx, PreviewTextures.Tex t, int x, int y, int w, int h, float tilt, int color) {
      int k = Math.max(1, t.width() / 64);
      float sh = h * 0.84F;
      float sw = sh * 12.0F / 22.0F;
      blitRotated(ctx, t, k, k, 12 * k, 22 * k, x + w / 2.0F, y + h / 2.0F, sw, sh, tilt, color);
   }

   private static void sky(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
      if (pack == null) {
         ctx.fillGradient(x, y, x + w, y + h, -12619823, -5715980);
         int sx = x + w - 22;
         int sy = y + 8;
         ctx.fill(sx - 3, sy - 3, sx + 13, sy + 13, 822081474);
         ctx.fill(sx, sy, sx + 10, sy + 10, -3416);
      } else {
         PreviewTextures.Lookup l = PreviewTextures.sky(pack);
         if (l.loading()) {
            loading(ctx, x, y, w, h, time);
         } else if (!l.ready()) {
            ctx.fillGradient(x, y, x + w, y + h, -14932941, -13813166);
            Font tr = Minecraft.getInstance().font;
            String msg = Lang.t("images missing", "Bilder fehlen");
            float sc = 0.75F;
            Theme.smallText(ctx, tr, msg, x + (w - tr.width(msg) * sc) / 2.0F, y + h / 2.0F - 3.0F, -680437, sc, true);
         } else {
            PreviewTextures.Tex t = l.tex();
            if (t.width() == t.height() * 3) {
               float cycle = time / 3.0F;
               int cur = Math.floorMod((int)Math.floor(cycle), 3);
               int next = (cur + 1) % 3;
               float f = cycle - (float)Math.floor(cycle);
               float mix = f < 0.8F ? 0.0F : (f - 0.8F) / 0.2F;
               int s = t.height();
               int u0 = Math.max(0, (s - Math.round((float)(s * w) / h)) / 2);
               int uw = s - 2 * u0;
               blit(ctx, t, x, y, w, h, cur * s + u0, 0, uw, s, -1);
               if (mix > 0.0F) {
                  blit(ctx, t, x, y, w, h, next * s + u0, 0, uw, s, Theme.withAlpha(-1, mix));
               }

               String[][] names = new String[][]{{"Day", "Tag"}, {"Sunset", "Abend"}, {"Night", "Nacht"}};
               String[] name = names[mix > 0.5F ? next : cur];
               Font tr = Minecraft.getInstance().font;
               Theme.smallText(ctx, tr, Lang.t(name[0], name[1]), x + 3, y + h - 8, -520093697, 0.6F, true);
            } else {
               ctx.fillGradient(x, y, x + w, y + h, -16052190, -14536614);
               float boxAspect = (float)w / h;
               int rw = t.width();
               int rh = t.height();
               int u = 0;
               int v = 0;
               if ((float)rw / rh > boxAspect) {
                  int cw = Math.max(1, Math.round(rh * boxAspect));
                  u = (rw - cw) / 2;
                  rw = cw;
               } else {
                  int chh = Math.max(1, Math.round(rw / boxAspect));
                  v = (rh - chh) / 2;
                  rh = chh;
               }

               blit(ctx, t, x, y, w, h, u, v, rw, rh, -1);
            }
         }
      }
   }

   /** Card preview: the soft round light behind a card's item, the same on every style and cosmetic card. */
   public static void spotLight(GuiGraphics ctx, int x, int y, int w, int h, float hover) {
      float d = Math.min(w, h) * 1.15F;
      blit(ctx, spot(), x + (w - d) / 2.0F, y + (h - d) / 2.0F, d, d, 0, 0, 64, 64, Theme.withAlpha(-1, 0.09F + 0.05F * hover));
   }

   /**
    * Card preview: a finished picture (a style's server picture, a recoloured texture...) framed exactly like a live
    * item preview: the same size on the card, the same float up and down and the same rocking under the mouse.
    */
   public static void picture(GuiGraphics ctx, Identifier id, int texW, int texH, int x, int y, int w, int h, int tint, float time, float hover) {
      if (id == null || texW <= 0 || texH <= 0) {
         return;
      }

      float s = Math.min(w, h) * 0.72F;
      float k = s / Math.max(texW, texH);
      float bob = (float)Math.sin(time * 2.0F) * 1.5F;
      float tilt = (float)Math.sin(time * 2.6F) * 0.12F * hover;
      blitRotated(ctx, new PreviewTextures.Tex(id, texW, texH), 0, 0, texW, texH, x + w / 2.0F, y + h / 2.0F + bob, texW * k, texH * k, tilt, tint);
   }

   private static PreviewTextures.Tex spot() {
      if (spotTex == null) {
         NativeImage img = new NativeImage(64, 64, true);
         float c = 31.5F;

         for (int py = 0; py < 64; py++) {
            for (int px = 0; px < 64; px++) {
               float d = (float)Math.sqrt((px - c) * (px - c) + (py - c) * (py - c)) / 32.0F;
               float a = Math.max(0.0F, 1.0F - d);
               a = a * a * (3.0F - 2.0F * a);
               img.setPixel(px, py, Math.round(a * 255.0F) << 24 | 16777215);
            }
         }

         Identifier id = Identifier.fromNamespaceAndPath("astrax", "preview/spot");
         Minecraft.getInstance().getTextureManager().register(id, Compat.smoothTexture("astra_spot", img));
         spotTex = new PreviewTextures.Tex(id, 64, 64);
      }

      return spotTex;
   }

   private static void loading(GuiGraphics ctx, int x, int y, int w, int h, float time) {
      int cx = x + w / 2;
      int cy = y + h / 2;

      for (int i = 0; i < 3; i++) {
         float a = 0.25F + 0.75F * (0.5F + 0.5F * (float)Math.sin(time * 6.0F - i * 0.9F));
         int dx = cx - 7 + i * 6;
         ctx.fill(dx, cy - 1, dx + 3, cy + 2, Theme.withAlpha(Theme.ACCENT_SOFT, a));
      }
   }

   private static void missing(GuiGraphics ctx, int x, int y, int w, int h) {
      if (missingForTest != null && currentForTest != null) {
         missingForTest.add(currentForTest);
      }

      Font tr = Minecraft.getInstance().font;
      ctx.drawString(tr, "?", x + (w - tr.width("?")) / 2, y + h / 2 - 4, -10525067, false);
   }

   private static int frame(PreviewTextures.Tex t, float time, float fps) {
      int frames = t.frames();
      return frames <= 1 ? 0 : (int)(time * fps) % frames;
   }

   private static void blit(GuiGraphics ctx, PreviewTextures.Tex t, float x, float y, float w, float h, int u, int v, int rw, int rh, int color) {
      Matrix3x2fStack m = ctx.pose();
      m.pushMatrix();
      m.translate(x, y);
      m.scale(w / rw, h / rh);
      ctx.blit(RenderPipelines.GUI_TEXTURED, t.id(), 0, 0, u, v, rw, rh, rw, rh, t.width(), t.height(), color);
      m.popMatrix();
   }

   private static void blitRotated(
      GuiGraphics ctx, PreviewTextures.Tex t, int u, int v, int rw, int rh, float cx, float cy, float w, float h, float angle, int color
   ) {
      boolean mirror = w < 0.0F;
      w = Math.abs(w);
      Matrix3x2fStack m = ctx.pose();
      m.pushMatrix();
      m.translate(cx, cy);
      m.rotate(angle);
      m.translate(-w / 2.0F, -h / 2.0F);
      m.scale(w / rw, h / rh);
      if (mirror) {
         ctx.blit(RenderPipelines.GUI_TEXTURED, t.id(), 0, 0, u + rw, v, rw, rh, -rw, rh, t.width(), t.height(), color);
      } else {
         ctx.blit(RenderPipelines.GUI_TEXTURED, t.id(), 0, 0, u, v, rw, rh, rw, rh, t.width(), t.height(), color);
      }

      m.popMatrix();
   }

   private static void blitAffine(
      GuiGraphics ctx, PreviewTextures.Tex t, int u, int v, int rw, int rh, float ox, float oy, float axX, float axY, float ayX, float ayY, int color
   ) {
      Matrix3x2fStack m = ctx.pose();
      m.pushMatrix();
      m.mul(new Matrix3x2f(axX / rw, axY / rw, ayX / rh, ayY / rh, ox, oy));
      ctx.blit(RenderPipelines.GUI_TEXTURED, t.id(), 0, 0, u, v, rw, rh, rw, rh, t.width(), t.height(), color);
      m.popMatrix();
   }

   private StylePreviews() {
   }

   private record ParticleInfo(List<String> names, int invisible) {
   }
}
