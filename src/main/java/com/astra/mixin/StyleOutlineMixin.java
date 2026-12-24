package com.astra.mixin;

import com.astra.styles.PlayerOutline;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** the player outline: players get the glow outline. */
@Mixin(Minecraft.class)
public class StyleOutlineMixin {
   @ModifyReturnValue(method = "shouldEntityAppearGlowing", at = @At("RETURN"))
   private boolean astra$styleOutline(boolean glowing, Entity entity) {
      return glowing || PlayerOutline.outlines(entity);
   }
}
