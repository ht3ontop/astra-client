package com.astra.studio.ui;

import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.online.OnlineCosmetics;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Util;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2f;

public final class Theme {
   public static int PANEL = -234025453;
   public static int PANEL_EDGE = -14276042;
   public static int SIDEBAR = -15592421;
   public static int ITEM_HOVER = -15000024;
   public static int ITEM_SELECTED = -14539210;
   public static int CARD = -15263197;
   public static int CARD_HOVER = -14670798;
   public static int CARD_EDGE = -14012611;
   public static int PREVIEW_TOP = -15789800;
   public static int PREVIEW_BOTTOM = -16316404;
   public static int FIELD = -15263197;
   public static boolean SHADOWS = true;
   public static int ACCENT_A = -7643914;
   public static int ACCENT_B = -1292135;
   public static int ACCENT_SOFT = -3885571;
   public static final int TEXT = -920842;
   public static final int TEXT_DIM = -6511697;
   public static final int TEXT_MUTED = -10525067;
   public static final int WARN = -680437;
   public static final int DANGER = -1096636;
   public static final int[][] ACCENT_PRESETS = new int[][]{
      {-7643914, -1292135},
      {-12877066, -14494738},
      {-15681151, -13773633},
      {-8074218, -14498466},
      {-1096636, -429290},
      {-680437, -139193},
      {-1292135, -154449},
      {-7035976, -920071}
   };
   public static float GLASS = 0.0F;
   public static final int WINDOW_CUT = 10;
   public static int CORNERS = 0;
   public static boolean legacyForTest;
   private static final int CORNER = 64;
   private static final int BAND = 1024;
   private static final int FILL_TL = 0;
   private static final int FILL_BR = 1;
   private static final int LINE_TL = 2;
   private static final int LINE_BR = 3;
   private static Identifier cornerTex;
   private static final int PILL_MAX = 24;
   private static final int PILL_ROWS = 300;
   private static Identifier pillTex;
   private static final int RMAX = 16;
   private static final int ROUND_ROWS = 136;
   private static Identifier roundTex;
   private static Identifier arcTex;
   public static final int ONLINE = -10493830;

   public static void apply(ModConfig c) {
      CORNERS = Math.max(0, Math.min(2, c.cornerStyle));
      ACCENT_A = 0xFF000000 | c.accentA;
      ACCENT_B = 0xFF000000 | c.accentB;
      ACCENT_SOFT = lerpColor(ACCENT_A, -1, 0.55F);
      applyLook(c.look, c.panelOpacity);
      GLASS = c.glassOn ? Math.max(0.1F, Math.min(1.0F, c.glassStrength)) : 0.0F;
      if (GLASS > 0.0F) {
         float keep = 1.0F - 0.25F * GLASS;
         PANEL = scaleAlpha(PANEL, keep);
         SIDEBAR = scaleAlpha(SIDEBAR, keep);
         CARD = scaleAlpha(CARD, keep);
         CARD_HOVER = scaleAlpha(CARD_HOVER, keep);
         PREVIEW_TOP = scaleAlpha(PREVIEW_TOP, keep);
         PREVIEW_BOTTOM = scaleAlpha(PREVIEW_BOTTOM, keep);
      }
   }

   private static int[] saved;

   /**
    * The new menu look (Glass / Graphite) for the studio screens: round corners and the new colours while one
    * frame is drawn; {@link #popLab} puts the studio's own settings back.
    */
   public static void pushLab() {
      if (saved != null || !com.astra.gui.lab.Lab.on()) {
         return;
      }

      saved = new int[]{PANEL, PANEL_EDGE, SIDEBAR, ITEM_HOVER, ITEM_SELECTED, CARD, CARD_HOVER, CARD_EDGE, PREVIEW_TOP, PREVIEW_BOTTOM, FIELD,
         ACCENT_A, ACCENT_B, ACCENT_SOFT, CORNERS, Float.floatToIntBits(GLASS), SHADOWS ? 1 : 0};
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      CORNERS = 2;
      PANEL = Math.max(0xDC, d.window >>> 24) << 24 | d.window & 0xFFFFFF;
      PANEL_EDGE = d.windowLine;
      SIDEBAR = d.panel;
      ITEM_HOVER = d.cardHover;
      ITEM_SELECTED = d.selected;
      CARD = d.card;
      CARD_HOVER = d.cardHover;
      CARD_EDGE = d.cardLine;
      PREVIEW_TOP = d.panel;
      PREVIEW_BOTTOM = d.panelLow;
      FIELD = d.control;
      ACCENT_A = 0xFF000000 | d.accent;
      ACCENT_B = lerpColor(ACCENT_A, 0xFFFFFFFF, 0.25F);
      ACCENT_SOFT = lerpColor(ACCENT_A, -1, 0.55F);
      GLASS = 0.0F;
      SHADOWS = true;
   }

