package com.astra.mixin;

import com.astra.AstraClient;
import com.astra.Fullscreen;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fullscreen mode "Borderless" (1.21.11; 26.x has it built in): instead of handing the window to the monitor
 * (exclusive fullscreen), the window loses its frame and is placed over the whole monitor that holds its
 * centre. Leaving fullscreen gives back the frame, the old position and size (and maximized state).
 * <p>
 * The window is made 1 pixel taller than the monitor. A frameless OpenGL window that matches the monitor
 * exactly is taken by Windows/drivers for an exclusive fullscreen app (flip "fullscreen optimizations"), which
 * hides overlays such as Discord's. One extra row below the monitor stops that match, while the window still
 * covers the full monitor, so the taskbar stays behind the focused game. The extra row is simply not visible.
 */
@Mixin(Window.class)
public abstract class BorderlessWindowMixin implements Fullscreen.Access {
   @Shadow
   @Final
   private long handle;
   @Shadow
   private int windowedX;
   @Shadow
   private int windowedY;
   @Shadow
   private int windowedWidth;
   @Shadow
   private int windowedHeight;
   @Shadow
   private boolean fullscreen;
   @Shadow
   private int x;
   @Shadow
   private int y;
   @Shadow
   private int width;
   @Shadow
   private int height;
   @Unique
   private boolean astra$borderless;
   @Unique
   private boolean astra$wasMaximized;

   @Shadow
   protected abstract void setMode();

   @Inject(method = "setMode", at = @At("HEAD"), cancellable = true)
   private void astra$setMode(CallbackInfo ci) {
      try {
         if (this.fullscreen && Fullscreen.borderless()) {
            boolean wasExclusive = GLFW.glfwGetWindowMonitor(this.handle) != 0L;
            if (GLFW.glfwGetWindowAttrib(this.handle, GLFW.GLFW_ICONIFIED) == GLFW.GLFW_TRUE) {
               // Exclusive fullscreen minimizes itself when it loses focus: bring it back first.
               GLFW.glfwRestoreWindow(this.handle);
            }
            if (!this.astra$borderless && !wasExclusive) {
               this.astra$wasMaximized = GLFW.glfwGetWindowAttrib(this.handle, GLFW.GLFW_MAXIMIZED) == GLFW.GLFW_TRUE;
               if (this.astra$wasMaximized) {
                  GLFW.glfwRestoreWindow(this.handle);
               }

               // Read the real window rectangle: the move/size callbacks may not have run yet.
               int[] a = new int[1];
               int[] b = new int[1];
               GLFW.glfwGetWindowPos(this.handle, a, b);
               this.windowedX = a[0];
               this.windowedY = b[0];
               GLFW.glfwGetWindowSize(this.handle, a, b);
               this.windowedWidth = Math.max(a[0], 320);
               this.windowedHeight = Math.max(b[0], 240);
            }

            // Pick the monitor from where the window is now (in exclusive mode that is the monitor it took).
            int[] m = wasExclusive
               ? Fullscreen.rectOf(GLFW.glfwGetWindowMonitor(this.handle))
               : this.astra$borderless
               ? Fullscreen.monitorFor(this.x, this.y, this.width, this.height)
               : Fullscreen.monitorFor(this.windowedX, this.windowedY, this.windowedWidth, this.windowedHeight);
            if (m == null) {
               return; // no monitor known: let Minecraft do its normal fullscreen
            }

            this.astra$borderless = true;
            if (wasExclusive) {
               // Leave exclusive first, otherwise the frame flag is ignored while the monitor owns the window.
               GLFW.glfwSetWindowMonitor(this.handle, 0L, m[0], m[1], m[2], m[3] + 1, GLFW.GLFW_DONT_CARE);
            }

            GLFW.glfwSetWindowAttrib(this.handle, GLFW.GLFW_DECORATED, GLFW.GLFW_FALSE);
            GLFW.glfwSetWindowAttrib(this.handle, GLFW.GLFW_FLOATING, GLFW.GLFW_FALSE);
            this.x = m[0];
            this.y = m[1];
            this.width = m[2];
            this.height = m[3] + 1;
            GLFW.glfwSetWindowMonitor(this.handle, 0L, this.x, this.y, this.width, this.height, GLFW.GLFW_DONT_CARE);
            if (wasExclusive) {
               GLFW.glfwFocusWindow(this.handle);
            }

            ci.cancel();
         } else if (this.astra$borderless) {
            // Leaving borderless (to a window, or to exclusive): frame back on, and make sure Minecraft
            // doesn't take the borderless rectangle for the windowed one.
            this.astra$borderless = false;
            GLFW.glfwSetWindowAttrib(this.handle, GLFW.GLFW_DECORATED, GLFW.GLFW_TRUE);
            this.x = this.windowedX;
            this.y = this.windowedY;
            this.width = this.windowedWidth;
            this.height = this.windowedHeight;
         }
      } catch (Throwable t) {
         AstraClient.LOGGER.warn("Borderless fullscreen failed, using normal fullscreen", t);
         this.astra$borderless = false;
      }
   }

   @Inject(method = "setMode", at = @At("TAIL"))
   private void astra$afterSetMode(CallbackInfo ci) {
      if (!this.fullscreen && !this.astra$borderless && this.astra$wasMaximized) {
         this.astra$wasMaximized = false;
         GLFW.glfwMaximizeWindow(this.handle);
      }
   }

   @Override
   public void astra$reapplyFullscreen() {
      if (this.fullscreen) {
         this.setMode();
         Minecraft.getInstance().resizeDisplay();
      }
   }

   @Override
   public boolean astra$isBorderless() {
      return this.astra$borderless;
   }
}
