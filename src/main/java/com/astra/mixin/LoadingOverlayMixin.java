package com.astra.mixin;

import com.astra.AstraLaunch;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The Astra start-up animation over Minecraft's loading screen: after the normal drawing (which keeps doing the
 * loading and the hand-over to the title screen) the first loading screen of the run is painted over, fading out with
 * it. Later reloads (resource packs, F3+T) show the Astra screen too, with the logo already there.
 */
@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
   @Shadow
   private float currentProgress;
   @Shadow
   private long fadeOutStart;
   private static LoadingOverlay astra$first;

   private boolean astra$hidden;
   private long astra$reloadStart = -1L;
   @Shadow
   @org.spongepowered.asm.mixin.Final
   private boolean fadeIn;

   // Pack reloads while playing (fadeIn = true; not the start-up screen): Minecraft keeps the loading screen up for
   // at least 1 s and then takes 2 s to fade it out, on top of the real loading. Much shorter here.
   @org.spongepowered.asm.mixin.injection.ModifyConstant(method = "isReadyToFadeOut", constant = @org.spongepowered.asm.mixin.injection.Constant(longValue = 1000L))
   private long astra$minShown(long ms) {
      return this.fadeIn && !com.astra.QuietReload.vanillaTimesForTest ? 150L : ms;
   }

   @org.spongepowered.asm.mixin.injection.ModifyConstant(method = "render", constant = @org.spongepowered.asm.mixin.injection.Constant(floatValue = 1000.0F))
   private float astra$fadeOut(float ms) {
      if (com.astra.QuietReload.vanillaTimesForTest) {
         return ms;
      }

      // Reloads: 0.3 s full + 0.3 s fade. Start-up: 0.5 s "Ready" + 0.5 s soft fade into the title screen (vanilla 1 + 1 s).
      return this.fadeIn ? 300.0F : START_FADE_MS;
   }

   private static final float START_FADE_MS = 500.0F;

   @org.spongepowered.asm.mixin.injection.ModifyConstant(method = "render", constant = @org.spongepowered.asm.mixin.injection.Constant(floatValue = 500.0F))
   private float astra$fadeInTime(float ms) {
      return this.fadeIn && !com.astra.QuietReload.vanillaTimesForTest ? 150.0F : ms;
   }

   @Shadow
   @org.spongepowered.asm.mixin.Final
   private net.minecraft.client.Minecraft minecraft;
   @Shadow
   private long fadeInStart;
   @Shadow
   @org.spongepowered.asm.mixin.Final
   private net.minecraft.server.packs.resources.ReloadInstance reload;
   private float astra$shown;

   /**
    * A reload Astra started itself (style change): nothing of the loading screen is drawn at all (no red, no logo,
    * no bar) - only what is under it (the open menu, the world). The finishing work is in tick(), which still runs;
    * once it is done the overlay goes away at once instead of fading.
    */
   @Inject(method = "render", at = @At("HEAD"), cancellable = true)
   private void astra$quietHead(GuiGraphics ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      LoadingOverlay self = (LoadingOverlay)(Object)this;
      if (com.astra.QuietReload.active() && (astra$first == null || astra$first != self)) {
         this.astra$hidden = true;
         // render() normally starts this clock; tick() waits for it before it may finish the reload.
         if (this.fadeIn && this.fadeInStart == -1L) {
            this.fadeInStart = Util.getMillis();
         }

         if (this.minecraft.screen != null) {
            this.minecraft.screen.renderWithTooltipAndSubtitles(ctx, mouseX, mouseY, delta);
         } else {
            this.minecraft.gui.renderDeferredSubtitles();
         }

         // A small "Loading styles" card in the corner while the game takes the new looks in; the menu stays usable.
         this.astra$shown = Math.max(0.0F, Math.min(1.0F, this.astra$shown * 0.9F + this.reload.getActualProgress() * 0.1F));
         com.astra.gui.StyleLoadingPill.draw(ctx, ctx.guiWidth() - 6, 6, this.astra$shown);

         if (this.fadeOutStart > -1L) {
            this.minecraft.setOverlay(null);
            com.astra.QuietReload.end();
         }

         ci.cancel();
      } else {
         this.astra$hidden = false;
      }
   }

   /**
    * The loading screen counts as a pause screen, and then the game doesn't draw the world at all: with the overlay
    * hidden for a style change that left a black screen (and a black menu background). Not a pause screen then.
    */
   //#if MC >= 26.1
   //$$ // 26.x: Overlay.isPausing() (always true) is not declared in LoadingOverlay, so it can't be injected: override it.
   //$$ public boolean isPausing() {
   //$$    return !(com.astra.QuietReload.active() && this.minecraft.level != null && (astra$first == null || astra$first != (LoadingOverlay)(Object)this));
   //$$ }
   //#else
   @Inject(method = "isPauseScreen", at = @At("HEAD"), cancellable = true)
   private void astra$quietNoPause(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
      if (com.astra.QuietReload.active() && this.minecraft.level != null && (astra$first == null || astra$first != (LoadingOverlay)(Object)this)) {
         cir.setReturnValue(false);
      }
   }
   //#endif

   @Inject(method = "render", at = @At("TAIL"))
   private void astra$launch(GuiGraphics ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      // The launch animation is always on.
      if (this.astra$hidden) {
         return;
      }

      LoadingOverlay self = (LoadingOverlay)(Object)this;
      if (astra$first == null) {
         astra$first = self;
      }

      long now = Util.getMillis();
      boolean done = this.fadeOutStart > -1L;
      if (astra$first != self) {
         // Later reloads (resource packs, F3+T): the Astra screen instead of the red Mojang one, the logo already
         // there, fully covering the red one. It fades in and out together with Minecraft's own screen under it
         // (which is painted in our dark), so nothing red or white ever shows.
         if (this.astra$reloadStart < 0L) {
            this.astra$reloadStart = now;
         }

         float in = Math.max(0.0F, Math.min(1.0F, (now - this.astra$reloadStart) / 180.0F));
         float out = done ? 1.0F - Math.max(0.0F, Math.min(1.0F, (now - this.fadeOutStart) / 300.0F - 1.0F)) : 1.0F;
         AstraLaunch.renderReload(ctx, ctx.guiWidth(), ctx.guiHeight(), (now - this.astra$reloadStart) / 1000.0, this.currentProgress, in * out, done);
         return;
      }

      // Start-up: after loading, "Ready" for a moment, then the screen fades out at the same pace as Minecraft's.
      float fade = done ? 1.0F - Math.max(0.0F, Math.min(1.0F, (now - this.fadeOutStart) / START_FADE_MS - 1.0F)) : 1.0F;
      AstraLaunch.render(ctx, ctx.guiWidth(), ctx.guiHeight(), AstraLaunch.elapsed(), this.currentProgress, fade, done);
   }

   /** Minecraft's own loading screen under ours: painted in our dark instead of Mojang red. */
   @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/function/IntSupplier;getAsInt()I"))
   private int astra$backdrop(int original) {
      return this.astra$hidden ? original : AstraLaunch.backdropColor();
   }

   /** ...without the Mojang logo (ours is drawn on top; while fading it would show through). */
   @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;white(F)I"))
   private int astra$noMojangLogo(int original) {
      return this.astra$hidden ? original : 0;
   }

   /** ...and without its progress bar (ours follows the same progress). */
   @Inject(method = "drawProgressBar", at = @At("HEAD"), cancellable = true)
   private void astra$noVanillaBar(GuiGraphics ctx, int x1, int y1, int x2, int y2, float alpha, CallbackInfo ci) {
      if (!this.astra$hidden) {
         ci.cancel();
      }
   }
}
