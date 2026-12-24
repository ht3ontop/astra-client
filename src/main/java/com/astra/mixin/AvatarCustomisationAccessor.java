package com.astra.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Menu card stand-ins: which skin parts (cape, hat layer, sleeves...) they show, like you. */
@Mixin(Avatar.class)
public interface AvatarCustomisationAccessor {
   @Accessor("DATA_PLAYER_MODE_CUSTOMISATION")
   static EntityDataAccessor<Byte> astra$customisation() {
      throw new AssertionError();
   }
}
