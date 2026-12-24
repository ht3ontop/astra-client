package com.astra.studio;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import com.astra.studio.config.ModConfig;
import com.astra.studio.glow.GlintColor;
import com.astra.studio.hit.HitColor;
import com.astra.studio.ui.ColorWheel;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.Theme;
import com.astra.studio.view.BreakColor;
import com.astra.studio.view.GrassColor;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

final class CategoryOptions {
   private static final int ROW_H = 18;
   private static final int PAD = 6;
   private static final int COL_GAP = 14;
   private static final int LABEL_W = 84;
   private static final int VALUE_W = 30;
   private static final int SWATCH = 12;
   private static final int[] COLORS = new int[]{-1, -54485, -45136, -6005505, -12747777, -14166040, -13903509, -10166, -30165, -15329764};
   private final List<CategoryOptions.Hot> hots = new ArrayList<>();
   private CategoryOptions.Drag drag;
   private static StyleCatalog.Category wheelOpen;
   private static final int WHEEL = 64;
   private final List<CategoryOptions.Wheel> wheels = new ArrayList<>();
   private CategoryOptions.Wheel wheelDrag;
   private int wheelPart;
   private int[] wheelColor = new int[1];

   static void wheelForTest(StyleCatalog.Category c) {
      wheelOpen = c;
   }

   private static CategoryOptions.Slider size(String... itemIds) {
      return new CategoryOptions.Slider(
         "Size in hand", "Größe in der Hand", 0.05F, 2.0F, 1.0F, () -> ModConfig.get().itemSizes.getOrDefault("minecraft:" + itemIds[0], 1.0F), v -> {
            for (String id : itemIds) {
               if (Math.abs(v - 1.0F) < 0.005F) {
                  ModConfig.get().itemSizes.remove("minecraft:" + id);
               } else {
                  ModConfig.get().itemSizes.put("minecraft:" + id, v);
               }
            }
         }
      );
   }

   private static CategoryOptions.Slider see(String... itemIds) {
      return new CategoryOptions.Slider(
         "See-through in hand",
         "Durchsichtig in der Hand",
         0.0F,
         0.95F,
         0.0F,
         () -> 1.0F - ModConfig.get().itemOpacity.getOrDefault("minecraft:" + itemIds[0], 1.0F),
         v -> {
            for (String id : itemIds) {
               if (v < 0.005F) {
                  ModConfig.get().itemOpacity.remove("minecraft:" + id);
               } else {
                  ModConfig.get().itemOpacity.put("minecraft:" + id, 1.0F - v);
               }
            }
         }
      );
   }