   public static void popLab() {
      if (saved == null) {
         return;
      }

      int[] v = saved;
      saved = null;
      PANEL = v[0];
      PANEL_EDGE = v[1];
      SIDEBAR = v[2];
      ITEM_HOVER = v[3];
      ITEM_SELECTED = v[4];
      CARD = v[5];
      CARD_HOVER = v[6];
      CARD_EDGE = v[7];
      PREVIEW_TOP = v[8];
      PREVIEW_BOTTOM = v[9];
      FIELD = v[10];
      ACCENT_A = v[11];
      ACCENT_B = v[12];
      ACCENT_SOFT = v[13];
      CORNERS = v[14];
      GLASS = Float.intBitsToFloat(v[15]);
      SHADOWS = v[16] == 1;
   }

   private static int scaleAlpha(int color, float factor) {
      int a = Math.round((color >>> 24) * factor);
      return Math.max(0, Math.min(255, a)) << 24 | color & 16777215;
   }

   public static void glass(GuiGraphics ctx, int x1, int y1, int x2, int y2, boolean hover) {
      if (!(GLASS <= 0.0F)) {
         int c = cut(x2 - x1, y2 - y1);
         shimmer(ctx, x1, y1, x2, y2, c, 0.5F, 0.16F, 24);
         shine(ctx, x1, y1, x2, y2, c, hover);
      }
   }

   public static void shine(GuiGraphics ctx, int x1, int y1, int x2, int y2, boolean hover) {
      shine(ctx, x1, y1, x2, y2, cut(x2 - x1, y2 - y1), hover);
   }

   private static void glass(GuiGraphics ctx, int x1, int y1, int x2, int y2, int cut, float part, float strength, boolean hover) {
      shimmer(ctx, x1, y1, x2, y2, cut, part, strength, 400);
      shine(ctx, x1, y1, x2, y2, cut, hover);
   }

   private static void shimmer(GuiGraphics ctx, int x1, int y1, int x2, int y2, int cut, float part, float strength, int maxH) {
      float s = GLASS;
      if (!(s <= 0.0F)) {
         int w = x2 - x1;
         int h = y2 - y1;
         if (w >= 6 && h >= 6) {
            int c = CORNERS == 1 ? 0 : Math.min(cut, Math.min(w, h) / 2);
            int top = Math.round(255.0F * strength * s);
            int hh = Math.max(3, Math.min(maxH, Math.round(h * part)));
            if (hh > 2) {
               int a = Math.round(top * (1.0F - 2.0F / hh));
               ctx.fillGradient(x1 + 1 + leftInset(2, c), y1 + 2, x2 - 1 - rightInset(2, c), y1 + hh, a << 24 | 16777215, 16777215);
            }

            int edge = Math.min(255, Math.round(top * 1.7F));
            ctx.fill(x1 + 1 + leftInset(1, c), y1 + 1, x2 - 1 - rightInset(1, c), y1 + 2, edge << 24 | 16777215);
         }
      }
   }

   private static void shine(GuiGraphics ctx, int x1, int y1, int x2, int y2, int cut, boolean hover) {
      if (hover && !(GLASS <= 0.0F)) {
         int w = x2 - x1;
         int h = y2 - y1;
         if (w >= 8 && h >= 8) {
            int c = CORNERS == 1 ? 0 : Math.min(cut, Math.min(w, h) / 2);
            float tt = (float)(Util.getMillis() % 1600L) / 1600.0F;
            int band = Math.max(14, Math.min(44, w / 4));
            int bx = x1 - band + Math.round(tt * (w + band));
            int ga = Math.min(255, Math.round(56.0F * GLASS));
            ctx.enableScissor(x1 + 1, y1 + Math.max(1, c), x2 - 1, y2 - Math.max(1, c));
            hGradient(ctx, bx, y1, bx + band / 2, y2, 16777215, ga << 24 | 16777215);
            hGradient(ctx, bx + band / 2, y1, bx + band, y2, ga << 24 | 16777215, 16777215);
            ctx.disableScissor();
         }
      }
   }

