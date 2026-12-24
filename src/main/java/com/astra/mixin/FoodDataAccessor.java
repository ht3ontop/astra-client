package com.astra.mixin;

import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** AppleSkin: the exhaustion level (only known on the singleplayer server's player). */
@Mixin(FoodData.class)
public interface FoodDataAccessor {
   @Accessor("exhaustionLevel")
   float astra$exhaustion();
}
