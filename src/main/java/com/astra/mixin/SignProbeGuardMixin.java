package com.astra.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sign editor: lines like in a vanilla game, so servers can't see your mods through it (see SignProbeGuard). */
@Mixin(AbstractSignEditScreen.class)
public abstract class SignProbeGuardMixin {
   @Inject(method = "<init>(Lnet/minecraft/world/level/block/entity/SignBlockEntity;ZZLnet/minecraft/network/chat/Component;)V", at = @At("RETURN"))
   private void astra$vanillaLines(SignBlockEntity sign, boolean front, boolean filtered, Component title, CallbackInfo ci) {
      SignEditAccessor self = (SignEditAccessor)this;
      Component[] lines = self.astra$text().getMessages(filtered);
      com.astra.SignProbeGuard.clean(lines, self.astra$messages());
   }
}
