package com.astra.carpet;

import java.util.Set;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;

/** Carpet PVP's NetHandlerPlayServerFake: sends nothing; idling and double logins only kill the fake. */
public class FakeNetHandler extends ServerGamePacketListenerImpl {
   public FakeNetHandler(MinecraftServer server, Connection connection, ServerPlayer player, CommonListenerCookie cookie) {
      super(server, connection, player, cookie);
   }

   @Override
   public void send(Packet<?> packet) {
   }

   @Override
   public void send(Packet<?> packet, io.netty.channel.ChannelFutureListener listener) {
   }

   @Override
   public void disconnect(Component message) {
      if (message.getContents() instanceof TranslatableContents text
         && (text.getKey().equals("multiplayer.disconnect.idling") || text.getKey().equals("multiplayer.disconnect.duplicate_login"))) {
         ((FakePlayer)this.player).kill(message);
      }
   }

   @Override
   public void teleport(PositionMoveRotation pos, Set<Relative> relative) {
      super.teleport(pos, relative);
      if (this.player.level().getPlayerByUUID(this.player.getUUID()) != null) {
         this.resetPosition();
         this.player.level().getChunkSource().move(this.player);
      }
   }
}
