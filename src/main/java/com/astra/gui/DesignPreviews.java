package com.astra.gui;

import com.astra.Effects;
import com.astra.MenuTheme;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Hover pictures for the Design settings that have no picture of their own yet: every choice drawn as a
 * small mock (a button, a title screen, a pause menu...). Each lambda draws into its tile box t = {x, y, w, h}.
 */
final class DesignPreviews {
   private DesignPreviews() {
   }

   /** Result of a preview: its tiles, which one is on (-1 none) and the tile size. */
   record Set(List<ThemePreview.Tile> tiles, int current, int tw, int th) {
   }

   private static Font font() {
      return Minecraft.getInstance().font;
   }

   static boolean has(String title) {
      return switch (title) {
         case "Button colour", "Button opacity", "Button corners", "Button border", "Button hover grow", "Button smoothness",
            "Custom title screen", "Wardrobe on title screen", "Wardrobe in escape menu", "Launch animation", "Play the launch animation",
            "Rank colours", "Rank icons", "Disconnect on top", "Leave Confirm", "HUD Editor", "Inventory credits", "Crosshair", "Inventory looks" -> true;
         default -> false;
      };
   }

   static Set of(GuiGraphics ctx, String title) {
      List<ThemePreview.Tile> tiles = new ArrayList<>();
      int cur = -1;
      int tw = 76;
      int th = 40;
      switch (title) {
         case "Button colour" -> {
            cur = MenuTheme.btnColor;
            for (int i = 0; i < MenuTheme.BTN_COLORS.length; i++) {
               int k = i;
               tiles.add(new ThemePreview.Tile(MenuTheme.BTN_COLOR_NAMES[i], t -> button(ctx, t, 0.0F, () -> MenuTheme.btnColor = k)));
            }

            tw = 66;
            th = 34;
         }
         case "Button opacity" -> {
            cur = MenuTheme.btnOpacity;
            for (int i = 0; i < MenuTheme.BTN_OPACITY.length; i++) {
               int k = i;
               tiles.add(new ThemePreview.Tile(MenuTheme.BTN_OPACITY_NAMES[i], t -> button(ctx, t, 0.0F, () -> MenuTheme.btnOpacity = k)));
            }

            tw = 66;
            th = 34;
         }
         case "Button corners" -> {
            cur = MenuTheme.btnRound;
            for (int i = 0; i < MenuTheme.BTN_ROUND_NAMES.length; i++) {
               int k = i;
               tiles.add(new ThemePreview.Tile(MenuTheme.BTN_ROUND_NAMES[i], t -> button(ctx, t, 0.0F, () -> MenuTheme.btnRound = k)));
            }

            tw = 66;
            th = 34;
         }
         case "Button border" -> {
            cur = MenuTheme.btnBorder - 1; // "Off" is gone since 2.2.4
            for (int i = 1; i < MenuTheme.BTN_BORDER.length; i++) {
               int k = i;
               tiles.add(new ThemePreview.Tile(MenuTheme.BTN_BORDER_NAMES[i], t -> button(ctx, t, 0.0F, () -> MenuTheme.btnBorder = k)));
            }
         }
         case "Button hover grow" -> {
            cur = MenuTheme.btnGrow - 1; // "Off" is gone since 2.2.4
            for (int i = 1; i < MenuTheme.BTN_GROW.length; i++) {
               int k = i;
               // Shown as if the mouse were over it, so the growth is visible.
               tiles.add(new ThemePreview.Tile(MenuTheme.BTN_GROW_NAMES[i], t -> button(ctx, t, 1.0F, () -> MenuTheme.btnGrow = k)));
            }
         }
         case "Button smoothness" -> {
            cur = MenuTheme.btnAnim;
            for (int i = 0; i < MenuTheme.BTN_ANIM.length; i++) {
               int k = i;
               tiles.add(new ThemePreview.Tile(MenuTheme.BTN_ANIM_NAMES[i], t -> {
                  // A mouse going over the button and away again, at this speed.
                  float ph = (System.currentTimeMillis() % 2000L) / 1000.0F;
                  float speed = MenuTheme.BTN_ANIM[k];
                  float h = ph < 1.0F ? 1.0F - (float)Math.exp(-ph * speed) : (float)Math.exp(-(ph - 1.0F) * speed);
                  button(ctx, t, h, () -> MenuTheme.btnAnim = k);
               }));
            }
         }
         case "Custom title screen" -> {
            cur = Effects.customTitle ? 1 : 0;
            tiles.add(new ThemePreview.Tile("Vanilla", t -> titleMock(ctx, t, false, false, false)));
            tiles.add(new ThemePreview.Tile("Astra", t -> titleMock(ctx, t, true, false, false)));
            tw = 92;
            th = 54;
         }
         case "Wardrobe on title screen" -> {
            cur = Effects.titleWardrobe ? 1 : 0;
            tiles.add(new ThemePreview.Tile("Off", t -> titleMock(ctx, t, true, false, false)));
            tiles.add(new ThemePreview.Tile("On", t -> titleMock(ctx, t, true, true, false)));
            tw = 92;
            th = 54;
         }
         case "Snow" -> {
            cur = Effects.winterSnow ? 1 : 0;
            tiles.add(new ThemePreview.Tile("Off", t -> titleMock(ctx, t, true, false, false)));
            tiles.add(new ThemePreview.Tile("On", t -> titleMock(ctx, t, true, false, true)));
            tw = 92;
            th = 54;
         }
         case "Wardrobe in escape menu" -> {
            cur = Effects.pauseWardrobe ? 1 : 0;
            tiles.add(new ThemePreview.Tile("Off", t -> pauseMock(ctx, t, false, false)));
            tiles.add(new ThemePreview.Tile("On", t -> pauseMock(ctx, t, false, true)));
            tw = 92;
            th = 54;
         }
         case "Disconnect on top" -> {
            cur = Effects.pauseDisconnectUp ? 1 : 0;
            tiles.add(new ThemePreview.Tile("Off", t -> pauseMock(ctx, t, false, false)));
            tiles.add(new ThemePreview.Tile("On", t -> pauseMock(ctx, t, true, false)));
            tw = 92;
            th = 54;
         }
         case "Leave Confirm" -> {
            tiles.add(new ThemePreview.Tile("1st click", t -> sampleButton(ctx, t, "Disconnect", 0xFFE07A5A)));
            tiles.add(new ThemePreview.Tile("2nd click (3 s)", t -> sampleButton(ctx, t, "Sure? Click again", 0xFFFF9A72)));
            cur = Effects.leaveConfirm ? 1 : 0;
            tw = 92;
            th = 34;
         }
         case "Launch animation", "Play the launch animation" -> {
            cur = Effects.launchAnimation ? 1 : 0;
            tiles.add(new ThemePreview.Tile("Off", t -> {
               ctx.fill(t[0], t[1], t[0] + t[2], t[1] + t[3], 0xFFEF323D);
               ctx.drawCenteredString(font(), "Mojang", t[0] + t[2] / 2, t[1] + t[3] / 2 - 4, 0xFFFFFFFF);
            }));
            tiles.add(new ThemePreview.Tile("On", t -> {
               ctx.fill(t[0], t[1], t[0] + t[2], t[1] + t[3], 0xFF0A0A12);
               int accent = MenuTheme.accent() | 0xFF000000;
               MenuShell.rnd(ctx, t[0] + t[2] / 2 - 9, t[1] + t[3] / 2 - 16, 18, 18, accent);
               ctx.drawCenteredString(font(), "A", t[0] + t[2] / 2, t[1] + t[3] / 2 - 11, 0xFFFFFFFF);
               ctx.fill(t[0] + 14, t[1] + t[3] - 14, t[0] + t[2] - 14, t[1] + t[3] - 12, 0x40FFFFFF);
               ctx.fill(t[0] + 14, t[1] + t[3] - 14, t[0] + 14 + (int)((t[2] - 28) * ((System.currentTimeMillis() % 2000L) / 2000.0F)), t[1] + t[3] - 12, accent);
            }));
            tw = 92;
            th = 54;
         }
         case "Rank colours" -> {
            cur = Effects.rankTheme ? 1 : 0;
            ThemePreview.Spec now = ThemePreview.Spec.now();
            tiles.add(new ThemePreview.Tile("Off", t -> ThemePreview.menu(ctx, t[0], t[1], t[2], t[3], now)));
            tiles.add(new ThemePreview.Tile("On (your rank's colour)", t -> ThemePreview.menu(ctx, t[0], t[1], t[2], t[3], now.accent(0xFFD25C))));
            tw = 92;
            th = 54;
         }
         case "Rank icons" -> {
            cur = Effects.rankIcons ? 1 : 0;
            tiles.add(new ThemePreview.Tile("Off", t -> nameMock(ctx, t, false)));
            tiles.add(new ThemePreview.Tile("On", t -> nameMock(ctx, t, true)));
            th = 32;
         }
         case "HUD Editor" -> {
            tiles.add(new ThemePreview.Tile("Drag anywhere", t -> {
               ctx.fill(t[0], t[1], t[0] + t[2], t[1] + t[3], 0xFF1B2230);
               MenuShell.rnd(ctx, t[0] + 4, t[1] + 4, 30, 11, 0xC0000000);
               ctx.drawString(font(), "144 FPS", t[0] + 6, t[1] + 6, 0xFFFFFFFF, false);
               MenuShell.rnd(ctx, t[0] + t[2] - 34, t[1] + 4, 30, 11, 0xC0000000);
               ctx.drawString(font(), "23 ms", t[0] + t[2] - 32, t[1] + 6, 0xFFFFFFFF, false);
               MenuShell.rnd(ctx, t[0] + t[2] / 2 - 16, t[1] + t[3] - 16, 32, 11, 0xC0000000);
               ctx.drawString(font(), "W A S D", t[0] + t[2] / 2 - 15, t[1] + t[3] - 14, 0xFFFFFFFF, false);
            }));
            tw = 96;
            th = 56;
         }
         case "Inventory credits" -> {
            cur = Effects.inventoryCredits ? 1 : 0;
            tiles.add(new ThemePreview.Tile("Off", t -> inventoryMock(ctx, t, false)));
            tiles.add(new ThemePreview.Tile("On", t -> inventoryMock(ctx, t, true)));
            tw = 92;
            th = 54;
         }
         case "Crosshair" -> {
            tiles.add(new ThemePreview.Tile("Yours", t -> {
               ctx.fill(t[0], t[1], t[0] + t[2], t[1] + t[3], 0xFF1B2230);
               int cx = t[0] + t[2] / 2;
               int cy = t[1] + t[3] / 2;
               int c = 0xFFFFFFFF;
               ctx.fill(cx - 7, cy, cx - 2, cy + 1, c);
               ctx.fill(cx + 3, cy, cx + 8, cy + 1, c);
               ctx.fill(cx, cy - 7, cx + 1, cy - 2, c);
               ctx.fill(cx, cy + 3, cx + 1, cy + 8, c);
            }));
            th = 46;
         }
         default -> {
            // Inventory looks
            tiles.add(new ThemePreview.Tile("Hotbar, hearts, hunger", t -> {
               ctx.fill(t[0], t[1], t[0] + t[2], t[1] + t[3], 0xFF1B2230);
               int y = t[1] + t[3] - 14;
               ctx.fill(t[0] + 6, y, t[0] + t[2] - 6, y + 10, 0xB0000000);
               for (int i = 0; i < 9; i++) {
                  ctx.fill(t[0] + 7 + i * ((t[2] - 14) / 9), y + 1, t[0] + 6 + (i + 1) * ((t[2] - 14) / 9), y + 9, i == 2 ? 0x60FFFFFF : 0x30FFFFFF);
               }

               for (int i = 0; i < 5; i++) {
                  MenuShell.rnd(ctx, t[0] + 6 + i * 6, y - 8, 5, 5, 0xFFE0384A);
                  MenuShell.rnd(ctx, t[0] + t[2] - 34 + i * 6, y - 8, 5, 5, 0xFFC9884B);
               }
            }));
            tw = 96;
            th = 56;
         }
      }

      return new Set(tiles, cur, tw, th);
   }

