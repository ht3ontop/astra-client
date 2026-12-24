package com.astra.mixin;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(KeyboardHandler.class)
public interface KeyboardAccessor {
   /** handleDebugKeys: what Minecraft does for F3 + a key. */
   @Invoker("handleDebugKeys")
   boolean astra$handleDebugKeys(KeyEvent key);
}
