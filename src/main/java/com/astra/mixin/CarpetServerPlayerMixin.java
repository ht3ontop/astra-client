package com.astra.mixin;

import com.astra.carpet.ActionPack;
import com.astra.carpet.ActionPackHolder;
import com.astra.carpet.CarpetPvp;
import com.mojang.authlib.GameProfile;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Carpet PVP: every server player has an action pack, run at the start of its tick. */
@Mixin(ServerPlayer.class)
public abstract class CarpetServerPlayerMixin implements ActionPackHolder {
   @Unique
   private ActionPack astra$actionPack;

   @Override
   public ActionPack astra$getActionPack() {
      return this.astra$actionPack;
   }

   @Inject(method = "<init>", at = @At("RETURN"))
   private void astra$makeActionPack(MinecraftServer server, ServerLevel level, GameProfile profile, ClientInformation cli, CallbackInfo ci) {
      this.astra$actionPack = new ActionPack((ServerPlayer)(Object)this);
   }

   @Inject(method = "tick", at = @At("HEAD"))
   private void astra$runActionPack(CallbackInfo ci) {
      if (CarpetPvp.on()) {
         this.astra$actionPack.onUpdate();
      }
   }
}
