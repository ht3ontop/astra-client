package com.astra.studio.view;

import net.fabricmc.loader.api.FabricLoader;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class QuietReload {
   private static float shown;
   private static final boolean OTHER_MOD = FabricLoader.getInstance().isModLoaded("rrls");
   public static int drawsForTest;

   public static boolean active() {
      return ModConfig.get().quietReload && AccessControl.isAllowed() && !OTHER_MOD;
   }

   public static boolean indicator() {
      return ModConfig.get().reloadIndicator;
   }

   public static void draw(GuiGraphics ctx, float progress) {
      if (indicator()) {
         shown = Math.max(0.0F, Math.min(1.0F, shown * 0.9F + progress * 0.1F));
         drawsForTest++;
         drawAt(ctx, ctx.guiWidth() - 6, 6, shown);
      }
   }

   public static void drawAt(GuiGraphics ctx, int x2, int y1, float progress) {
      if (com.astra.gui.lab.Lab.on() && !com.astra.gui.lab.Lab.drawing()) {
         try {
            com.astra.gui.StyleLoadingPill.drawLab(ctx, x2, y1, progress);
            return;
         } catch (RuntimeException e) {
            // too early for the new look: the plain card below
         }
      }

      Font font = Minecraft.getInstance().font;
      String text = Lang.t("Loading styles ...", "Styles laden ...");
      float sc = 0.75F;
      int bw = Math.max(90, Math.round(font.width(text) * sc) + 16);
      int x1 = x2 - bw;
      int y2 = y1 + 22;
      Theme.round(ctx, x1, y1, x2, y2, -804253160);
      Theme.smallText(ctx, font, text, x1 + 8, y1 + 4, -1512718, sc, false);
      int bx1 = x1 + 8;
      int bx2 = x2 - 8;
      int by = y2 - 7;
      ctx.fill(bx1, by, bx2, by + 3, 1090519039);
      int fill = bx1 + Math.round((bx2 - bx1) * Math.max(0.0F, Math.min(1.0F, progress)));
      if (fill > bx1) {
         Theme.hGradient(ctx, bx1, by, fill, by + 3, Theme.ACCENT_A, Theme.ACCENT_B);
      }
   }

   public static void reset() {
      shown = 0.0F;
   }

   private QuietReload() {
   }
}
