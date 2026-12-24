package com.astra.mixin;

import com.astra.Effects;
import net.minecraft.client.gui.components.debugchart.AbstractDebugChart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Dark Graph: the F3 charts get a dark background and calmer bar colours (cyan, purple, pink instead of green, yellow, red). */
@Mixin(AbstractDebugChart.class)
public class DarkGraphMixin {
   @ModifyConstant(method = "*", constant = @Constant(intValue = 0x90505050), require = 0)
   private int astra$darkBack(int colour) {
      return Effects.darkGraph ? 0xD0101016 : colour;
   }

   @ModifyVariable(method = "getSampleColor(DDIDIDI)I", at = @At("HEAD"), ordinal = 0, argsOnly = true)
   private int astra$low(int colour) {
      return Effects.darkGraph ? 0xFF3FD8F0 : colour;
   }

   @ModifyVariable(method = "getSampleColor(DDIDIDI)I", at = @At("HEAD"), ordinal = 1, argsOnly = true)
   private int astra$mid(int colour) {
      return Effects.darkGraph ? 0xFF9B6CFF : colour;
   }

   @ModifyVariable(method = "getSampleColor(DDIDIDI)I", at = @At("HEAD"), ordinal = 2, argsOnly = true)
   private int astra$high(int colour) {
      return Effects.darkGraph ? 0xFFFF4F9A : colour;
   }
}
