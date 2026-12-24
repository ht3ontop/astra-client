package com.astra.studio.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.astra.studio.view.LoadingScreen;
import com.astra.studio.view.QuietReload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LoadingOverlay.class})
public abstract class LoadingOverlayMixin {
   @Shadow
   @Final
   private Minecraft minecraft;
   @Shadow
   @Final
   private ReloadInstance reload;
   @Shadow
   @Final
   private boolean fadeIn;
   @Shadow
   private long fadeOutStart;
   @Shadow
   private float currentProgress;
   @Unique
   private boolean astra$started;
   @Unique
   private boolean astra$screenFailed;

   @Inject(
      method = {"render"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$quiet(GuiGraphics ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (this.fadeIn && QuietReload.active()) {
         ci.cancel();
         if (!this.astra$started) {
            this.astra$started = true;
            QuietReload.reset();
         }

         if (this.minecraft.screen != null && !this.astra$screenFailed) {
            try {
               this.minecraft.screen.renderWithTooltipAndSubtitles(ctx, mouseX, mouseY, delta);
            } catch (RuntimeException var7) {
               this.astra$screenFailed = true;
               LoggerFactory.getLogger("Astra")
                  .warn("[Astra] Menue unter der kleinen Ladeanzeige nicht zeichenbar, lasse es weg: {}", var7.toString());
            }
         }

         QuietReload.draw(ctx, this.reload.getActualProgress());
         if (this.fadeOutStart > -1L) {
            this.minecraft.setOverlay(null);
         }
      }
   }

   @ModifyExpressionValue(
      method = {"render"},
      at = {@At(
         value = "INVOKE",
         target = "Ljava/util/function/IntSupplier;getAsInt()I"
      )}
   )
   private int astra$background(int original) {
      return LoadingScreen.background(original);
   }

   @ModifyExpressionValue(
      method = {"render"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/util/ARGB;white(F)I"
      )}
   )
   private int astra$image(int original, @Local(argsOnly = true) GuiGraphics ctx) {
      return LoadingScreen.logo(ctx, original);
   }

   @Inject(
      method = {"drawProgressBar"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$bar(GuiGraphics ctx, int x1, int y1, int x2, int y2, float alpha, CallbackInfo ci) {
      if (LoadingScreen.progressBar(ctx, x1, y1, x2, y2, alpha, this.currentProgress)) {
         ci.cancel();
      }
   }

   @Inject(
      method = {"isReadyToFadeOut"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$ready(CallbackInfoReturnable<Boolean> cir) {
      if (this.fadeIn && QuietReload.active()) {
         cir.setReturnValue(true);
      }
   }
}
