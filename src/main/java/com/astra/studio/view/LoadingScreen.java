package com.astra.studio.view;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.ui.Backgrounds;
import com.astra.studio.ui.Theme;
import net.minecraft.client.gui.GuiGraphics;

public final class LoadingScreen {
   public static boolean active() {
      return ModConfig.get().loadingCustom && AccessControl.isAllowed();
   }

   public static int background(int vanilla) {
      return !active() ? vanilla : 0xFF000000 | ModConfig.get().loadingColor;
   }

   public static int logo(GuiGraphics ctx, int vanillaColor) {
      if (!active()) {
         return vanillaColor;
      } else {
         float alpha = (vanillaColor >>> 24) / 255.0F;
         drawImage(ctx, 0, 0, ctx.guiWidth(), ctx.guiHeight(), alpha);
         return ModConfig.get().loadingLogo ? vanillaColor : 0;
      }
   }

   public static void drawImage(GuiGraphics ctx, int x1, int y1, int x2, int y2, float alpha) {
      String name = ModConfig.get().loadingImage;
      if (name != null && !name.isEmpty() && !(alpha <= 0.004F)) {
         Backgrounds.Image img = Backgrounds.get(name);
         if (img != null) {
            Backgrounds.drawCover(ctx, img, x1, y1, x2 - x1, y2 - y1, Theme.withAlpha(-1, alpha));
            float darken = ModConfig.get().loadingDarken;
            if (darken > 0.005F) {
               ctx.fill(x1, y1, x2, y2, Theme.withAlpha(-16777216, darken * alpha));
            }
         }
      }
   }

   public static void preload() {
      ModConfig c = ModConfig.get();
      if (c.loadingCustom && c.loadingImage != null && !c.loadingImage.isEmpty()) {
         Backgrounds.get(c.loadingImage);
      }
   }

   public static boolean progressBar(GuiGraphics ctx, int x1, int y1, int x2, int y2, float alpha, float progress) {
      if (!active()) {
         return false;
      } else {
         drawBar(ctx, x1, y1, x2, y2, alpha, progress);
         return true;
      }
   }

   public static void drawBar(GuiGraphics ctx, int x1, int y1, int x2, int y2, float alpha, float progress) {
      int a = Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
      if (a > 1) {
         int cy = (y1 + y2) / 2;
         int h = Math.max(2, (y2 - y1) / 3);
         int ty1 = cy - h / 2 - 1;
         int ty2 = ty1 + h + 2;
         ctx.fill(x1, ty1, x2, ty2, Theme.withAlpha(-16777216, 0.45F * alpha));
         int fill = x1 + 1 + Math.round((x2 - x1 - 2) * Math.max(0.0F, Math.min(1.0F, progress)));
         if (fill > x1 + 1) {
            Theme.hGradient(ctx, x1 + 1, ty1 + 1, fill, ty2 - 1, Theme.withAlpha(Theme.ACCENT_A, alpha), Theme.withAlpha(Theme.ACCENT_B, alpha));
         }
      }
   }

   private LoadingScreen() {
   }
}
