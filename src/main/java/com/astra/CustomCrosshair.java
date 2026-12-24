package com.astra;

import com.astra.compat.Gui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * GUI Tweaks › Crosshair: a drawn crosshair (cross, dot, cross + dot, circle, T) with its own colour,
 * length, thickness, gap and outline. Drawn in real screen pixels so it stays sharp at every GUI scale.
 * It replaces the crosshair picture only; Minecraft still decides when a crosshair shows.
 */
public final class CustomCrosshair {
   public static final String[] STYLES = {"Off", "Cross", "Dot", "Cross + dot", "Circle", "T"};

   private static final net.minecraft.resources.Identifier SOLID = net.minecraft.resources.Identifier.fromNamespaceAndPath("astra", "solid");
   /** The pipeline of the vanilla crosshair (it inverts the ground under it), set by the HUD mixin each frame. */
   public static com.mojang.blaze3d.pipeline.RenderPipeline vanillaPipeline;

   private CustomCrosshair() {
   }

   public static boolean active() {
      return Effects.xhairStyle > 0;
   }

   /** Crosshair Tweaks: the colour while you look at a player (first person), else -1. */
   public static int targetTint() {
      Minecraft mc = Minecraft.getInstance();
      if (!Effects.crosshairAddons || mc.player == null || !mc.options.getCameraType().isFirstPerson()) {
         return -1;
      }

      var e = mc.crosshairPickEntity;
      if (e instanceof net.minecraft.world.entity.player.Player p && p != mc.player && !p.isInvisible()) {
         if (Effects.xhairFriends && Social.friends().stream().anyMatch(f -> f.uuid().equals(p.getUUID()))) {
            return 0xFF000000 | Effects.xhairFriendColor & 0xFFFFFF;
         }

         return 0xFF000000 | Effects.xhairTargetColor & 0xFFFFFF;
      }

      if (Effects.xhairMobs && e instanceof net.minecraft.world.entity.LivingEntity && !e.isInvisible()) {
         return 0xFF000000 | (e instanceof net.minecraft.world.entity.monster.Enemy ? Effects.xhairHostileColor : Effects.xhairPassiveColor) & 0xFFFFFF;
      }

      if (Effects.xhairElytraTint && mc.player.isFallFlying()) {
         return 0xFF000000 | Effects.xhairElytraColor & 0xFFFFFF;
      }

      return -1;
   }

   public static void draw(GuiGraphics ctx) {
      Minecraft mc = Minecraft.getInstance();
      double gui = mc.getWindow().getGuiScale();
      if (gui <= 0.0) {
         return;
      }

      // Work in window pixels: (0, 0) is the middle of the screen.
      int cx = mc.getWindow().getWidth() / 2;
      int cy = mc.getWindow().getHeight() / 2;
      Gui.push(ctx);
      Gui.scale(ctx, (float)(1.0 / gui), (float)(1.0 / gui));
      Gui.translate(ctx, cx, cy);
      int size = com.astra.AstraConfig.crosshairSize();
      if (size > 1) {
         Gui.scale(ctx, size, size);
      }

      int t = Math.max(1, Effects.xhairThickness);
      int len = Math.max(1, Effects.xhairLength);
      int gap = Math.max(0, Effects.xhairGap);
      int tint = targetTint();
      int colour = tint != -1 ? tint : 0xFF000000 | Effects.xhairColor & 0xFFFFFF;
      if (Effects.xhairOutline && !blend()) {
         shape(ctx, t, len, gap, 0xFF000000, 1);
      }

      shape(ctx, t, len, gap, colour, 0);
      Gui.pop(ctx);
   }

   private static boolean blend() {
      return Effects.xhairVanillaBlend && vanillaPipeline != null;
   }

   /** A filled rectangle: plain colour, or with the vanilla crosshair's see-through "invert the ground" look. */
   private static void rect(GuiGraphics ctx, int x0, int y0, int x1, int y1, int colour) {
      if (blend()) {
         ctx.blitSprite(vanillaPipeline, SOLID, x0, y0, x1 - x0, y1 - y0, colour);
      } else {
         ctx.fill(x0, y0, x1, y1, colour);
      }
   }

   /** One pass of the shape; grow > 0 draws it that many pixels bigger on every side (the outline). */
   private static void shape(GuiGraphics ctx, int t, int len, int gap, int colour, int grow) {
      int h0 = -(t / 2) - grow;
      int h1 = h0 + t + 2 * grow;
      int style = Effects.xhairStyle;
      if (style == 1 || style == 3 || style == 5) {
         int a = gap + t - t / 2;
         // Left, right, bottom, and top (not for the T).
         rect(ctx, -a - len - grow, h0, -a + grow, h1, colour);
         rect(ctx, a - grow, h0, a + len + grow, h1, colour);
         rect(ctx, h0, a - grow, h1, a + len + grow, colour);
         if (style != 5) {
            rect(ctx, h0, -a - len - grow, h1, -a + grow, colour);
         }
      }

      if (style == 2 || style == 3) {
         int d = style == 2 ? Math.max(4, t * 2) : Math.max(2, t);
         int d0 = -(d / 2) - grow;
         rect(ctx, d0, d0, d0 + d + 2 * grow, d0 + d + 2 * grow, colour);
      }

      if (style == 4) {
         // A ring: radius gap + length, the line t thick (plus the outline).
         double r = gap + len;
         int box = (int)Math.ceil(r + t) + grow + 1;
         double in = r - t / 2.0 - grow;
         double out = r + t / 2.0 + grow;
         for (int y = -box; y <= box; y++) {
            int run = Integer.MIN_VALUE;
            for (int x = -box; x <= box + 1; x++) {
               double dist = Math.sqrt((x + 0.5) * (x + 0.5) + (y + 0.5) * (y + 0.5));
               boolean on = x <= box && dist >= in && dist <= out;
               if (on && run == Integer.MIN_VALUE) {
                  run = x;
               } else if (!on && run != Integer.MIN_VALUE) {
                  rect(ctx, run, y, x, y + 1, colour);
                  run = Integer.MIN_VALUE;
               }
            }
         }
      }
   }
}
