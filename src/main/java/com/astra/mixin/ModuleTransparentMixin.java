package com.astra.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.astra.Effects;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Transparent Players: other players are drawn see-through, the way the game draws invisible
 * players for spectators, with your own opacity.
 */
@Mixin(LivingEntityRenderer.class)
public class ModuleTransparentMixin {
   private static boolean seeThrough(LivingEntityRenderState state) {
      if (com.astra.MountOpacity.seeThrough(state)) {
         return true;
      }

      if (!Effects.transparentPlayers) {
         return false;
      }

      java.util.UUID owner = com.astra.Emotes.STATE_OWNER.get(state);
      return owner != null && !owner.equals(net.minecraft.client.Minecraft.getInstance().getUser().getProfileId());
   }

   @ModifyVariable(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At("STORE"), ordinal = 1)
   private boolean astra$translucent(boolean translucent, @Local(argsOnly = true) LivingEntityRenderState state) {
      return translucent || seeThrough(state);
   }

   @ModifyConstant(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V", constant = @Constant(intValue = 654311423))
   private int astra$opacity(int colour, @Local(argsOnly = true) LivingEntityRenderState state) {
      if (!seeThrough(state)) {
         return colour;
      }

      int pct = com.astra.MountOpacity.seeThrough(state) ? Effects.mountOpacityValue : Effects.transparentOpacity;
      int a = Math.max(5, Math.min(100, pct)) * 255 / 100;
      return a << 24 | 0xFFFFFF;
   }
}
