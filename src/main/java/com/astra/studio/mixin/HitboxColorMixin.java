package com.astra.studio.mixin;

import com.astra.studio.view.HitboxColor;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin({EntityHitboxDebugRenderer.class})
public abstract class HitboxColorMixin {
   @ModifyArg(
      method = {"showHitboxes"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/gizmos/GizmoStyle;stroke(I)Lnet/minecraft/gizmos/GizmoStyle;",
         ordinal = 0
      )}
   )
   private int astra$box(int color) {
      return HitboxColor.box(color);
   }

   @ModifyArg(
      method = {"showHitboxes"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/gizmos/GizmoStyle;stroke(I)Lnet/minecraft/gizmos/GizmoStyle;",
         ordinal = 2
      )}
   )
   private int astra$eye(int color) {
      return HitboxColor.eye(color);
   }

   @ModifyArg(
      method = {"showHitboxes"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/gizmos/Gizmos;arrow(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;I)Lnet/minecraft/gizmos/GizmoProperties;",
         ordinal = 0
      )},
      index = 2
   )
   private int astra$view(int color) {
      return HitboxColor.view(color);
   }
}
