package com.astra.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Practice Bot: players can't be hurt until their client says it finished loading. A bot has no
 * client, so it says so itself right after joining.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerGamePacketListenerInvoker {
   @Invoker("markClientLoaded")
   void astra$markClientLoaded();
}
