package com.astra.mixin;

import com.astra.Badges;
import com.astra.compat.Gui;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerTabOverlay.class)
public class PlayerListHudMixin {
   @ModifyReturnValue(method = "getNameForDisplay", at = @At("RETURN"))
   private Component astra$logo(Component name, @Local(argsOnly = true) PlayerInfo entry) {
      // VIP nametag style on the name in the tab list too (animated, it's drawn every frame).
      var disguise = com.astra.disguise.Disguises.on(Gui.profileId(entry));
      if (disguise != null) {
         return Badges.withLogo(Gui.profileId(entry), com.astra.disguise.Disguises.displayName(disguise, name));
      }

      name = com.astra.Modules.antiAltName(name);
      name = com.astra.Extras.styleNameIn(name, Gui.profileId(entry), entry.getProfile().name());
      // Totem pops behind the name (what the TotemCounter mod showed there).
      int pops = com.astra.Effects.popsInTab && com.astra.Effects.popCounter ? com.astra.CombatTracker.pops(Gui.profileId(entry)) : 0;
      if (pops > 0) {
         name = name.copy().append(net.minecraft.network.chat.Component.literal(" ×" + pops)
            .setStyle(net.minecraft.network.chat.Style.EMPTY.withColor(com.astra.Effects.popColorFor(pops) & 0xFFFFFF).withBold(true)));
      }

      // Tier Tagger / Tiers in the tab list.
      name = com.astra.TierLists.decorate(Gui.profileId(entry), name, true);
      return Badges.withLogo(Gui.profileId(entry), name);
   }
}
