package com.astra.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Crash guard: right after a resource pack reload, a GUI picture can point to a texture the reload
 * has just closed (seen with some mod combinations, e.g. Litematica + a server resource pack), and
 * drawing it crashed the game ("Texture view ... has been closed"). Now that one frame of the GUI is
 * skipped instead and the GUI's item picture cache is rebuilt; the next frame draws normally.
 */
@Mixin(GuiRenderer.class)
public abstract class GuiDrawGuardMixin {
   private static long astra$lastLog;

   @Shadow
   private void invalidateItemAtlas() {
   }

   //#if MC >= 26.1
   //$$ // 26.x: draw() takes no fog slice any more.
   //$$ @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;draw()V"))
   //$$ private void astra$guardDraw(GuiRenderer self, Operation<Void> original) {
   //$$    try {
   //$$       original.call(self);
   //#else
   @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;draw(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V"))
   private void astra$guardDraw(GuiRenderer self, GpuBufferSlice fog, Operation<Void> original) {
      try {
         original.call(self, fog);
   //#endif
      } catch (IllegalStateException e) {
         if (e.getMessage() == null || !e.getMessage().contains("has been closed")) {
            throw e;
         }

         this.invalidateItemAtlas();
         long now = System.currentTimeMillis();
         if (now - astra$lastLog > 10000L) {
            astra$lastLog = now;
            com.astra.AstraClient.LOGGER.warn("Astra crash guard: skipped one GUI frame that used a closed texture ({})", e.getMessage());
         }
      }
   }
}
