package com.astra.studio.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.nio.ByteBuffer;
import com.astra.studio.view.ClearView;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({FogRenderer.class})
public abstract class FogMixin {
   @WrapOperation(
      method = {"setupFog"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/fog/FogRenderer;updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"
      )}
   )
   private void astra$noFog(
      FogRenderer self,
      ByteBuffer buffer,
      int index,
      Vector4f color,
      float envStart,
      float envEnd,
      float distStart,
      float distEnd,
      float skyEnd,
      float cloudEnd,
      Operation<Void> original
   ) {
      if (ClearView.removeFog()) {
         float far = 1000000.0F;
         original.call(new Object[]{self, buffer, index, color, far, far, far, far, far, far});
      } else {
         original.call(new Object[]{self, buffer, index, color, envStart, envEnd, distStart, distEnd, skyEnd, cloudEnd});
      }
   }

   @Inject(
      method = {"setupFog"},
      at = {@At(
         value = "INVOKE",
         shift = Shift.AFTER,
         target = "Lnet/minecraft/client/renderer/fog/environment/FogEnvironment;setupFog(Lnet/minecraft/client/renderer/fog/FogData;Lnet/minecraft/client/Camera;Lnet/minecraft/client/multiplayer/ClientLevel;FLnet/minecraft/client/DeltaTracker;)V"
      )}
   )
   private void astra$noFogData(CallbackInfoReturnable<?> cir, @Local FogData data) {
      if (ClearView.removeFog()) {
         float far = 1000000.0F;
         data.environmentalStart = far;
         data.environmentalEnd = far;
         data.skyEnd = far;
         data.cloudEnd = far;
      }
   }
}