   // --- drawing helpers -------------------------------------------------------------------------------

   /** One glass button, with the button settings changed by `tweak` while it is drawn (then put back). */
   private static void button(GuiGraphics ctx, int[] t, float hover, Runnable tweak) {
      int c = MenuTheme.btnColor;
      int o = MenuTheme.btnOpacity;
      int r = MenuTheme.btnRound;
      int b = MenuTheme.btnBorder;
      int g = MenuTheme.btnGrow;
      int a = MenuTheme.btnAnim;
      tweak.run();
      ctx.fill(t[0], t[1], t[0] + t[2], t[1] + t[3], 0xFF1A1D26);
      int bw = t[2] - 20;
      int bh = 14;
      int bx = t[0] + 10;
      int by = t[1] + (t[3] - bh) / 2;
      MenuTheme.drawGlass(ctx, bx, by, bw, bh, hover, true, false, 1.0F);
      ctx.drawCenteredString(font(), "Button", bx + bw / 2, by + 3, 0xFFFFFFFF);
      MenuTheme.btnColor = c;
      MenuTheme.btnOpacity = o;
      MenuTheme.btnRound = r;
      MenuTheme.btnBorder = b;
      MenuTheme.btnGrow = g;
      MenuTheme.btnAnim = a;
   }

   private static void sampleButton(GuiGraphics ctx, int[] t, String text, int rim) {
      ctx.fill(t[0], t[1], t[0] + t[2], t[1] + t[3], 0xFF1A1D26);
      int bw = t[2] - 14;
      int bx = t[0] + 7;
      int by = t[1] + (t[3] - 14) / 2;
      MenuTheme.drawGlass(ctx, bx, by, bw, 14, 0.0F, true, true, 1.0F);
      ctx.drawCenteredString(font(), text, bx + bw / 2, by + 3, 0xFFFFFFFF);
   }