   private static int leftInset(int i, int c) {
      if (i < c && CORNERS != 1) {
         return CORNERS == 2 ? inset(c, i) : c - i;
      } else {
         return 0;
      }
   }

   private static int rightInset(int i, int c) {
      return i < c && CORNERS == 2 ? inset(c, i) : 0;
   }

   public static int[] lookColors(ModConfig current, ModConfig.Look look) {
      applyLook(look, current.panelOpacity);
      int[] out = new int[]{PANEL, PANEL_EDGE, SIDEBAR, CARD, ITEM_SELECTED};
      applyLook(current.look, current.panelOpacity);
      return out;
   }

   private static void applyLook(ModConfig.Look look, float o) {
      float inner = 0.45F + 0.55F * o;
      switch (look) {
         case MODERN:
            PANEL = withAlpha(-15921645, o);
            PANEL_EDGE = -14276042;
            SIDEBAR = withAlpha(-15592421, inner);
            ITEM_HOVER = withAlpha(-15000024, inner);
            ITEM_SELECTED = withAlpha(-14539210, Math.max(inner, 0.8F));
            CARD = withAlpha(-15263197, inner);
            CARD_HOVER = withAlpha(-14670798, inner);
            CARD_EDGE = -14012611;
            PREVIEW_TOP = withAlpha(-15789800, inner);
            PREVIEW_BOTTOM = withAlpha(-16316404, inner);
            FIELD = withAlpha(-15263197, inner);
            SHADOWS = true;
            break;
         case GLASS:
            PANEL = withAlpha(-15459541, o * 0.7F);
            PANEL_EDGE = 1442840575;
            SIDEBAR = withAlpha(-14800832, inner * 0.55F);
            ITEM_HOVER = 822083583;
            ITEM_SELECTED = 1224736767;
            CARD = withAlpha(-14537658, inner * 0.55F);
            CARD_HOVER = withAlpha(-13418401, inner * 0.65F);
            CARD_EDGE = 1090519039;
            PREVIEW_TOP = withAlpha(-15854814, inner * 0.55F);
            PREVIEW_BOTTOM = withAlpha(-16315886, inner * 0.6F);
            FIELD = withAlpha(-14800832, inner * 0.6F);
            SHADOWS = true;
            break;
         case FLAT:
            PANEL = withAlpha(-15197921, o);
            PANEL_EDGE = withAlpha(-15197921, o);
            SIDEBAR = withAlpha(-14803162, inner);
            ITEM_HOVER = withAlpha(-14144973, inner);
            ITEM_SELECTED = withAlpha(-13684420, Math.max(inner, 0.8F));
            CARD = withAlpha(-14539989, inner);
            CARD_HOVER = withAlpha(-13947593, inner);
            CARD_EDGE = withAlpha(-14539989, inner);
            PREVIEW_TOP = withAlpha(-15263714, inner);
            PREVIEW_BOTTOM = withAlpha(-15263714, inner);
            FIELD = withAlpha(-14539989, inner);
            SHADOWS = false;
      }
   }

   public static Integer parseHex(String text) {
      String t = text.trim();
      if (t.startsWith("#")) {
         t = t.substring(1);
      }

      return !t.matches("[0-9a-fA-F]{6}") ? null : 0xFF000000 | Integer.parseInt(t, 16);
   }

   public static int partnerColor(int color) {
      return lerpColor(color, -1, 0.35F);
   }

   public static int lerpColor(int a, int b, float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      int aa = a >>> 24;
      int ar = a >> 16 & 0xFF;
      int ag = a >> 8 & 0xFF;
      int ab = a & 0xFF;
      int ba = b >>> 24;
      int br = b >> 16 & 0xFF;
      int bg = b >> 8 & 0xFF;
      int bb = b & 0xFF;
      return (int)(aa + (ba - aa) * t) << 24 | (int)(ar + (br - ar) * t) << 16 | (int)(ag + (bg - ag) * t) << 8 | (int)(ab + (bb - ab) * t);
   }

   public static int withAlpha(int color, float alpha) {
      int a = (int)((color >>> 24) * Math.max(0.0F, Math.min(1.0F, alpha)));
      return a << 24 | color & 16777215;
   }

   public static int accent(float t) {
      return lerpColor(ACCENT_A, ACCENT_B, t);
   }

   public static int cut(int w, int h) {
      return Math.max(2, Math.min(6, Math.min(w, h) / 5));
   }