   private static List<CategoryOptions.Opt> of(StyleCatalog.Category category) {
      ModConfig c = ModConfig.get();

      return switch (category) {
         case TOTEM -> List.of(size("totem_of_undying"), see("totem_of_undying"));
         case PEARL -> List.of(size("ender_pearl"), see("ender_pearl"));
         case XPBOTTLE -> List.of(size("experience_bottle"), see("experience_bottle"));
         case GAPPLE -> List.of(size("golden_apple"), see("golden_apple"));
         case EGAPPLE -> List.of(size("enchanted_golden_apple"), see("enchanted_golden_apple"));
         case NETHERITE_SWORD -> List.of(size("netherite_sword"), see("netherite_sword"));
         case DIAMOND_SWORD -> List.of(size("diamond_sword"), see("diamond_sword"));
         case NETHERITE_AXE -> List.of(size("netherite_axe"), see("netherite_axe"));
         case DIAMOND_AXE -> List.of(size("diamond_axe"), see("diamond_axe"));
         case NETHERITE_PICKAXE -> List.of(size("netherite_pickaxe"), see("netherite_pickaxe"));
         case DIAMOND_PICKAXE -> List.of(size("diamond_pickaxe"), see("diamond_pickaxe"));
         case NETHERITE_SHOVEL -> List.of(size("netherite_shovel"), see("netherite_shovel"));
         case DIAMOND_SHOVEL -> List.of(size("diamond_shovel"), see("diamond_shovel"));
         case MACE -> List.of(size("mace"), see("mace"));
         case TRIDENT -> List.of(size("trident"));
         case BOW -> List.of(size("bow"), see("bow"));
         case CROSSBOW -> List.of(size("crossbow"), see("crossbow"));
         case WINDCHARGE -> List.of(size("wind_charge"), see("wind_charge"));
         case FIREWORK -> List.of(size("firework_rocket"), see("firework_rocket"));
         case ANCHOR -> List.of(size("respawn_anchor"), see("respawn_anchor"));
         case OBSIDIAN -> List.of(size("obsidian"), see("obsidian"));
         case GLOWSTONE -> List.of(size("glowstone"), see("glowstone"));
         case TNT -> List.of(size("tnt"), see("tnt"));
         case LEVER -> List.of(size("lever"), see("lever"));
         case CRYSTAL -> List.of(
            size("end_crystal"),
            see("end_crystal"),
            new CategoryOptions.Toggle("Crystal glow", "Crystal-Leuchten", () -> c.crystalGlowOn, v -> c.crystalGlowOn = v),
            new CategoryOptions.Slider("Glow strength", "Leucht-Stärke", 0.0F, 2.0F, 1.0F, () -> c.crystalGlow, v -> c.crystalGlow = v)
         );
         case SHIELD -> List.of(
            size("shield"), see("shield"), new CategoryOptions.Toggle("Shield status color", "Schild-Status-Farbe", () -> c.shieldTint, v -> c.shieldTint = v)
         );
         case COBWEB -> List.of(
            new CategoryOptions.Toggle("Outline", "Rahmen", () -> c.cobwebFrameOn, v -> c.cobwebFrameOn = v),
            new CategoryOptions.Toggle("Outline glows", "Rahmen leuchtet", () -> c.cobwebFrameGlow, v -> c.cobwebFrameGlow = v),
            new CategoryOptions.Slider("Thickness", "Dicke", 0.5F, 3.0F, 1.0F, () -> c.cobwebFrameThickness, v -> c.cobwebFrameThickness = v),
            size("cobweb"),
            see("cobweb"),
            new CategoryOptions.Colors("Outline color", "Rahmen-Farbe", () -> c.cobwebFrameColor, v -> {
               c.cobwebFrameColor = v;
               c.cobwebFrameOn = true;
            }, () -> c.cobwebFrameRainbow, v -> {
               c.cobwebFrameRainbow = v;
               c.cobwebFrameOn = true;
            })
         );
         case GRASS -> List.of(new CategoryOptions.Toggle("Own color", "Eigene Farbe", () -> c.grassColorOn, v -> {
            c.grassColorOn = v;
            GrassColor.changed();
         }), new CategoryOptions.Colors("Color", "Farbe", () -> c.grassColor, v -> {
            c.grassColor = v;
            c.grassColorOn = true;
            GrassColor.changed();
         }, null, null));
         case SNOW -> List.of(
            new CategoryOptions.Toggle("Own color", "Eigene Farbe", () -> c.snowColorOn, v -> c.snowColorOn = v),
            new CategoryOptions.Colors("Color", "Farbe", () -> c.snowColor, v -> {
               c.snowColor = v;
               c.snowColorOn = true;
            }, null, null)
         );
         case BLOCKBREAK -> List.of(new CategoryOptions.Toggle("Own color", "Eigene Farbe", () -> c.breakColorOn, v -> {
            c.breakColorOn = v;
            BreakColor.refresh();
         }), new CategoryOptions.Colors("Color", "Farbe", () -> c.breakColor, v -> {
            c.breakColor = v;
            c.breakColorOn = true;
            BreakColor.refresh();
         }, null, null));
         case FIRE -> List.of(
            new CategoryOptions.Slider("Fire height", "Feuer-Höhe", 0.0F, 1.0F, 1.0F, () -> c.fireHeight, v -> c.fireHeight = v),
            new CategoryOptions.Slider("Fire opacity", "Feuer-Deckkraft", 0.0F, 1.0F, 0.9F, () -> c.fireOpacity, v -> c.fireOpacity = v)
         );
         case GLINT -> List.of(
            new CategoryOptions.Colors(
               "Color",
               "Farbe",
               () -> GlintColor.shownColor(GlintChoice.current(), GlintColor.value(GlintChoice.current())),
               v -> GlintChoice.color(GlintColor.hex(v)),
               () -> "rainbow".equals(GlintColor.value(GlintChoice.current())),
               v -> {
                  if (v) {
                     GlintChoice.color("rainbow");
                  }
               }
            ),
            new CategoryOptions.Button("Original colors", "Original-Farben", () -> GlintChoice.color(null)),
            new CategoryOptions.Slider("Glint strength", "Glint-Stärke", 0.0F, 3.0F, 1.0F, () -> c.glintStrength, v -> c.glintStrength = v)
         );
         case CROSSHAIR -> List.of(
            new CategoryOptions.Slider("Crosshair size", "Crosshair-Größe", 0.5F, 3.0F, 1.0F, () -> c.crosshairSize, v -> c.crosshairSize = v)
         );
         case SKY -> List.of(
            new CategoryOptions.Toggle("Clouds off", "Wolken aus", () -> c.skyHideClouds, v -> c.skyHideClouds = v),
            new CategoryOptions.Toggle("Day & night sky", "Tag- & Nacht-Himmel", () -> c.skyDayNight, v -> c.skyDayNight = v),
            new CategoryOptions.Button("+ Own sky from your images", "+ Eigener Himmel aus deinen Bildern", () -> {
               Minecraft mc = Minecraft.getInstance();
               mc.setScreen(new SkyMakerScreen(mc.screen, null, List.of()));
            })
         );
         case GUI -> List.of(new CategoryOptions.Button("+ Own GUI (GUI maker)", "+ Eigene GUI (GUI-Maker)", () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new ButtonMakerScreen(mc.screen));
         }));
         default -> List.of();
      };
   }

   static int height(StyleCatalog.Category category) {
      List<CategoryOptions.Opt> opts = of(category);
      if (opts.isEmpty()) {
         return 0;
      } else {
         int rows = 0;
         int col = 0;

         for (CategoryOptions.Opt o : opts) {
            if (o instanceof CategoryOptions.Colors) {
               rows += col > 0 ? 2 : 1;
               col = 0;
            } else if (++col == 2) {
               rows++;
               col = 0;
            }
         }

         if (col > 0) {
            rows++;
         }

         int extra = wheelOpen == category && opts.stream().anyMatch(ox -> ox instanceof CategoryOptions.Colors) ? 72 : 0;
         return 12 + rows * 18 - 2 + extra;
      }
   }

   void begin() {
      this.hots.clear();
      this.wheels.clear();
   }

   void render(GuiGraphics ctx, Font font, StyleCatalog.Category category, int x, int y, int w, int mx, int my, int clipY1, int clipY2) {
      List<CategoryOptions.Opt> opts = of(category);
      if (!opts.isEmpty()) {
         Theme.round(ctx, x, y, x + w, y + height(category), Theme.CARD);
         Theme.outline(ctx, x + 1, y + 1, x + 2, y + height(category) - 1, Theme.withAlpha(Theme.ACCENT_B, 0.6F));
         int cellW = (w - 12 - 14) / 2;
         int cy = y + 6;
         int col = 0;

         for (CategoryOptions.Opt o : opts) {
            if (o instanceof CategoryOptions.Colors colors) {
               if (col > 0) {
                  cy += 18;
                  col = 0;
               }

               this.drawColors(ctx, font, colors, category, x + 6, cy, mx, my, clipY1, clipY2);
               cy += 18;
               if (wheelOpen == category) {
                  int wx = x + 6 + 84;
                  ColorWheel.draw(ctx, wx, cy + 2, 64, colors.get().get());
                  int tx = wx + ColorWheel.width(64) + 10;
                  Theme.round(ctx, tx, cy + 2, tx + 22, cy + 24, colors.get().get() | 0xFF000000);
                  Theme.smallText(ctx, font, String.format("#%06X", colors.get().get() & 16777215), tx, cy + 30, -920842, 0.75F, false);
                  if (cy + 2 + 64 > clipY1 && cy + 2 < clipY2) {
                     this.wheels.add(new CategoryOptions.Wheel(wx, cy + 2, colors));
                  }

                  cy += 72;
               }
            } else {
               int cx = x + 6 + col * (cellW + 14);
               if (o instanceof CategoryOptions.Toggle t) {
                  this.drawToggle(ctx, font, t, cx, cy, cellW, mx, my, clipY1, clipY2);
               } else if (o instanceof CategoryOptions.Button b) {
                  this.drawButton(ctx, font, b, cx, cy, cellW, mx, my, clipY1, clipY2);
               } else if (o instanceof CategoryOptions.Slider s) {
                  this.drawSlider(ctx, font, s, cx, cy, cellW, mx, my, clipY1, clipY2);
               }

               if (++col == 2) {
                  cy += 18;
                  col = 0;
               }
            }
         }
      }
   }

   private void hot(int x1, int y1, int x2, int y2, int clipY1, int clipY2, Runnable action) {
      if (y2 > clipY1 && y1 < clipY2) {
         this.hots.add(new CategoryOptions.Hot(x1, y1, x2, y2, action));
      }
   }

   private static boolean inside(double mx, double my, int x1, int y1, int x2, int y2) {
      return mx >= x1 && mx < x2 && my >= y1 && my < y2;
   }

   private static void label(GuiGraphics ctx, Font font, String text, int x, int y, int w, int color) {
      Theme.smallText(ctx, font, Theme.ellipsize(font, text, Math.round(w / 0.75F)), x, y + 5, color, 0.75F, false);
   }

   private void drawToggle(GuiGraphics ctx, Font font, CategoryOptions.Toggle t, int x, int y, int w, int mx, int my, int clipY1, int clipY2) {
      boolean on = t.on().getAsBoolean();
      boolean hover = inside(mx, my, x, y, x + w, y + 16);
      label(ctx, font, Lang.t(t.en(), t.de()), x, y, w - 24, hover ? -920842 : -6511697);
      int sx2 = x + w;
      int sx1 = sx2 - 20;
      int sy = y + 3;
      Theme.round(ctx, sx1, sy, sx2, sy + 10, on ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, 0.5F) : Theme.withAlpha(-1, 0.14F));
      int knob = on ? sx2 - 9 : sx1 + 1;
      Theme.round(ctx, knob, sy + 1, knob + 8, sy + 9, -1);
      this.hot(x, y, x + w, y + 16, clipY1, clipY2, () -> t.set().accept(!t.on().getAsBoolean()));
   }

   private void drawButton(GuiGraphics ctx, Font font, CategoryOptions.Button b, int x, int y, int w, int mx, int my, int clipY1, int clipY2) {
      boolean hover = inside(mx, my, x, y, x + w, y + 15);
      Theme.round(ctx, x, y, x + w, y + 15, Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6F : 0.0F));
      String label = Theme.ellipsize(font, Lang.t(b.en(), b.de()), Math.round((w - 8) / 0.75F));
      Theme.smallText(ctx, font, label, x + (w - font.width(label) * 0.75F) / 2.0F, y + 4, -1, 0.75F, false);
      this.hot(x, y, x + w, y + 15, clipY1, clipY2, b.action());
   }

   private void drawSlider(GuiGraphics ctx, Font font, CategoryOptions.Slider s, int x, int y, int w, int mx, int my, int clipY1, int clipY2) {
      float v = s.get().get();
      float k = Math.max(0.0F, Math.min(1.0F, (v - s.min()) / (s.max() - s.min())));
      boolean changed = Math.abs(v - s.def()) > 0.005F;
      int tx1 = x + 84;
      int tx2 = x + w - 30;
      int ty = y + 6;
      boolean hover = inside(mx, my, tx1 - 2, y, tx2 + 2, y + 16);
      label(ctx, font, Lang.t(s.en(), s.de()), x, y, 78, -6511697);
      ctx.fill(tx1, ty, tx2, ty + 4, Theme.withAlpha(-1, 0.12F));
      int kx = tx1 + Math.round((tx2 - tx1) * k);
      Theme.hGradient(ctx, tx1, ty, Math.max(tx1 + 1, kx), ty + 4, Theme.ACCENT_A, Theme.ACCENT_B);
      ctx.fill(kx - 2, y + 3, kx + 2, y + 13, !hover && (this.drag == null || this.drag.slider() != s) ? -1776404 : -1);
      this.hot(tx1 - 2, y, tx2 + 2, y + 16, clipY1, clipY2, () -> this.drag = new CategoryOptions.Drag(s, tx1, tx2));
      String text = Math.round(v * 100.0F) + "%";
      float vw = font.width(text) * 0.75F;
      Theme.smallText(ctx, font, text, x + w - vw, y + 5, changed ? Theme.ACCENT_SOFT : -10525067, 0.75F, false);
      if (changed) {
         this.hot(tx2 + 2, y, x + w, y + 16, clipY1, clipY2, () -> s.set().accept(s.def()));
      }
   }

   private void drawColors(
      GuiGraphics ctx, Font font, CategoryOptions.Colors c, StyleCatalog.Category category, int x, int y, int mx, int my, int clipY1, int clipY2
   ) {
      label(ctx, font, Lang.t(c.en(), c.de()), x, y, 78, -6511697);
      boolean rainbow = c.rainbow() != null && c.rainbow().getAsBoolean();
      int sx = x + 84;
      int sy = y + 2;

      for (int color : COLORS) {
         if (category != StyleCatalog.Category.GLINT || color != -15329764) {
            boolean selected = !rainbow && (c.get().get() | 0xFF000000) == color;
            Theme.round(ctx, sx, sy, sx + 12, sy + 12, color);
            Theme.outline(ctx, sx, sy, sx + 12, sy + 12, 1090519039);
            if (selected) {
               Theme.outline(ctx, sx - 1, sy - 1, sx + 12 + 1, sy + 12 + 1, -1);
            } else if (inside(mx, my, sx, sy, sx + 12, sy + 12)) {
               Theme.outline(ctx, sx - 1, sy - 1, sx + 12 + 1, sy + 12 + 1, -1862270977);
            }

            this.hot(sx, sy, sx + 12, sy + 12, clipY1, clipY2, () -> {
               if (c.setRainbow() != null) {
                  c.setRainbow().accept(false);
               }

               c.set().accept(color);
            });
            sx += 16;
         }
      }

      if (c.rainbow() != null) {
         float now = (float)Util.getMillis() / 1000.0F;

         for (int i = 0; i < 12; i++) {
            ctx.fill(sx + i, sy, sx + i + 1, sy + 12, HitColor.rainbow(now + i * 0.08F));
         }

         if (rainbow) {
            Theme.outline(ctx, sx - 1, sy - 1, sx + 12 + 1, sy + 12 + 1, -1);
         }

         this.hot(sx, sy, sx + 12, sy + 12, clipY1, clipY2, () -> c.setRainbow().accept(true));
         sx += 16;
      }

      boolean open = wheelOpen == category;
      ColorWheel.icon(ctx, sx, sy, 12);
      if (open) {
         Theme.outline(ctx, sx - 1, sy - 1, sx + 12 + 1, sy + 12 + 1, -1);
      } else if (inside(mx, my, sx, sy, sx + 12, sy + 12)) {
         Theme.outline(ctx, sx - 1, sy - 1, sx + 12 + 1, sy + 12 + 1, -1862270977);
      }

      this.hot(sx, sy, sx + 12, sy + 12, clipY1, clipY2, () -> wheelOpen = open ? null : category);
   }

   boolean mouseClicked(double mx, double my) {
      for (CategoryOptions.Wheel w : this.wheels) {
         int part = ColorWheel.part(mx, my, w.x(), w.y(), 64);
         if (part >= 0) {
            this.wheelDrag = w;
            this.wheelPart = part;
            this.wheelColor[0] = w.colors().get().get();
            this.mouseDragged(mx, my);
            return true;
         }
      }

      for (CategoryOptions.Hot h : this.hots) {
         if (inside(mx, my, h.x1(), h.y1(), h.x2(), h.y2())) {
            h.action().run();
            if (this.drag != null) {
               this.mouseDragged(mx, my);
            } else {
               ModConfig.get().save();
            }

            return true;
         }
      }

      return false;
   }

   boolean mouseDragged(double mx, double my) {
      if (this.wheelDrag != null) {
         CategoryOptions.Colors c = this.wheelDrag.colors();
         int col = ColorWheel.pick(this.wheelPart, mx, my, this.wheelDrag.x(), this.wheelDrag.y(), 64, this.wheelColor[0]);
         this.wheelColor[0] = col;
         if (c.setRainbow() != null) {
            c.setRainbow().accept(false);
         }

         c.set().accept(col);
         return true;
      } else if (this.drag == null) {
         return false;
      } else {
         float k = (float)Math.max(0.0, Math.min(1.0, (mx - this.drag.x1()) / Math.max(1, this.drag.x2() - this.drag.x1())));
         CategoryOptions.Slider s = this.drag.slider();
         this.drag.slider().set().accept(Math.round((s.min() + k * (s.max() - s.min())) * 20.0F) / 20.0F);
         return true;
      }
   }

   boolean mouseReleased() {
      if (this.wheelDrag != null) {
         this.wheelDrag = null;
         ModConfig.get().save();
         return true;
      } else if (this.drag == null) {
         return false;
      } else {
         this.drag = null;
         ModConfig.get().save();
         return true;
      }
   }

   private record Button(String en, String de, Runnable action) implements CategoryOptions.Opt {
   }

   private record Colors(String en, String de, Supplier<Integer> get, Consumer<Integer> set, BooleanSupplier rainbow, Consumer<Boolean> setRainbow)
      implements CategoryOptions.Opt {
   }

   private record Drag(CategoryOptions.Slider slider, int x1, int x2) {
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }

   private sealed interface Opt permits CategoryOptions.Toggle, CategoryOptions.Slider, CategoryOptions.Colors, CategoryOptions.Button {
   }

   private record Slider(String en, String de, float min, float max, float def, Supplier<Float> get, Consumer<Float> set) implements CategoryOptions.Opt {
   }

   private record Toggle(String en, String de, BooleanSupplier on, Consumer<Boolean> set) implements CategoryOptions.Opt {
   }

   private record Wheel(int x, int y, CategoryOptions.Colors colors) {
   }
}