   private static void nameMock(GuiGraphics ctx, int[] t, boolean icons) {
      ctx.fill(t[0], t[1], t[0] + t[2], t[1] + t[3], 0xFF1B2230);
      String[] names = {"Owner", "Admin", "Media"};
      int[] cols = {0xFFFF5A5A, 0xFFFFB347, 0xFF7C9CFF};
      for (int i = 0; i < 3; i++) {
         String s = (icons ? "★ " : "") + names[i];
         ctx.drawString(font(), s, t[0] + 6, t[1] + 4 + i * 9, cols[i], false);
      }
   }

   private static void inventoryMock(GuiGraphics ctx, int[] t, boolean logo) {
      ctx.fill(t[0], t[1], t[0] + t[2], t[1] + t[3], 0xFF1B2230);
      int x = t[0] + 14;
      int y = t[1] + 6;
      MenuShell.rnd(ctx, x, y, t[2] - 28, t[3] - 12, 0xFFC6C6C6);
      for (int r = 0; r < 3; r++) {
         for (int c = 0; c < 9; c++) {
            ctx.fill(x + 3 + c * ((t[2] - 34) / 9), y + 14 + r * 8, x + 2 + (c + 1) * ((t[2] - 34) / 9), y + 21 + r * 8, 0xFF8B8B8B);
         }
      }

      if (logo) {
         MenuShell.rnd(ctx, x + t[2] - 28 - 12, y + t[3] - 12 - 11, 9, 9, MenuTheme.accent() | 0xFF000000);
         ctx.drawString(font(), "A", x + t[2] - 28 - 10, y + t[3] - 12 - 10, 0xFFFFFFFF, false);
      }
   }

