package com.astra.mixin;

import com.astra.AsyncLog;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.components.ChatComponent;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Chat lines go to latest.log on a background thread: a busy disk can't freeze the game any more (see AsyncLog). */
@Mixin(ChatComponent.class)
public class AsyncChatLogMixin {
   @WrapOperation(
      method = "logChatMessage",
      at = @At(value = "INVOKE", target = "Lorg/slf4j/Logger;info(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V", remap = false)
   )
   private void astra$tagged(Logger log, String fmt, Object a, Object b, Operation<Void> original) {
      AsyncLog.run(() -> original.call(log, fmt, a, b));
   }

   @WrapOperation(
      method = "logChatMessage",
      at = @At(value = "INVOKE", target = "Lorg/slf4j/Logger;info(Ljava/lang/String;Ljava/lang/Object;)V", remap = false)
   )
   private void astra$plain(Logger log, String fmt, Object a, Operation<Void> original) {
      AsyncLog.run(() -> original.call(log, fmt, a));
   }
}
