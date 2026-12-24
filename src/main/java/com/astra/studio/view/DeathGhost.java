package com.astra.studio.view;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.glow.AdditiveGlow;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

public final class DeathGhost {
   private static final Identifier DISC = Identifier.fromNamespaceAndPath("astrax", "fx/ghost_disc");
   private static final Identifier WHITE = Identifier.fromNamespaceAndPath("astrax", "fx/white");
   private static final float LIFE = 2.6F;
   private static final float FADE = 0.9F;
   private static final float[] GROW = new float[]{0.0F, 0.55F, 1.25F, 2.3F};
   private static final float[] POWER = new float[]{1.0F, 0.45F, 0.2F, 0.1F};
   private static final int[] TINT = new int[]{16777215, 15128831, 11111423, 11111423};
   public static boolean mobsForTest;
   private static final List<DeathGhost.Ghost> GHOSTS = new ArrayList<>();
   private static final Set<Integer> SHOWN = new HashSet<>();
   private static boolean texturesReady;

   public static void tick(Minecraft mc) {
      if (mc.level != null && mc.player != null && ModConfig.get().deathGhostOn && AccessControl.isAllowed()) {
         long now = Util.getMillis();
         GHOSTS.removeIf(g -> (float)(now - g.start) > 2600.0F);
         Set<Integer> dead = null;

         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof LivingEntity living && living.isDeadOrDying() && (e instanceof Player || mobsForTest) && !e.isSpectator()) {
               if (dead == null) {
                  dead = new HashSet<>();
               }

               dead.add(e.getId());
               if (SHOWN.add(e.getId())) {
                  start(living);
               }
            }
         }

         if (dead == null) {
            SHOWN.clear();
         } else {
            SHOWN.retainAll(dead);
         }
      } else {
         GHOSTS.clear();
         SHOWN.clear();
      }
   }

   private static void start(LivingEntity e) {
      double floor = GroundFx.ground(e.level(), e.getX(), e.getY() + 0.3, e.getZ(), 4.0);
      if (GHOSTS.size() >= 12) {
         GHOSTS.remove(0);
      }

      GHOSTS.add(
         new DeathGhost.Ghost(e == Minecraft.getInstance().player, e.position(), Double.isNaN(floor) ? e.getY() : floor, Util.getMillis())
      );
   }

   public static boolean hides(LivingEntity e) {
      return e.isDeadOrDying() && SHOWN.contains(e.getId()) && AccessControl.isAllowed();
   }

   public static int countForTest() {
      return GHOSTS.size();
   }

   public static void render(PoseStack matrices, SubmitNodeCollector collector) {
      if (!GHOSTS.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            textures(mc);
            Vec3 cam = mc.gameRenderer.getMainCamera().position();
            long now = Util.getMillis();

            for (DeathGhost.Ghost g : GHOSTS) {
               if (!g.self || !mc.options.getCameraType().isFirstPerson()) {
                  float t = (float)(now - g.start) / 1000.0F;
                  float fade = Math.min(1.0F, Math.max(0.0F, (2.6F - t) / 0.9F));
                  float in = ease(Math.min(1.0F, t / 0.28F));
                  double dx = g.at.x - cam.x;
                  double dz = g.at.z - cam.z;
                  matrices.pushPose();
                  matrices.translate(dx, g.floor - cam.y + 0.03, dz);
                  float r = 1.75F * ease(Math.min(1.0F, t / 0.4F)) * (1.0F + 0.02F * (float)Math.sin(t * 5.0F));
                  collector.submitCustomGeometry(
                     matrices, Compat.glow(DISC), (pose, vc) -> GroundFx.flat(vc, pose, -r, -r, r, -r, r, r, -r, r, 0.0F, GroundFx.argb(16777215, fade))
                  );
                  matrices.popPose();
                  float up = 0.12F + 0.3F * ease(Math.min(1.0F, t / 1.1F)) + 0.5F * (1.0F - fade) + 0.03F * (float)Math.sin(t * 3.2F);
                  matrices.pushPose();
                  matrices.translate(dx, g.at.y - cam.y + up, dz);
                  matrices.mulPose(Axis.YP.rotation((float)Math.atan2(-dx, -dz)));
                  float s = 0.05859375F * (0.85F + 0.15F * in);
                  matrices.scale(s, s, s);
                  float arms = 62.0F * ease(Math.min(1.0F, t / 0.35F)) + 3.0F * (float)Math.sin(t * 2.4F);

                  for (int i = GROW.length - 1; i >= 0; i--) {
                     float power = fade * in * POWER[i];
                     figure(
                        matrices,
                        collector,
                        i == 0 ? Compat.glow(WHITE) : AdditiveGlow.of(WHITE),
                        GROW[i],
                        arms,
                        i == 0 ? GroundFx.argb(TINT[i], power) : GroundFx.light(TINT[i], power)
                     );
                  }

                  matrices.popPose();
               }
            }
         }
      }
   }

   private static void figure(PoseStack m, SubmitNodeCollector collector, RenderType type, float g, float arms, int color) {
      collector.submitCustomGeometry(m, type, (pose, vc) -> {
         GroundFx.box(vc, pose, -4.0F - g, 24.0F, -4.0F - g, 4.0F + g, 32.0F + g, 4.0F + g, color);
         GroundFx.box(vc, pose, -4.0F - g, -g, -2.0F - g, 4.0F + g, 24.0F, 2.0F + g, color);
      });

      for (int side = -1; side <= 1; side += 2) {
         m.pushPose();
         m.translate(side * 4.2F, 22.4F, 0.0F);
         m.mulPose(Axis.ZP.rotationDegrees(side * arms));
         collector.submitCustomGeometry(m, type, (pose, vc) -> GroundFx.box(vc, pose, -2.0F - g, -12.0F - g, -2.0F - g, 2.0F + g, 1.5F + g, 2.0F + g, color));
         m.popPose();
      }
   }

   private static float ease(float t) {
      return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
   }

   public static Identifier white() {
      textures(Minecraft.getInstance());
      return WHITE;
   }

   private static void textures(Minecraft mc) {
      if (!texturesReady) {
         texturesReady = true;
         NativeImage white = new NativeImage(4, 4, false);

         for (int i = 0; i < 16; i++) {
            white.setPixel(i % 4, i / 4, -1);
         }

         mc.getTextureManager().register(WHITE, Compat.smoothTexture("fx white", white));
         int n = 128;
         NativeImage disc = new NativeImage(n, n, false);

         for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
               double d = Math.hypot(x + 0.5 - n / 2.0, y + 0.5 - n / 2.0) / (n / 2.0);
               double body = d < 0.9 ? 0.74 : (d < 0.97 ? 0.74 * (0.97 - d) / 0.07 : 0.0);
               double rim = d < 1.0 ? Math.exp(-Math.pow((d - 0.88) / 0.045, 2.0)) : 0.0;
               double shine = Math.max(0.0, 1.0 - d * 1.6) * 0.35;
               int col = GroundFx.mix(1974616, 8353023, (float)Math.min(1.0, rim * 0.8 + shine));
               disc.setPixel(x, y, (int)Math.round(Math.min(1.0, body + rim * 0.5) * 255.0) << 24 | col);
            }
         }

         mc.getTextureManager().register(DISC, Compat.smoothTexture("fx ghost disc", disc));
      }
   }

   private DeathGhost() {
   }

   private record Ghost(boolean self, Vec3 at, double floor, long start) {
   }
}
