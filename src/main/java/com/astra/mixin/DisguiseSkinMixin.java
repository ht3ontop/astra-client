package com.astra.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Name & Skin Changer: a disguised player wears the profile's skin (in the world and the tab list). */
@Mixin(PlayerInfo.class)
public class DisguiseSkinMixin {
   @ModifyReturnValue(method = "getSkin", at = @At("RETURN"))
   private PlayerSkin astra$disguiseSkin(PlayerSkin skin) {
      return com.astra.disguise.Disguises.skin(((PlayerInfo)(Object)this).getProfile().id(), skin);
   }
}
