package com.astra.mixin;

import com.astra.Effects;
import net.minecraft.client.gui.components.debugchart.TpsDebugChart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Dark Graph: the TPS chart's three parts (tick, tasks, other) in the dark theme's colours. */
@Mixin(TpsDebugChart.class)
public class DarkGraphTpsMixin {
   @ModifyConstant(method = "*", constant = @Constant(intValue = -6745839), require = 0)
   private int astra$tick(int colour) {
      return Effects.darkGraph ? 0xFF3A86B8 : colour;
   }

   @ModifyConstant(method = "*", constant = @Constant(intValue = -4548257), require = 0)
   private int astra$tasks(int colour) {
      return Effects.darkGraph ? 0xFF7A5BC9 : colour;
   }

   @ModifyConstant(method = "*", constant = @Constant(intValue = -10547572), require = 0)
   private int astra$other(int colour) {
      return Effects.darkGraph ? 0xFF2D2F45 : colour;
   }
}
