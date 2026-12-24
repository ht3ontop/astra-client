package com.astra.mixin;

import com.astra.Bend;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;

@Mixin(ModelPart.class)
public class ModelPartMixin {
   @Shadow
   @Final
   private List<ModelPart.Cube> cubes;

   // A part bent by an emote (elbow, knee, waist) is drawn in two bent halves instead of one box.
   // Wraps this.compile(...) in render() rather than a cancellable inject in compile(): no CallbackInfo per part drawn.
   @WrapWithCondition(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/geom/ModelPart;compile(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
   private boolean astra$bend(ModelPart self, PoseStack.Pose entry, VertexConsumer vc, int light, int overlay, int color) {
      Float angle = Bend.angle(self);
      if (angle != null) {
         Bend.compile(this.cubes, entry, vc, light, overlay, color, angle);
         return false;
      }

      return true;
   }
}
