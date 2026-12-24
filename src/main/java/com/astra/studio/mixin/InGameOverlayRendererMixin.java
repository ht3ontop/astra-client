package com.astra.studio.mixin;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.fun.Killstreak;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin({ScreenEffectRenderer.class})
public abstract class InGameOverlayRendererMixin {
   @Inject(
      method = {"getViewBlockingState"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void astra$cleanPvp(Player player, CallbackInfoReturnable<BlockState> cir) {
      if (AccessControl.isAllowed() && ModConfig.get().cleanPvp) {
         cir.setReturnValue(null);
      }
   }

   @ModifyArgs(
      method = {"renderFire"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setColor(FFFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"
      )}
   )
   private static void astra$fireTint(Args args) {
      if (Killstreak.fireTint()) {
         int c = Killstreak.color();
         args.set(0, (c >> 16 & 0xFF) / 255.0F);
         args.set(1, (c >> 8 & 0xFF) / 255.0F);
         args.set(2, (c & 0xFF) / 255.0F);
      }
   }

   @ModifyArg(
      method = {"renderFire"},
      index = 1,
      at = {@At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"
      )}
   )
   private static float astra$fireHeight(float y) {
      return !AccessControl.isAllowed() ? y : y - (1.0F - ModConfig.get().fireHeight) * 0.45F;
   }

   @ModifyConstant(
      method = {"renderFire"},
      constant = {@Constant(
         floatValue = 0.9F
      )}
   )
   private static float astra$fireOpacity(float alpha) {
      return AccessControl.isAllowed() ? ModConfig.get().fireOpacity : alpha;
   }
}
