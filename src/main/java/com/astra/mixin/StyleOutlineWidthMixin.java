package com.astra.mixin;

import com.astra.styles.PlayerOutline;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** the player outline: the neon glow post effect in the chosen width. */
@Mixin(LevelRenderer.class)
public class StyleOutlineWidthMixin {
   @ModifyArg(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ShaderManager;getPostChain(Lnet/minecraft/resources/Identifier;Ljava/util/Set;)Lnet/minecraft/client/renderer/PostChain;"), index = 0)
   private Identifier astra$styleOutlineWidth(Identifier id) {
      return PlayerOutline.postEffect(id);
   }
}