   /** A mini title screen: vanilla (stone buttons) or Astra (sky, glass buttons) with optional wardrobe card and snow. */
   private static void titleMock(GuiGraphics ctx, int[] t, boolean astra, boolean card, boolean snow) {
      if (astra) {
         ctx.enableScissor(t[0], t[1], t[0] + t[2], t[1] + t[3]);
         com.astra.compat.Gui.push(ctx);
         com.astra.compat.Gui.translate(ctx, t[0], t[1]);
         com.astra.AuroraScene.render(ctx, t[2], t[3]);
         com.astra.compat.Gui.pop(ctx);
         ctx.disableScissor();
      } else {
         ctx.fill(t[0], t[1], t[0] + t[2], t[1] + t[3], 0xFF4B3A2A);
      }

      int bw = card ? t[2] * 45 / 100 : t[2] * 56 / 100;
      int bx = card ? t[0] + t[2] * 12 / 100 : t[0] + (t[2] - bw) / 2;
      for (int i = 0; i < 3; i++) {
         int by = t[1] + t[3] * 34 / 100 + i * 9;
         if (astra) {
            MenuTheme.drawGlass(ctx, bx, by, bw, 7, 0.0F, true, false, 1.0F);
            if (snow) {
               ctx.fill(bx + 1, by - 1, bx + bw - 1, by, 0xFFFFFFFF);
            }
         } else {
            ctx.fill(bx, by, bx + bw, by + 7, 0xFF6C6C6C);
            ctx.fill(bx + 1, by + 1, bx + bw - 1, by + 6, 0xFF8B8B8B);
         }
      }

      if (card) {
         int cx = t[0] + t[2] * 62 / 100;
         MenuShell.rnd(ctx, cx, t[1] + t[3] * 24 / 100, t[2] * 28 / 100, t[3] * 60 / 100, 0x70101826);
         MenuShell.rnd(ctx, cx + 8, t[1] + t[3] * 30 / 100, 8, 8, 0xFFCFA37E);
         ctx.fill(cx + 8, t[1] + t[3] * 30 / 100 + 8, cx + 16, t[1] + t[3] * 30 / 100 + 20, 0xFF3D6FB5);
         MenuTheme.drawGlass(ctx, cx + 3, t[1] + t[3] * 24 / 100 + t[3] * 60 / 100 - 10, t[2] * 28 / 100 - 6, 7, 0.0F, true, false, 1.0F);
      }

      if (snow) {
         for (int i = 0; i < 9; i++) {
            int sx = t[0] + (i * 37 + 11) % Math.max(1, t[2] - 2);
            int sy = t[1] + (i * 23 + 5) % Math.max(1, t[3] - 2);
            ctx.fill(sx, sy, sx + 1, sy + 1, 0xFFFFFFFF);
         }
      }
   }

