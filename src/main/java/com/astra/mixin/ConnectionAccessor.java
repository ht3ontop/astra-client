package com.astra.mixin;

import io.netty.channel.Channel;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Practice Bot: the bots' connection gets a channel that goes nowhere. */
@Mixin(Connection.class)
public interface ConnectionAccessor {
   @Accessor("channel")
   void astra$setChannel(Channel channel);
}
