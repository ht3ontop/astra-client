package com.astra.mixin;

import com.astra.Effects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bad Optimizations: animated textures stand still while a menu covers the world or the window is in the background. */
@Mixin(TextureAtlas.class)
public abstract class BadOptAnimMixin {
   @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
   private void astra$freeze(CallbackInfo ci) {
      if (!Effects.badOpt || !Effects.badSlowAnimTextures) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && (!mc.isWindowActive() || mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen))) {
         ci.cancel();
      }
   }
}