   /** A mini pause menu: buttons in a column, "Disconnect" on top or at the bottom, optionally with the wardrobe card. */
   private static void pauseMock(GuiGraphics ctx, int[] t, boolean disconnectUp, boolean card) {
      ctx.fill(t[0], t[1], t[0] + t[2], t[1] + t[3], 0xFF161922);
      int bw = card ? t[2] * 46 / 100 : t[2] * 56 / 100;
      int bx = card ? t[0] + t[2] * 10 / 100 : t[0] + (t[2] - bw) / 2;
      String[] order = disconnectUp ? new String[]{"Disconnect", "Options", "Mods"} : new String[]{"Mods", "Options", "Disconnect"};
      for (int i = 0; i < 3; i++) {
         int by = t[1] + t[3] * 24 / 100 + i * 11;
         MenuTheme.drawGlass(ctx, bx, by, bw, 9, 0.0F, true, order[i].equals("Disconnect"), 1.0F);
         ctx.drawCenteredString(font(), order[i], bx + bw / 2, by + 1, 0xFFFFFFFF);
      }

      if (card) {
         int cx = t[0] + t[2] * 62 / 100;
         MenuShell.rnd(ctx, cx, t[1] + t[3] * 16 / 100, t[2] * 28 / 100, t[3] * 64 / 100, 0x70101826);
         MenuShell.rnd(ctx, cx + 8, t[1] + t[3] * 24 / 100, 8, 8, 0xFFCFA37E);
         ctx.fill(cx + 8, t[1] + t[3] * 24 / 100 + 8, cx + 16, t[1] + t[3] * 24 / 100 + 20, 0xFF3D6FB5);
      }
   }
}
