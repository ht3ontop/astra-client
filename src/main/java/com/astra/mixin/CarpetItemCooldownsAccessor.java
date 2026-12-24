package com.astra.mixin;

import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemCooldowns;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemCooldowns.class)
public interface CarpetItemCooldownsAccessor {
   @Accessor("cooldowns")
   Map<Identifier, ?> astra$cooldowns();

   @Accessor("tickCount")
   int astra$tickCount();
}
