package com.astra.mixin;

import com.astra.Cosmetics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset.ResourceTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.PlayerSkin;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractClientPlayer.class)
public class CapeMixin {
   @ModifyReturnValue(method = "getSkin", at = @At("RETURN"))
   private PlayerSkin astra$cape(PlayerSkin skin) {
      if (skin == null) {
         return null;
      }

      // A menu card's stand-in: your own skin (it has none of its own), with the card's cape only.
      java.util.UUID self = ((Entity)(Object)this).getUUID();
      if (Cosmetics.standInFor(self) != null) {
         net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
         var info = mc.player == null || mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
         if (info != null) {
            skin = com.astra.OwnSkin.apply(info.getSkin());
         }

         // Without your cape (other cape mods put theirs on your skin): until the card's cape has
         // loaded, the card shows none rather than yours.
         skin = new PlayerSkin(skin.body(), null, null, skin.model(), skin.secure());
      }

      // Your new skin (changed in Astra) before the server knows it; Anti Alt's skin wins.
      if (Cosmetics.isMe(((Entity)(Object)this).getUUID()) && !(com.astra.Effects.antiAlt && !com.astra.Effects.antiAltSkin.isBlank())) {
         skin = com.astra.OwnSkin.apply(skin);
      }

      // A studio cape or back item is on: no second cape through it (Astra's, Minecraft's or another mod's).
      if (Cosmetics.isMe(((Entity)(Object)this).getUUID()) && Cosmetics.studioBackCovers()) {
         return new PlayerSkin(skin.body(), null, skin.elytra(), skin.model(), skin.secure());
      }

      Cosmetics.Cosmetic c = Cosmetics.worn(((Entity)(Object)this).getUUID(), "cape");
      if (c == null) {
         return skin;
      }

      int tint = com.astra.Extras.tintOf(((Entity)(Object)this).getUUID(), "cape");
      Identifier tex = tint >= 0 ? Cosmetics.tintedTexture(c, tint) : Cosmetics.capeTexture(c);
      if (tex == null) {
         return skin;
      }

      ResourceTexture cape = new ResourceTexture(tex, tex);
      return new PlayerSkin(skin.body(), cape, cape, skin.model(), skin.secure());
   }
}
