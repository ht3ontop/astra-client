package com.astra.carpet;

import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.protocol.PacketFlow;

/** Carpet PVP's FakeClientConnection: a connection to nowhere that never closes by itself. */
public class FakeConnection extends Connection {
   public FakeConnection() {
      super(PacketFlow.SERVERBOUND);
      // Makes isConnected true (ender pearls teleport fake players) without any real channel set-up.
      ((com.astra.mixin.ConnectionAccessor)(Object)this).astra$setChannel(new EmbeddedChannel());
   }

   @Override
   public boolean isConnected() {
      return true;
   }

   @Override
   public void setReadOnly() {
   }

   @Override
   public void handleDisconnection() {
   }

   @Override
   public void setListenerForServerboundHandshake(PacketListener listener) {
   }

   @Override
   public <T extends PacketListener> void setupInboundProtocol(ProtocolInfo<T> info, T listener) {
   }

   @Override
   public void setupOutboundProtocol(ProtocolInfo<?> info) {
   }
}
