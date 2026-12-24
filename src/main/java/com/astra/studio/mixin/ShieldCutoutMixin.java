package com.astra.studio.mixin;

import java.util.function.Function;
import com.astra.studio.compat.Compat;
import com.astra.studio.view.ItemOpacity;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.client.model.object.equipment.ShieldModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin({ShieldModel.class})
public abstract class ShieldCutoutMixin {
   @ModifyArg(
      method = {"<init>"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/model/Model;<init>(Lnet/minecraft/client/model/geom/ModelPart;Ljava/util/function/Function;)V"
      )},
      index = 1
   )
   private static Function<Identifier, RenderType> astra$cutout(Function<Identifier, RenderType> solid) {
      return texture -> ItemOpacity.current < 1.0F ? Compat.translucent(texture) : Compat.shieldCutout(texture);
   }
}
