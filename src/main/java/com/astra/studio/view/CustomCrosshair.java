package com.astra.studio.view;

import java.io.InputStream;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.hit.HitColor;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.EntityHitResult;

public final class CustomCrosshair {
   private static final Identifier FILE = Identifier.withDefaultNamespace("textures/gui/sprites/hud/crosshair.png");
   private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("astrax", "dynamic/crosshair_colored");
   private static String packKey;
   private static boolean ready;
   private static int tickCounter;
   private static float targetAnim;
   private static long lastDraw;

   public static boolean active() {
      if (!AccessControl.isAllowed()) {
         return false;
      } else {
         ModConfig c = ModConfig.get();
         return c.crosshairColored || c.crosshairTarget || Math.abs(c.crosshairSize - 1.0F) > 0.01F;
      }
   }

   public static boolean onTarget() {
      ModConfig c = ModConfig.get();
      if (!c.crosshairTarget) {
         return false;
      } else if (!(Minecraft.getInstance().hitResult instanceof EntityHitResult hit)) {
         return false;
      } else {
         Entity e = hit.getEntity();
         return e instanceof LivingEntity living && living.isAlive() ? !c.crosshairTargetPlayers || e instanceof Player : false;
      }
   }

   private static float targetAmount() {
      long now = Util.getMillis();
      float dt = lastDraw == 0L ? 0.0F : Math.min(0.1F, (float)(now - lastDraw) / 1000.0F);
      lastDraw = now;
      float goal = onTarget() ? 1.0F : 0.0F;
      targetAnim = targetAnim + (goal - targetAnim) * (1.0F - (float)Math.exp(-dt * 22.0F));
      if (Math.abs(goal - targetAnim) < 0.01F) {
         targetAnim = goal;
      }

      return targetAnim;
   }

   public static void render(GuiGraphics ctx, int vanilla, CustomCrosshair.VanillaDraw vanillaDraw) {
      ModConfig c = ModConfig.get();
      float t = c.crosshairTarget ? targetAmount() : 0.0F;
      boolean grow = t > 0.0F && c.crosshairTargetMode != ModConfig.TargetMode.COLOR;
      boolean tint = t > 0.0F && c.crosshairTargetMode != ModConfig.TargetMode.GROW;
      int size = Math.max(3, Math.round(vanilla * c.crosshairSize * (grow ? 1.0F + 0.3F * t : 1.0F)));
      int x = (ctx.guiWidth() - size) / 2;
      int y = (ctx.guiHeight() - size) / 2;
      if (c.crosshairColored) {
         int col = tint ? lerpArgb(color(), targetColor(), t) : color();
         if (!drawColored(ctx, x, y, size, col)) {
            vanillaDraw.draw(x, y, size);
         }
      } else {
         vanillaDraw.draw(x, y, size);
         if (tint) {
            drawColored(ctx, x, y, size, Math.round(t * 255.0F) << 24 | targetColor() & 16777215);
         }
      }
   }

   public static void drawPreview(GuiGraphics ctx, int cx, int cy, int size, boolean target) {
      ModConfig c = ModConfig.get();
      boolean grow = target && c.crosshairTargetMode != ModConfig.TargetMode.COLOR;
      boolean tint = target && c.crosshairTargetMode != ModConfig.TargetMode.GROW;
      int s = grow ? Math.round(size * 1.3F) : size;
      int col = tint ? targetColor() : (c.crosshairColored ? color() : -1);
      drawColored(ctx, cx - s / 2, cy - s / 2, s, col);
   }

   public static int targetColor() {
      ModConfig c = ModConfig.get();
      int rgb = c.crosshairTargetRainbow ? HitColor.rainbow((float)Util.getMillis() / 1000.0F) : c.crosshairTargetColor;
      return 0xFF000000 | rgb;
   }

   private static int lerpArgb(int a, int b, float t) {
      int r = 0;

      for (int shift = 0; shift <= 24; shift += 8) {
         int ca = a >>> shift & 0xFF;
         int cb = b >>> shift & 0xFF;
         r |= Math.round(ca + (cb - ca) * t) << shift;
      }

      return r;
   }

   public static void tick(Minecraft client) {
      ModConfig c = ModConfig.get();
      if (++tickCounter % 40 == 0 && client.getOverlay() == null && (c.crosshairColored || c.crosshairTarget)) {
         String key = String.join(",", client.getResourcePackRepository().getSelectedIds());
         if (!key.equals(packKey)) {
            reload(client, key);
         }
      }
   }

   private static void reload(Minecraft client, String key) {
      packKey = key;
      NativeImage img = client.getResourceManager().getResource(FILE).map(r -> {
         try {
            NativeImage t$;
            try (InputStream in = r.open()) {
               t$ = NativeImage.read(in);
            }

            return t$;
         } catch (Exception var6x) {
            return null;
         }
      }).orElse(null);
      if (img == null) {
         ready = false;
      } else {
         for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
               int c = img.getPixel(x, y);
               int bright = Math.max(c >> 16 & 0xFF, Math.max(c >> 8 & 0xFF, c & 0xFF));
               img.setPixel(x, y, (c >>> 24) * bright / 255 << 24 | 16777215);
            }
         }

         client.getTextureManager().register(TEXTURE, Compat.previewTexture("astra crosshair", img));
         ready = true;
      }
   }

   public static int color() {
      ModConfig c = ModConfig.get();
      int rgb = c.crosshairRainbow ? HitColor.rainbow((float)Util.getMillis() / 1000.0F) : c.crosshairColor;
      return Math.round(c.crosshairOpacity * 255.0F) << 24 | rgb & 16777215;
   }

   public static boolean drawColored(GuiGraphics ctx, int x, int y, int size, int argb) {
      Minecraft client = Minecraft.getInstance();
      if (packKey == null) {
         reload(client, String.join(",", client.getResourcePackRepository().getSelectedIds()));
      }

      if (!ready) {
         return false;
      } else {
         ctx.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, 0.0F, 0.0F, size, size, size, size, argb);
         return true;
      }
   }

   private CustomCrosshair() {
   }

   public interface VanillaDraw {
      void draw(int var1, int var2, int var3);
   }
}
