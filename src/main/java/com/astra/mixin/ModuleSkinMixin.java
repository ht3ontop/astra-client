package com.astra.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.astra.Effects;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Anti Alt: your own skin replaced by another player's (only on your screen). */
@Mixin(PlayerInfo.class)
public class ModuleSkinMixin {
   @ModifyReturnValue(method = "getSkin", at = @At("RETURN"))
   private PlayerSkin astra$antiAltSkin(PlayerSkin skin) {
      if (!Effects.antiAlt || Effects.antiAltSkin.isBlank()) {
         return skin;
      }

      PlayerInfo self = (PlayerInfo)(Object)this;
      if (!self.getProfile().id().equals(net.minecraft.client.Minecraft.getInstance().getUser().getProfileId())) {
         return skin;
      }

      net.minecraft.resources.Identifier tex = com.astra.MiniMeFeature.skinTexture(Effects.antiAltSkin.trim());
      if (tex == null) {
         return skin;
      }

      return new PlayerSkin(new net.minecraft.core.ClientAsset.ResourceTexture(tex, tex), skin.cape(), skin.elytra(), com.astra.MiniMeFeature.skinSlim(Effects.antiAltSkin.trim()) ? net.minecraft.world.entity.player.PlayerModelType.SLIM : net.minecraft.world.entity.player.PlayerModelType.WIDE, false);
   }
}
