package com.astra.studio;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterRender;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.cosmetic.Cosmetics;
import com.astra.studio.cosmetic.PocketPlayer;
import com.astra.studio.preview.StylePreviews;
import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;

public final class PauseFigure {
   private static float yaw = 25.0F;
   private static long lastFrame;

   public static void register() {
      ScreenEvents.AFTER_INIT.register((AfterInit)(client, screen, w, h) -> {
         if (screen instanceof PauseScreen) {
            lastFrame = 0L;
            ScreenEvents.afterRender(screen).register((AfterRender)(s, ctx, mx, my, delta) -> Safe.run("PauseFigure", () -> render(s, ctx, mx, my)));
         }
      });
   }

   static boolean onRight() {
      ModConfig c = ModConfig.get();
      return !c.pauseMusicOn || !c.pauseMusicRight;
   }

   private static void render(Screen screen, GuiGraphics ctx, int mx, int my) {
      ModConfig c = ModConfig.get();
      if (c.pauseFigureOn && AccessControl.isAllowed()) {
         int free = (screen.width - 216) / 2 - 12;
         if (free >= 60) {
            int h = Math.min(screen.height - 20, Math.max(80, Math.round(screen.height * 0.72F)));
            float ratio = petShown() ? 0.86F : 0.62F;
            int w = Math.min(free, Math.round(h * ratio));
            if (w < h * ratio) {
               h = Math.max(60, Math.round(w / ratio));
            }

            int x = onRight() ? screen.width - 8 - free + (free - w) / 2 : 8 + (free - w) / 2;
            int y = (screen.height - h) / 2;
            draw(ctx, x, y, w, h, mx, my, true);
         }
      }
   }

   private static boolean petShown() {
      ModConfig c = ModConfig.get();
      return c.pauseFigureCosmetics && c.cosmeticsOn && !Cosmetics.shownId(Cosmetics.Slot.PET).isEmpty() && !Cosmetics.hidden(Cosmetics.Slot.PET);
   }

   static void drawPreview(GuiGraphics ctx, int x, int y, int w, int h) {
      draw(ctx, x, y, w, h, -1, -1, false);
   }

   private static void draw(GuiGraphics ctx, int x, int y, int w, int h, int mx, int my, boolean real) {
      ModConfig c = ModConfig.get();
      long now = Util.getMillis();
      float dt = lastFrame == 0L ? 0.0F : Math.min(0.1F, (float)(now - lastFrame) / 1000.0F);
      lastFrame = now;
      boolean over = real && mx >= x && mx < x + w && my >= y && my < y + h;
      if (over) {
         float target = 25.0F + (mx - (x + w / 2.0F)) * 2.4F;
         yaw = yaw + (target - yaw) * Math.min(1.0F, dt * 8.0F);
      } else if (c.pauseFigureSpin) {
         yaw = (yaw + dt * 32.0F) % 360.0F;
      }

      List<String> ids = new ArrayList<>();
      if (c.pauseFigureCosmetics && c.cosmeticsOn) {
         for (Cosmetics.Slot s : Cosmetics.Slot.values()) {
            String id = Cosmetics.shownId(s);
            if (!id.isEmpty() && !Cosmetics.hidden(s)) {
               ids.add(id);
            }
         }

         if (Cosmetics.selectedSecond() != null) {
            ids.add("~" + Cosmetics.selectedPet2Id());
         }

         if (PocketPlayer.active()) {
            ids.add("#pocket");
         }
      }

      String shown = String.join(",", ids);
      if (ids.contains("#pocket") && "head".equals(PocketPlayer.pose())) {
         shown = "^" + shown;
      }

      StylePreviews.cosmeticPreview(ctx, x, y, w, h, shown, yaw);
   }

   private PauseFigure() {
   }
}