   public static void round(GuiGraphics ctx, int x1, int y1, int x2, int y2, int color) {
      int c = cut(x2 - x1, y2 - y1);
      chamfer(ctx, x1, y1, x2, y2, c, color);
      int w = x2 - x1;
      int h = y2 - y1;
      if (GLASS > 0.0F && color >>> 24 != 0 && w >= 12 && h >= 10 && w <= 900 && h <= 400) {
         shimmer(ctx, x1, y1, x2, y2, c, 0.5F, 0.16F, 24);
      }
   }

   public static void chamfer(GuiGraphics ctx, int x1, int y1, int x2, int y2, int cut, int color) {
      int w = x2 - x1;
      int h = y2 - y1;
      if (w > 0 && h > 0) {
         cut = Math.min(cut, Math.min(w, h) / 2);
         if (CORNERS == 1) {
            ctx.fill(x1, y1, x2, y2, color);
         } else if (CORNERS == 2) {
            roundFill(ctx, x1, y1, x2, y2, cut, color, true, true);
         } else if (cut <= 0) {
            ctx.fill(x1, y1, x2, y2, color);
         } else if (cut <= 64 && w <= 1024 && !legacyForTest) {
            band(ctx, x1, y1, w, cut, 0, color);
            ctx.fill(x1, y1 + cut, x2, y2 - cut, color);
            band(ctx, x1, y2 - cut, w, cut, 1, color);
         } else {
            for (int i = 0; i < cut; i++) {
               ctx.fill(x1 + cut - i, y1 + i, x2, y1 + i + 1, color);
               ctx.fill(x1, y2 - 1 - i, x2 - (cut - i), y2 - i, color);
            }

            ctx.fill(x1, y1 + cut, x2, y2 - cut, color);
         }
      }
   }

   private static Identifier corners() {
      if (cornerTex == null) {
         int n = 64;
         int t = 1024;
         NativeImage img = new NativeImage(t, n * 4, true);

         for (int y = 0; y < n; y++) {
            for (int x = 0; x < t; x++) {
               img.setPixel(x, y, x + y >= n ? -1 : 0);
               img.setPixel(x, n + y, x + y <= t - 2 ? -1 : 0);
               img.setPixel(x, 2 * n + y, x + y == n ? -1 : 0);
               img.setPixel(x, 3 * n + y, x + y == t - 2 ? -1 : 0);
            }
         }

         Identifier id = Identifier.fromNamespaceAndPath("astrax", "ui/corners");
         Minecraft.getInstance().getTextureManager().register(id, Compat.previewTexture("ui corners", img));
         cornerTex = id;
      }

      return cornerTex;
   }

   private static void band(GuiGraphics ctx, int x, int y, int w, int cut, int part, int color) {
      int n = 64;
      int t = 1024;
      int u = part != 0 && part != 2 ? t - w : 0;

      int v = switch (part) {
         case 0 -> n - cut;
         case 1 -> n;
         case 2 -> 3 * n - cut;
         default -> 3 * n;
      };
      ctx.blit(RenderPipelines.GUI_TEXTURED, corners(), x, y, u, v, w, cut, w, cut, t, 4 * n, color);
   }

   private static Identifier pills() {
      if (pillTex == null) {
         NativeImage img = new NativeImage(64, 300, true);

         for (int n = 1; n <= 24; n++) {
            int row0 = (n - 1) * n / 2;
            int c = (n + 1) / 2;
            float r = n / 2.0F;

            for (int i = 0; i < n; i++) {
               float d = r - (i + 0.5F);
               int inset = Math.round(r - (float)Math.sqrt(Math.max(0.0F, r * r - d * d)));

               for (int x = 0; x < c; x++) {
                  img.setPixel(x, row0 + i, x >= inset ? -1 : 0);
                  img.setPixel(32 + x, row0 + i, x < c - inset ? -1 : 0);
               }
            }
         }

         Identifier id = Identifier.fromNamespaceAndPath("astrax", "ui/pills");
         Minecraft.getInstance().getTextureManager().register(id, Compat.previewTexture("ui pills", img));
         pillTex = id;
      }

      return pillTex;
   }

