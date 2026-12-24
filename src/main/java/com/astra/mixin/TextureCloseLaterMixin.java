package com.astra.mixin;

import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Astra's own textures (menu pictures, previews, covers...) are closed a few ticks after they are
 * released instead of at once: mods that cache the GUI between frames (HUD batching / caching mods)
 * may still draw them once more, and drawing a closed texture crashes the game.
 */
@Mixin(TextureManager.class)
public class TextureCloseLaterMixin {
   @Inject(method = "safeClose", at = @At("HEAD"), cancellable = true)
   private void astra$closeLater(Identifier id, AbstractTexture texture, CallbackInfo ci) {
      if (id != null && "astra".equals(id.getNamespace())) {
         com.astra.compat.CloseLater.add(texture);
         ci.cancel();
      }
   }

   @Inject(method = "tick", at = @At("TAIL"))
   private void astra$tick(CallbackInfo ci) {
      com.astra.compat.CloseLater.tick();
   }
}
