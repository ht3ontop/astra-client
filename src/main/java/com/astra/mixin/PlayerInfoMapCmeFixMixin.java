package com.astra.mixin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla 1.21.11 resolves player-head / skin profiles on a worker thread and, while doing so,
 * iterates {@code playerInfoMap.values()}. The render thread mutates the same HashMap on every
 * join/leave, so the worker can throw a ConcurrentModificationException that crashes the client
 * once the render thread joins the future. A ConcurrentHashMap has weakly consistent iterators
 * and never throws CME, which removes the race without changing behaviour.
 */
@Mixin(ClientPacketListener.class)
public abstract class PlayerInfoMapCmeFixMixin {
   @Shadow @Final @Mutable
   private Map<UUID, PlayerInfo> playerInfoMap;

   @Inject(method = "<init>", at = @At("TAIL"))
   private void astra$concurrentPlayerInfoMap(CallbackInfo ci) {
      this.playerInfoMap = new ConcurrentHashMap<>(this.playerInfoMap);
   }
}
