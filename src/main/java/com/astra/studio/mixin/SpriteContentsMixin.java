package com.astra.studio.mixin;

import com.astra.studio.view.AncientColor;
import com.astra.studio.view.GlowOres;
import com.astra.studio.view.SnowColor;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({SpriteContents.class})
public abstract class SpriteContentsMixin {
   @Shadow
   @Final
   private NativeImage originalImage;

   @Inject(
      method = {"<init>(Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/resources/metadata/animation/FrameSize;Lcom/mojang/blaze3d/platform/NativeImage;Ljava/util/Optional;Ljava/util/List;Ljava/util/Optional;)V"},
      at = {@At("TAIL")}
   )
   private void astra$ancientColor(CallbackInfo ci) {
      AncientColor.onSpriteLoaded(((SpriteContents)(Object)this).name(), this.originalImage);
      SnowColor.onSpriteLoaded(((SpriteContents)(Object)this).name(), this.originalImage);
      GlowOres.onSpriteLoaded(((SpriteContents)(Object)this).name(), this.originalImage);
   }
}
