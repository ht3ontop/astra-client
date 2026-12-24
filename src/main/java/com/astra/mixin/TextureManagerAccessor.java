package com.astra.mixin;

import java.util.Map;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Every loaded texture (LiveStyles looks through the atlases for the one holding a picture). */
@Mixin(TextureManager.class)
public interface TextureManagerAccessor {
   @Accessor("byPath")
   Map<Identifier, AbstractTexture> astra$byPath();
}
