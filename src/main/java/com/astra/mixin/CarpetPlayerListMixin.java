package com.astra.mixin;

import com.astra.carpet.FakeNetHandler;
import com.astra.carpet.FakePlayer;
import com.mojang.authlib.GameProfile;
import net.minecraft.network.Connection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Carpet PVP: fake players get the fake network handler, and stay fake when they respawn. */
@Mixin(PlayerList.class)
public abstract class CarpetPlayerListMixin {
   @Redirect(method = "placeNewPlayer", at = @At(value = "NEW", target = "(Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/network/Connection;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/server/network/CommonListenerCookie;)Lnet/minecraft/server/network/ServerGamePacketListenerImpl;"))
   private ServerGamePacketListenerImpl astra$fakeHandler(MinecraftServer server, Connection connection, ServerPlayer player, CommonListenerCookie cookie) {
      return player instanceof FakePlayer ? new FakeNetHandler(server, connection, player, cookie) : new ServerGamePacketListenerImpl(server, connection, player, cookie);
   }

   @Redirect(method = "respawn", at = @At(value = "NEW", target = "(Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/server/level/ServerLevel;Lcom/mojang/authlib/GameProfile;Lnet/minecraft/server/level/ClientInformation;)Lnet/minecraft/server/level/ServerPlayer;"))
   private ServerPlayer astra$fakeRespawn(MinecraftServer server, ServerLevel level, GameProfile profile, ClientInformation cli, ServerPlayer old, boolean alive, net.minecraft.world.entity.Entity.RemovalReason reason) {
      return old instanceof FakePlayer ? FakePlayer.respawnFake(server, level, profile, cli) : new ServerPlayer(server, level, profile, cli);
   }
}
