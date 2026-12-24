package com.astra.mixin;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fix for the Skyboxify mod: it reads RenderSystem's model-view matrix while the sky is extracted,
 * but Minecraft only puts the camera's rotation into that matrix later in the frame. So every sky
 * layer was drawn without the camera's rotation and stuck to the screen while you looked around.
 * Here it gets the camera's real view rotation instead (what Minecraft multiplies in afterwards).
 */
@Pseudo
@Mixin(targets = "btw.lowercase.skyboxify.skybox.renderer.SkyExtractor", remap = false)
public class SkyboxifyCameraFixMixin {
   @Redirect(
      method = "createSubmit",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getModelViewMatrix()Lorg/joml/Matrix4f;", remap = false),
      remap = false,
      require = 0
   )
   private Matrix4f astra$cameraView() {
      net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
      return new Matrix4f().rotation(mc.gameRenderer.getMainCamera().rotation().conjugate(new Quaternionf()));
   }
}