   public static boolean pill(GuiGraphics ctx, int x1, int y1, int x2, int y2, int color) {
      StudioText.fill(ctx, x1, y1, x2, y2, color);
      int w = x2 - x1;
      int n = y2 - y1;
      int c = (n + 1) / 2;
      if (!legacyForTest && n > 0 && n <= 24 && w >= n && w >= 2 * c) {
         int v = (n - 1) * n / 2;
         Identifier tex = pills();
         ctx.blit(RenderPipelines.GUI_TEXTURED, tex, x1, y1, 0.0F, v, c, n, c, n, 64, 300, color);
         if (w > 2 * c) {
            ctx.fill(x1 + c, y1, x2 - c, y2, color);
         }

         ctx.blit(RenderPipelines.GUI_TEXTURED, tex, x2 - c, y1, 32.0F, v, c, n, c, n, 64, 300, color);
         return true;
      } else {
         return false;
      }
   }

   public static void outline(GuiGraphics ctx, int x1, int y1, int x2, int y2, int color) {
      chamferOutline(ctx, x1, y1, x2, y2, cut(x2 - x1, y2 - y1), color, color);
   }

   public static void accentOutline(GuiGraphics ctx, int x1, int y1, int x2, int y2, float alpha) {
      chamferOutline(ctx, x1, y1, x2, y2, cut(x2 - x1, y2 - y1), withAlpha(ACCENT_A, alpha), withAlpha(ACCENT_B, alpha));
   }

   public static void chamferOutline(GuiGraphics ctx, int x1, int y1, int x2, int y2, int cut, int left, int right) {
      cut = Math.min(cut, Math.min(x2 - x1, y2 - y1) / 2);
      if (CORNERS != 1 && (CORNERS != 2 || cut > 1)) {
         if (CORNERS == 2) {
            roundOutline(ctx, x1, y1, x2, y2, cut, left, right);
         } else {
            hGradient(ctx, x1 + cut, y1, x2, y1 + 1, left, right);
            hGradient(ctx, x1, y2 - 1, x2 - cut, y2, left, right);
            ctx.fill(x1, y1 + cut, x1 + 1, y2 - 1, left);
            ctx.fill(x2 - 1, y1 + 1, x2, y2 - cut, right);
            if (cut > 1) {
               if (cut <= 64 && !legacyForTest) {
                  band(ctx, x1, y1, cut, cut, 2, left);
                  band(ctx, x2 - cut, y2 - cut, cut, cut, 3, right);
               } else {
                  for (int i = 1; i < cut; i++) {
                     ctx.fill(x1 + cut - i, y1 + i, x1 + cut - i + 1, y1 + i + 1, left);
                     ctx.fill(x2 - cut + i - 1, y2 - 1 - i, x2 - cut + i, y2 - i, right);
                  }
               }
            }
         }
      } else {
         hGradient(ctx, x1, y1, x2, y1 + 1, left, right);
         hGradient(ctx, x1, y2 - 1, x2, y2, left, right);
         ctx.fill(x1, y1 + 1, x1 + 1, y2 - 1, left);
         ctx.fill(x2 - 1, y1 + 1, x2, y2 - 1, right);
      }
   }

   public static void windowShadow(GuiGraphics ctx, int x1, int y1, int x2, int y2) {
      if (SHADOWS) {
         for (int i = 4; i >= 1; i--) {
            chamfer(ctx, x1 - i, y1 - i + 3, x2 + i, y2 + i + 3, 10 + i, 369098752);
         }
      }
   }

   public static void window(GuiGraphics ctx, int x1, int y1, int x2, int y2, int headerH) {
      int c = 10;
      if (CORNERS != 0) {
         otherWindow(ctx, x1, y1, x2, y2, headerH, c);
         glass(ctx, x1, y1, x2, y2, c, 0.3F, 0.07F, false);
      } else {
         chamfer(ctx, x1, y1, x2, y2, c, PANEL);
         int band = withAlpha(-1, 0.035F);
         if (headerH >= c && x2 - x1 <= 1024 && !legacyForTest) {
            band(ctx, x1, y1, x2 - x1, c, 0, band);
         } else {
            for (int i = 0; i < c && i < headerH; i++) {
               ctx.fill(x1 + c - i, y1 + i, x2, y1 + i + 1, band);
            }
         }

         if (headerH > c) {
            ctx.fill(x1, y1 + c, x2, y1 + headerH, band);
         }

         hGradient(ctx, x1, y1 + headerH, x2, y1 + headerH + 1, withAlpha(ACCENT_A, 0.9F), withAlpha(ACCENT_B, 0.05F));
         int arm = 34;

         for (int i = 0; i < c; i++) {
            ctx.fill(x1 + c - i - 1, y1 + i, x1 + c - i + 1, y1 + i + 1, ACCENT_A);
            ctx.fill(x2 - c + i - 1, y2 - 1 - i, x2 - c + i + 1, y2 - i, ACCENT_B);
         }

         hGradient(ctx, x1 + c, y1, x1 + c + arm, y1 + 2, ACCENT_A, withAlpha(ACCENT_A, 0.0F));
         ctx.fillGradient(x1, y1 + c, x1 + 2, y1 + c + arm, ACCENT_A, withAlpha(ACCENT_A, 0.0F));
         hGradient(ctx, x2 - c - arm, y2 - 2, x2 - c, y2, withAlpha(ACCENT_B, 0.0F), ACCENT_B);
         ctx.fillGradient(x2 - 2, y2 - c - arm, x2, y2 - c, withAlpha(ACCENT_B, 0.0F), ACCENT_B);
         glass(ctx, x1, y1, x2, y2, c, 0.3F, 0.07F, false);
      }
   }

