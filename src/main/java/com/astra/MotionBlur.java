package com.astra;

import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;

/**
 * Motion Blur: after the world is drawn, every frame is mixed with the one before (a post effect with
 * its own saved picture). Strength 1..9 picks one of nine post effects, 10 % .. 90 % of the old frame.
 * Drawn before the HUD, so text and menus stay sharp.
 */
public final class MotionBlur {
   private static boolean warned;
   private static boolean ran;

   private MotionBlur() {
   }

   /** Blur hand off: the blur already ran before the hand (see HandBlurMixin). */
   public static void applyBeforeHand(GraphicsResourceAllocator pool) {
      if (!Effects.motionBlurHand) {
         run(pool);
      }
   }

   public static void apply(GraphicsResourceAllocator pool) {
      if (Effects.motionBlurHand) {
         run(pool);
      }
   }

   private static void run(GraphicsResourceAllocator pool) {
      Minecraft mc = Minecraft.getInstance();
      if (!Effects.motionBlur || mc.level == null) {
         return;
      }

      int n = Math.max(1, Math.min(9, Effects.motionBlurStrength));
      try {
         PostChain chain = mc.getShaderManager().getPostChain(Identifier.fromNamespaceAndPath("astra", "motion_blur_" + n), LevelTargetBundle.MAIN_TARGETS);
         if (chain != null) {
            chain.process(mc.getMainRenderTarget(), pool);
            ran = true;
         }
      } catch (RuntimeException e) {
         if (!warned) {
            warned = true;
            AstraClient.LOGGER.warn("Motion blur failed: {}", e.toString());
         }
      }
   }

   /** Gametest: the post effect loaded and ran at least once, without an error. */
   public static boolean workedForTest() {
      return ran && !warned;
   }
}
