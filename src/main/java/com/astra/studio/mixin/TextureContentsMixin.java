package com.astra.studio.mixin;

import com.astra.studio.glow.GlintColor;
import com.astra.studio.view.BreakColor;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({TextureContents.class})
public abstract class TextureContentsMixin {
   @Inject(
      method = {"load"},
      at = {@At("RETURN")}
   )
   private static void astra$breakColor(ResourceManager manager, Identifier id, CallbackInfoReturnable<TextureContents> cir) {
      BreakColor.tint(id, ((TextureContents)cir.getReturnValue()).image());
      GlintColor.tintLoaded(manager, id, ((TextureContents)cir.getReturnValue()).image());
   }
}