   private static void otherWindow(GuiGraphics ctx, int x1, int y1, int x2, int y2, int headerH, int c) {
      boolean round = CORNERS == 2;
      int r = round ? c : 0;
      chamfer(ctx, x1, y1, x2, y2, c, PANEL);
      int band = withAlpha(-1, 0.035F);
      if (round) {
         roundFill(ctx, x1, y1, x2, y1 + Math.max(headerH, r), r, band, true, false);
      } else {
         ctx.fill(x1, y1, x2, y1 + headerH, band);
      }

      hGradient(ctx, x1, y1 + headerH, x2, y1 + headerH + 1, withAlpha(ACCENT_A, 0.9F), withAlpha(ACCENT_B, 0.05F));
      int arm = 34;
      if (round) {
         roundOutline(ctx, x1, y1, x2, y2, r, withAlpha(ACCENT_A, 0.55F), withAlpha(ACCENT_B, 0.55F));
      } else {
         ctx.fill(x1, y1, x1 + 2, y1 + 2, ACCENT_A);
         ctx.fill(x2 - 2, y2 - 2, x2, y2, ACCENT_B);
         int s = round ? r : 2;
         hGradient(ctx, x1 + s, y1, x1 + s + arm, y1 + 2, ACCENT_A, withAlpha(ACCENT_A, 0.0F));
         ctx.fillGradient(x1, y1 + s, x1 + 2, y1 + s + arm, ACCENT_A, withAlpha(ACCENT_A, 0.0F));
         hGradient(ctx, x2 - s - arm, y2 - 2, x2 - s, y2, withAlpha(ACCENT_B, 0.0F), ACCENT_B);
         ctx.fillGradient(x2 - 2, y2 - s - arm, x2, y2 - s, withAlpha(ACCENT_B, 0.0F), ACCENT_B);
      }
   }

   private static int rowOffset(int r) {
      return (r - 1) * r / 2;
   }

   private static int arcOffset(int r) {
      return (r - 1) * r / 2;
   }

   private static Identifier roundTexture() {
      if (roundTex == null) {
         NativeImage img = new NativeImage(1024, 272, true);

         for (int r = 1; r <= 16; r++) {
            for (int i = 0; i < r; i++) {
               int in = inset(r, i);

               for (int x = 0; x < 1024; x++) {
                  int on = x >= in && x <= 1023 - in ? -1 : 0;
                  img.setPixel(x, rowOffset(r) + i, on);
                  img.setPixel(x, 136 + rowOffset(r) + (r - 1 - i), on);
               }
            }
         }

         Identifier id = Identifier.fromNamespaceAndPath("astrax", "ui/round");
         Minecraft.getInstance().getTextureManager().register(id, Compat.previewTexture("ui round", img));
         roundTex = id;
      }

      return roundTex;
   }

   private static Identifier arcTexture() {
      if (arcTex == null) {
         NativeImage img = new NativeImage(64, 136, true);

         for (int y = 0; y < 136; y++) {
            for (int x = 0; x < 64; x++) {
               img.setPixel(x, y, 0);
            }
         }

         for (int r = 1; r <= 16; r++) {
            int v = arcOffset(r);

            for (int i = 0; i < r; i++) {
               int from = inset(r, i);
               int to = Math.max(from + 1, i == 0 ? r : inset(r, i - 1));

               for (int x = from; x < to; x++) {
                  img.setPixel(x, v + i, -1);
                  img.setPixel(16 + r - 1 - x, v + i, -1);
                  img.setPixel(32 + x, v + r - 1 - i, -1);
                  img.setPixel(48 + r - 1 - x, v + r - 1 - i, -1);
               }
            }
         }

         Identifier id = Identifier.fromNamespaceAndPath("astrax", "ui/arcs");
         Minecraft.getInstance().getTextureManager().register(id, Compat.previewTexture("ui arcs", img));
         arcTex = id;
      }

      return arcTex;
   }

