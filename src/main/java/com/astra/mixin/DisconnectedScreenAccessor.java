package com.astra.mixin;

import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.network.DisconnectionDetails;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Why the server let you go (for Reconnect's "Fix session" button). */
@Mixin(DisconnectedScreen.class)
public interface DisconnectedScreenAccessor {
   @Accessor("details")
   DisconnectionDetails astra$details();
}
