package com.astra.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

/** Dynamic Lights: block light near held torches etc. (vanilla and Sodium both ask here). */
@Mixin(LevelRenderer.class)
public class DynamicLightsMixin {
   // @ModifyReturnValue: no CallbackInfoReturnable per call (asked once per block face and particle per frame)
   @ModifyReturnValue(method = "getLightColor(Lnet/minecraft/client/renderer/LevelRenderer$BrightnessGetter;Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I", at = @At("RETURN"))
   private static int astra$dynamic(int packed, LevelRenderer.BrightnessGetter getter, BlockAndTintGetter level, BlockState state, BlockPos pos) {
      return com.astra.DynamicLights.active() ? com.astra.DynamicLights.pack(packed, pos) : packed;
   }
}