   private static void roundBlit(GuiGraphics ctx, int x, int y, int u, int v, int w, int h, int color) {
      ctx.blit(RenderPipelines.GUI_TEXTURED, roundTexture(), x, y, u, v, w, h, w, h, 1024, 272, color);
   }

   private static void arcBlit(GuiGraphics ctx, int x, int y, int u, int v, int r, int color) {
      ctx.blit(RenderPipelines.GUI_TEXTURED, arcTexture(), x, y, u, v, r, r, r, r, 64, 136, color);
   }

   private static int inset(int r, int i) {
      float dy = r - i - 0.5F;
      float dx = (float)Math.sqrt(Math.max(0.0F, r * r - dy * dy));
      return Math.round(r - dx);
   }

   public static void roundFill(GuiGraphics ctx, int x1, int y1, int x2, int y2, int r, int color, boolean top, boolean bottom) {
      StudioText.fill(ctx, x1, y1, x2, y2, color);
      r = Math.max(0, Math.min(r, Math.min(x2 - x1, y2 - y1) / 2));
      int w = x2 - x1;
      if (r >= 1 && r <= 16 && w <= 1024 && !legacyForTest) {
         int wl = w / 2;
         int wr = w - wl;
         int v = rowOffset(r);
         if (top) {
            roundBlit(ctx, x1, y1, 0, v, wl, r, color);
            roundBlit(ctx, x1 + wl, y1, 1024 - wr, v, wr, r, color);
         }

         ctx.fill(x1, y1 + (top ? r : 0), x2, y2 - (bottom ? r : 0), color);
         if (bottom) {
            roundBlit(ctx, x1, y2 - r, 0, 136 + v, wl, r, color);
            roundBlit(ctx, x1 + wl, y2 - r, 1024 - wr, 136 + v, wr, r, color);
         }
      } else {
         for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            if (top) {
               ctx.fill(x1 + in, y1 + i, x2 - in, y1 + i + 1, color);
            }

            if (bottom) {
               ctx.fill(x1 + in, y2 - 1 - i, x2 - in, y2 - i, color);
            }
         }

         ctx.fill(x1, y1 + (top ? r : 0), x2, y2 - (bottom ? r : 0), color);
      }
   }

   public static void roundOutline(GuiGraphics ctx, int x1, int y1, int x2, int y2, int r, int left, int right) {
      r = Math.max(0, Math.min(r, Math.min(x2 - x1, y2 - y1) / 2));
      hGradient(ctx, x1 + r, y1, x2 - r, y1 + 1, left, right);
      hGradient(ctx, x1 + r, y2 - 1, x2 - r, y2, left, right);
      ctx.fill(x1, y1 + r, x1 + 1, y2 - r, left);
      ctx.fill(x2 - 1, y1 + r, x2, y2 - r, right);
      if (r >= 1 && r <= 16 && !legacyForTest) {
         int v = arcOffset(r);
         arcBlit(ctx, x1, y1, 0, v, r, left);
         arcBlit(ctx, x2 - r, y1, 16, v, r, right);
         arcBlit(ctx, x1, y2 - r, 32, v, r, left);
         arcBlit(ctx, x2 - r, y2 - r, 48, v, r, right);
      } else {
         for (int i = 0; i < r; i++) {
            int from = inset(r, i);
            int to = Math.max(from + 1, i == 0 ? r : inset(r, i - 1));
            ctx.fill(x1 + from, y1 + i, x1 + to, y1 + i + 1, left);
            ctx.fill(x2 - to, y1 + i, x2 - from, y1 + i + 1, right);
            ctx.fill(x1 + from, y2 - 1 - i, x1 + to, y2 - i, left);
            ctx.fill(x2 - to, y2 - 1 - i, x2 - from, y2 - i, right);
         }
      }
   }

   public static void label(GuiGraphics ctx, Font tr, String text, int x, int y, int color) {
      ctx.fillGradient(x, y, x + 2, y + 8, ACCENT_A, ACCENT_B);
      if (StudioText.active()) {
         // new look: section headings in the bold menu font
         ctx.drawString(tr, net.minecraft.network.chat.Component.literal(text).withStyle(net.minecraft.ChatFormatting.BOLD), x + 6, y, color, false);
         return;
      }

      ctx.drawString(tr, text, x + 6, y, color, false);
   }

   public static void hGradient(GuiGraphics ctx, int x1, int y1, int x2, int y2, int left, int right) {
      int w = x2 - x1;
      int h = y2 - y1;
      if (w > 0 && h > 0) {
         if (legacyForTest) {
            int step = Math.max(1, w / 48);

            for (int x = x1; x < x2; x += step) {
               int xe = Math.min(x2, x + step);
               ctx.fill(x, y1, xe, y2, lerpColor(left, right, (x - x1 + (xe - x) / 2.0F) / w));
            }
         } else if (left == right) {
            ctx.fill(x1, y1, x2, y2, left);
         } else {
            ctx.pose().pushMatrix();
            ctx.pose().mul(new Matrix3x2f(0.0F, -1.0F, 1.0F, 0.0F, x1, y1));
            ctx.fillGradient(-h, 0, 0, w, left, right);
            ctx.pose().popMatrix();
         }
      }
   }

   public static void gradientText(GuiGraphics ctx, Font tr, String text, int x, int y, int left, int right) {
      if (StudioText.active()) {
         // new look: one bold word in the accent colour (letter by letter would space it out)
         ctx.drawString(tr, net.minecraft.network.chat.Component.literal(text).withStyle(net.minecraft.ChatFormatting.BOLD), x, y, left, false);
         return;
      }

      int total = Math.max(1, tr.width(text));
      int cx = x;

      for (int i = 0; i < text.length(); i++) {
         String ch = String.valueOf(text.charAt(i));
         ctx.drawString(tr, ch, cx, y, lerpColor(left, right, (float)(cx - x) / total), true);
         cx += tr.width(ch);
      }
   }

   public static void smallText(GuiGraphics ctx, Font tr, String text, float x, float y, int color, float scale, boolean shadow) {
      ctx.pose().pushMatrix();
      ctx.pose().translate(x, y);
      ctx.pose().scale(scale, scale);
      ctx.drawString(tr, text, 0, 0, color, shadow);
      ctx.pose().popMatrix();
   }

   public static int logoLabel(GuiGraphics ctx, Font tr, String sub, int sep, int py, float maxX, boolean hover) {
      float s = 0.75F;
      float x = sep + 6;
      int n = OnlineCosmetics.onlineCount();
      String num = n > 0 ? String.valueOf(n) : "";
      boolean showSub = x + 2.0F + tr.width(sub) * s < maxX;
      boolean showCount = n > 0 && x + 7.0F + tr.width(num + " online") * s < maxX;
      if (!showSub && !showCount) {
         return 0;
      } else {
         boolean both = showSub && showCount;
         ctx.fill(sep, both ? py + 7 : py + 9, sep + 1, both ? py + 23 : py + 20, withAlpha(-1, 0.18F));
         if (showSub) {
            smallText(ctx, tr, sub, x, both ? py + 8 : py + 12.5F, -6511697, s, false);
         }

         if (!showCount) {
            return 0;
         } else {
            float y = both ? py + 16.5F : py + 12.5F;
            int dot = Math.round(y) + 1;
            ctx.fill(sep + 6, dot, sep + 10, dot + 4, -10493830);
            smallText(ctx, tr, num, x + 7.0F, y, -10493830, s, false);
            smallText(ctx, tr, " online", x + 7.0F + tr.width(num) * s, y, hover ? -10493830 : -920842, s, false);
            return (int)Math.ceil(x + 7.0F + tr.width(num + " online") * s) + 3;
         }
      }
   }

   public static boolean overCount(double mx, double my, int sep, int right, int py) {
      return right > 0 && mx >= sep && mx < right && my >= py + 6 && my < py + 25;
   }

   public static String countTip() {
      return Lang.t("Right-click: who uses the mod?", "Rechtsklick: Wer benutzt die Mod?");
   }

   public static String ellipsize(Font tr, String text, int maxWidth) {
      if (tr.width(text) <= maxWidth) {
         return text;
      } else {
         String dots = "…";
         return tr.plainSubstrByWidth(text, Math.max(0, maxWidth - tr.width(dots))) + dots;
      }
   }

   public static float easeOut(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      return 1.0F - (1.0F - t) * (1.0F - t);
   }

   private Theme() {
   }
}
