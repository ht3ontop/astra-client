package com.astra.mixin;

import com.astra.Effects;
import com.mojang.blaze3d.platform.FramerateLimitTracker;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Performance › FPS limits: the main menu's fixed 60 FPS and a cap while Minecraft isn't the focused window. */
@Mixin(FramerateLimitTracker.class)
public abstract class PerfFramerateMixin {
   @Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true)
   private void astra$limits(CallbackInfoReturnable<Integer> cir) {
      com.astra.StallWatch.frame();
      FramerateLimitTracker self = (FramerateLimitTracker)(Object)this;
      FramerateLimitTracker.FramerateThrottleReason why = self.getThrottleReason();
      if (why == FramerateLimitTracker.FramerateThrottleReason.OUT_OF_LEVEL_MENU && Effects.perfMenuFps > 0) {
         cir.setReturnValue(Effects.perfMenuFps >= Effects.MENU_FPS_MONITOR
            ? Math.max(60, monitorHz()) : Effects.perfMenuFps);
      } else if (Effects.perfUnfocusedFps > 0 && !Minecraft.getInstance().isWindowActive()
         && (why == FramerateLimitTracker.FramerateThrottleReason.NONE || why == FramerateLimitTracker.FramerateThrottleReason.SHORT_AFK)) {
         cir.setReturnValue(Math.min(cir.getReturnValue(), Effects.perfUnfocusedFps));
      }
   }

   private static int hz;
   private static long hzAt;

   /** The primary monitor's refresh rate (GLFW, looked up at most once a second). */
   private static int monitorHz() {
      long now = System.currentTimeMillis();
      if (now - hzAt > 1000L) {
         hzAt = now;
         //#if MC >= 26.3
         //$$ // 26.3 has no GLFW any more; the window knows its refresh rate (unobfuscated, so by name).
         //$$ try {
         //$$    Object r = Minecraft.getInstance().getWindow().getClass().getMethod("getRefreshRate").invoke(Minecraft.getInstance().getWindow());
         //$$    hz = Math.round(((Number)r).floatValue());
         //$$ } catch (ReflectiveOperationException | RuntimeException e) {
         //$$    hz = 144;
         //$$ }
         //#else
         long mon = org.lwjgl.glfw.GLFW.glfwGetPrimaryMonitor();
         org.lwjgl.glfw.GLFWVidMode mode = mon == 0L ? null : org.lwjgl.glfw.GLFW.glfwGetVideoMode(mon);
         hz = mode == null ? 60 : mode.refreshRate();
         //#endif
      }
      return hz;
   }
}
