package com.astra.studio.cosmetic;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import com.mojang.math.Axis;

public final class FirstPersonPet {
   static boolean layerDrew;
   static boolean layerDrew2;
   public static int drawsForTest;

   public static void render(PoseStack matrices, SubmitNodeCollector collector) {
      boolean drewAlready = layerDrew;
      boolean drewAlready2 = layerDrew2;
      layerDrew2 = false;
      layerDrew = false;

      try {
         if (!drewAlready) {
            PetWalk.use(0);
            render(matrices, collector, Cosmetics.selected(Cosmetics.Slot.PET));
         }

         if (!drewAlready2) {
            PetWalk.use(1);
            render(matrices, collector, Cosmetics.selectedSecond());
         }
      } finally {
         PetWalk.use(0);
      }
   }

   private static void render(PoseStack matrices, SubmitNodeCollector collector, Cosmetics.Def def) {
      ModConfig c = ModConfig.get();
      if (c.petFirstPerson && AccessControl.isAllowed()) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer p = mc.player;
         if (p != null && mc.level != null && mc.getCameraEntity() == p && mc.options.getCameraType().isFirstPerson()) {
            if (!p.isInvisible() && !p.isSpectator() && !p.isSleeping()) {
               if (def != null && def.anchor() == Cosmetics.Anchor.GROUND) {
                  float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
                  double x = Mth.lerp(pt, p.xOld, p.getX());
                  double y = Mth.lerp(pt, p.yOld, p.getY());
                  double z = Mth.lerp(pt, p.zOld, p.getZ());
                  float body = Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot);
                  float age = p.tickCount + pt;
                  float size = p.getScale();
                  boolean crouch = p.isCrouching();
                  PetWalk.prepare(y, crouch, size, false);
                  if (!(PetWalk.frame(age).ride() > 0.3F)) {
                     Vec3 cam = mc.gameRenderer.getMainCamera().position();
                     int light = mc.getEntityRenderDispatcher().getPackedLightCoords(p, pt);
                     matrices.pushPose();
                     float sits = PetWalk.carrying(p);
                     matrices.translate(
                        x - cam.x, y - cam.y + (crouch ? size * -2.0F / 16.0F : 0.0F) - 0.55F * sits * size, z - cam.z
                     );
                     matrices.scale(size, size, size);
                     matrices.mulPose(Axis.YP.rotationDegrees(180.0F - body));
                     matrices.scale(-1.0F, -1.0F, 1.0F);
                     matrices.scale(0.9375F, 0.9375F, 0.9375F);
                     matrices.translate(0.0F, -1.501F, 0.0F);
                     Cosmetics.Baked baked = Cosmetics.baked(def, false);
                     Cosmetics.animateLive(def, baked, age, Math.min(1.0F, p.walkAnimation.speed(pt)));
                     float lift = Cosmetics.height(def);
                     if (lift != 0.0F) {
                        matrices.translate(0.0F, -lift / 16.0F, 0.0F);
                     }

                     CosmeticLayer.submit(collector, matrices, def, baked, light);
                     CosmeticLayer.petHat(collector, matrices, def, baked, light, age, 0.0F, size);
                     matrices.popPose();
                     drawsForTest++;
                  }
               }
            }
         }
      }
   }

   private FirstPersonPet() {
   }
}
