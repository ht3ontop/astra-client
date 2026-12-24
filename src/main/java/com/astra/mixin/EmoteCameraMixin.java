package com.astra.mixin;

import com.astra.EmoteCam;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First person while you emote: the view stays still; lying emotes only lower your eyes (see EmoteCam). */
@Mixin(Camera.class)
public abstract class EmoteCameraMixin {
   @Shadow
   protected abstract void setPosition(Vec3 pos);

   @Inject(method = "setup", at = @At("TAIL"))
   private void astra$emoteView(CallbackInfo ci) {
      Camera cam = (Camera)(Object)this;
      if (cam.isDetached()) {
         return;
      }

      float drop = EmoteCam.drop();
      if (drop > 0.0F) {
         this.setPosition(cam.position().add(0.0, -drop, 0.0));
      }
   }
}
