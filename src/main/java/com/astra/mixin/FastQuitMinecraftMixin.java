package com.astra.mixin;

import com.astra.fastquit.FastQuit;
import com.astra.fastquit.FastQuitSettings;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fast Quit (FastQuit port): leaving a singleplayer world doesn't wait for the integrated server to
 * finish saving; it keeps saving in the background. Closing or crashing the game waits for it.
 */
@Mixin(Minecraft.class)
public abstract class FastQuitMinecraftMixin {
   @Shadow
   private boolean isLocalServer;

   private static final String DISCONNECT = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V";

   /** The "while (!server.isShutdown()) runTick()" loop: report "shut down" at once and let it save in the background. */
   @WrapOperation(method = DISCONNECT, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/server/IntegratedServer;isShutdown()Z"))
   private boolean astra$fastquitDontWaitForServer(IntegratedServer server, Operation<Boolean> original) {
      if (!FastQuit.enabled()) {
         return original.call(server);
      }
      FastQuit.onDisconnect(server);
      return true;
   }

   @WrapOperation(method = DISCONNECT, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;setScreenAndShow(Lnet/minecraft/client/gui/screens/Screen;)V"))
   private void astra$fastquitDontShowSavingScreen(Minecraft client, Screen screen, Operation<Void> original) {
      if (!FastQuit.enabled() || FastQuitSettings.renderSavingScreen && this.isLocalServer) {
         original.call(client, screen);
      } else {
         client.setScreen(screen);
      }
   }

   @Inject(method = "destroy", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;disconnectWithProgressScreen()V", shift = At.Shift.AFTER))
   private void astra$fastquitWaitOnShutdown(CallbackInfo ci) {
      FastQuit.exit();
   }

   @Inject(method = "crash", at = @At("HEAD"))
   private static void astra$fastquitWaitOnCrash(CallbackInfo ci) {
      FastQuit.exit();
   }
}
