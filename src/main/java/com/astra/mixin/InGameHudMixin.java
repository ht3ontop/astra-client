package com.astra.mixin;

import com.astra.Category;
import com.astra.HudExtras;
import com.astra.AstraConfig;
import com.astra.Toggle;
import com.astra.compat.Gui;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.gui.Gui.class)
public class InGameHudMixin {
   @Unique
   private boolean astra$scaled;

   @ModifyArg(
      method = "renderCrosshair",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
         ordinal = 0
      ),
      index = 0
   )
   private RenderPipeline astra$trueColourCrosshair(RenderPipeline pipeline) {
      boolean custom = !"vanilla".equals(AstraConfig.get(Category.CROSSHAIR));
      return custom && !AstraConfig.get(Toggle.INVERT_CROSSHAIR) ? RenderPipelines.GUI_TEXTURED : pipeline;
   }

   /** GUI Tweaks › Crosshair: the drawn crosshair replaces the crosshair picture (same place in the code, same rules). */
   @com.llamalad7.mixinextras.injector.v2.WrapWithCondition(
      method = "renderCrosshair",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
         ordinal = 0
      )
   )
   private boolean astra$customCrosshair(GuiGraphics ctx, RenderPipeline pipeline, net.minecraft.resources.Identifier sprite, int x, int y, int w, int h) {
      if (!com.astra.CustomCrosshair.active()) {
         int tint = com.astra.CustomCrosshair.targetTint();
         if (tint == -1) {
            return true;
         }

         // Crosshair Tweaks: the normal crosshair, coloured while you aim at a player.
         ctx.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, w, h, tint);
         return false;
      }

      if (this.astra$scaled) {
         // The Looks crosshair size doesn't apply to the drawn one.
         Gui.pop(ctx);
         this.astra$scaled = false;
      }

      com.astra.CustomCrosshair.vanillaPipeline = pipeline;
      com.astra.CustomCrosshair.draw(ctx);
      return false;
   }

   @Inject(method = "renderSavingIndicator", at = @At("HEAD"))
   private void astra$spotify(GuiGraphics context, DeltaTracker tickCounter, CallbackInfo ci) {
      com.astra.SpotifyOverlay.renderHud(context);
      com.astra.LyricsHud.renderHud(context);
   }

   @Inject(method = "renderCrosshair", at = @At("HEAD"))
   private void astra$sizeStart(GuiGraphics context, DeltaTracker tickCounter, CallbackInfo ci) {
      this.astra$scaled = false;
      int size = AstraConfig.crosshairSize();
      if (size > 0) {
         Minecraft mc = Minecraft.getInstance();
         double gui = com.astra.GuiScales.scaleFor(mc);
         if (!(gui <= 0.0) && size != gui) {
            float s = (float)(size / gui);
            int x0 = (context.guiWidth() - 15) / 2;
            int y0 = (context.guiHeight() - 15) / 2;
            float tx = Math.round(mc.getWindow().getWidth() / 2.0F - 7.5F * size) / (float)gui - s * x0;
            float ty = Math.round(mc.getWindow().getHeight() / 2.0F - 7.5F * size) / (float)gui - s * y0;
            Gui.push(context);
            Gui.translate(context, tx, ty);
            Gui.scale(context, s, s);
            this.astra$scaled = true;
         }
      }
   }

   /** Totem counter, pop list and Armor HUD on the lowest layer (right after the hotbar, so all text lies over them) (HudExtras.renderUnderChat). */
   @Inject(method = "renderEffects", at = @At("HEAD"))
   private void astra$underChat(GuiGraphics context, DeltaTracker tickCounter, CallbackInfo ci) {
      HudExtras.renderUnderChat(context);
   }

   @Inject(method = "render", at = @At("TAIL"))
   private void astra$hudExtras(GuiGraphics context, DeltaTracker tickCounter, CallbackInfo ci) {
      HudExtras.render(context, tickCounter.getGameTimeDeltaPartialTick(true));
   }

   @Inject(method = "renderCrosshair", at = @At("RETURN"))
   private void astra$sizeEnd(GuiGraphics context, DeltaTracker tickCounter, CallbackInfo ci) {
      if (this.astra$scaled) {
         Gui.pop(context);
      }

      this.astra$scaled = false;
   }

   /** AppleSkin: exhaustion as a bar behind the drumsticks. */
   @Inject(method = "renderFood", at = @At("HEAD"))
   private void astra$foodUnderlay(GuiGraphics ctx, net.minecraft.world.entity.player.Player player, int top, int right, CallbackInfo ci) {
      com.astra.AppleSkin.preFood(ctx, player, top, right);
   }

   /** AppleSkin: the hearts the held food would heal, blinking. */
   @Inject(method = "renderHearts", at = @At("TAIL"))
   private void astra$healthPreview(GuiGraphics ctx, net.minecraft.world.entity.player.Player player, int x, int y, int rowHeight, int regen, float maxHealth,
      int health, int displayHealth, int absorption, boolean blinking, CallbackInfo ci) {
      com.astra.AppleSkin.postHealth(ctx, player, x, y);
   }

   /** AppleSkin: saturation and what the held food fills, over the hunger bar. */
   @Inject(method = "renderFood", at = @At("TAIL"))
   private void astra$foodInfo(GuiGraphics ctx, net.minecraft.world.entity.player.Player player, int top, int right, CallbackInfo ci) {
      com.astra.AppleSkin.postFood(ctx, player, top, right);
   }

   /** Status Effect Timer: time left inside the effect icons at the top right. */
   @Inject(method = "renderEffects", at = @At("TAIL"))
   private void astra$effectTimers(GuiGraphics ctx, DeltaTracker tracker, CallbackInfo ci) {
      com.astra.MiniMods.effectTimers(ctx, Minecraft.getInstance());
   }
}
