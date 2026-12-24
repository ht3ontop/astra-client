package com.astra.studio.view;

import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.ui.Backgrounds;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import org.joml.Vector3f;

public final class OwnSky {
   private static final float SUN = 0.3F;
   private static final float MOON = 0.24F;

   public static boolean sun() {
      return ready(ModConfig.get().skySunImage);
   }

   public static boolean moon() {
      return ready(ModConfig.get().skyMoonImage);
   }

   private static boolean ready(String name) {
      Minecraft mc = Minecraft.getInstance();
      return !name.isEmpty() && mc.level != null && AccessControl.isAllowed() && RealSky.normalSky(mc.level) && Backgrounds.get(name) != null;
   }

   public static void render(PoseStack matrices, SubmitNodeCollector collector) {
      boolean sun = sun();
      boolean moon = moon();
      if (sun || moon) {
         Minecraft mc = Minecraft.getInstance();
         float dry = 1.0F - Math.max(0.0F, Math.min(1.0F, mc.level.getRainLevel(1.0F)));
         if (!(dry < 0.05F)) {
            float angle = RealSky.sunAngle(RealSky.dayTime(mc));
            float x = -((float)Math.sin(angle));
            float y = (float)Math.cos(angle);
            float dist = Math.max(20.0F, Math.min(200.0F, mc.options.getEffectiveRenderDistance() * 16.0F * 0.7F));
            if (sun) {
               body(matrices, collector, Backgrounds.get(ModConfig.get().skySunImage), x, y, dist, 0.3F, dry);
            }

            if (moon) {
               body(matrices, collector, Backgrounds.get(ModConfig.get().skyMoonImage), -x, -y, dist, 0.24F, dry);
            }
         }
      }
   }

   private static void body(PoseStack matrices, SubmitNodeCollector collector, Backgrounds.Image img, float x, float y, float dist, float half, float alpha) {
      if (img != null && !(y < -0.3F)) {
         float s = half * dist;
         float most = Math.max(img.width(), img.height());
         float w = s * img.width() / most;
         float h = s * img.height() / most;
         Vector3f dir = new Vector3f(x, y, 0.0F);
         Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F).rotate(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
         up.sub(new Vector3f(dir).mul(up.dot(dir)));
         if (!(up.lengthSquared() < 1.0E-4F)) {
            up.normalize();
            Vector3f right = new Vector3f(dir).cross(up).mul(w);
            up.mul(h);
            dir.mul(dist);
            int color = GroundFx.argb(16777215, alpha);
            matrices.pushPose();
            collector.submitCustomGeometry(matrices, Compat.translucent(img.id()), (pose, vc) -> {
               corner(vc, pose, dir, right, up, -1.0F, -1.0F, color);
               corner(vc, pose, dir, right, up, 1.0F, -1.0F, color);
               corner(vc, pose, dir, right, up, 1.0F, 1.0F, color);
               corner(vc, pose, dir, right, up, -1.0F, 1.0F, color);
            });
            matrices.popPose();
         }
      }
   }

   private static void corner(VertexConsumer vc, Pose pose, Vector3f mid, Vector3f right, Vector3f up, float r, float u, int color) {
      GroundFx.vertex(
         vc,
         pose,
         mid.x + right.x * r + up.x * u,
         mid.y + right.y * r + up.y * u,
         mid.z + right.z * r + up.z * u,
         r > 0.0F ? 1.0F : 0.0F,
         u > 0.0F ? 0.0F : 1.0F,
         color
      );
   }

   private OwnSky() {
   }
}
