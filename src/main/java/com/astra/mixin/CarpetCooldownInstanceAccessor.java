package com.astra.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.world.item.ItemCooldowns$CooldownInstance")
public interface CarpetCooldownInstanceAccessor {
   @Accessor("endTime")
   int astra$endTime();
}
