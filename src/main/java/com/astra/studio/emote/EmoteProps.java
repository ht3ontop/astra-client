package com.astra.studio.emote;

import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.cosmetic.Auras;
import com.astra.studio.cosmetic.CapeFx;
import com.astra.studio.view.DeathGhost;
import com.astra.studio.view.GroundFx;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.PoseStack.Pose;

public final class EmoteProps {
   private static final int GOLD = -868018;
   private static final int GOLD_LIGHT = -7270;
   private static final int GOLD_DARK = -5080546;
   private static final int VELVET = -5236178;
   private static final int VELVET_DARK = -8515552;
   private static final int RUBY = -53419;
   private static final int SAPPHIRE = -12616705;

   private EmoteProps() {
   }

   public static boolean has(String id) {
      return id.startsWith("v_");
   }

   public static void render(PoseStack m, SubmitNodeCollector collector) {
      if ((Emotes.anyone() || Seat.anyone()) && AccessControl.isAllowed()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            Vec3 cam = mc.gameRenderer.getMainCamera().position();
            Emotes.each(
               (who, d, t, w) -> {
                  if (has(d.id())) {
                     at(
                        mc,
                        mc.level.getPlayerByUUID(who),
                        pt,
                        cam,
                        m,
                        () -> draw(d, t, w, m, (pose, type, geo) -> collector.submitCustomGeometry(pose, type, geo::accept))
                     );
                  }
               }
            );
            Seat.eachThrone(pt, (who, t, w, color) -> at(mc, who, pt, cam, m, () -> {
               m.scale(0.0625F, 0.0625F, 0.0625F);
               lightThrone(m, (pose, type, geo) -> collector.submitCustomGeometry(pose, type, geo::accept), t, w, color);
            }));
         }
      }
   }

   private static void at(Minecraft mc, Player p, float pt, Vec3 cam, PoseStack m, Runnable draw) {
      if (p != null && !p.isInvisible() && !p.isSpectator() && (p != mc.player || !mc.options.getCameraType().isFirstPerson())) {
         double x = Mth.lerp(pt, p.xOld, p.getX()) - cam.x;
         double y = Mth.lerp(pt, p.yOld, p.getY()) - cam.y;
         double z = Mth.lerp(pt, p.zOld, p.getZ()) - cam.z;
         if (!(x * x + y * y + z * z > 4096.0)) {
            m.pushPose();
            m.translate(x, y, z);
            m.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot)));
            float s = 0.9375F * p.getScale();
            m.scale(s, s, s);
            draw.run();
            m.popPose();
         }
      }
   }

   public static void preview(String id, float time, PoseStack m, Auras.Sink sink) {
      EmoteMoves.Def d = EmoteMoves.byId(id);
      if (d != null && has(id)) {
         float w = 1.0F;
         float t;
         if (!d.loop()) {
            t = time % (d.seconds() + 0.8F);
            w = Emotes.previewWeight(d, t);
         } else {
            t = time + 1.0F;
         }

         m.pushPose();
         m.translate(0.0F, 1.5F, 0.0F);
         m.scale(1.0F, -1.0F, -1.0F);
         draw(d, t, w, m, sink);
         m.popPose();
      }
   }

   private static void draw(EmoteMoves.Def d, float t, float w, PoseStack m, Auras.Sink sink) {
      if (!(w <= 0.01F)) {
         m.pushPose();
         m.scale(0.0625F, 0.0625F, 0.0625F);
         float s = w * w * (3.0F - 2.0F * w);
         String var6 = d.id();
         switch (var6) {
            case "v_throne":
               throne(m, sink, t, s);
               break;
            case "v_money":
               money(m, sink, t, s);
               break;
            case "v_bow":
               carpet(m, sink, t, s);
               break;
            case "v_float":
               circle(m, sink, t, s);
               break;
            case "v_crown":
               crown(m, sink, t, s);
         }

         m.popPose();
      }
   }

   private static RenderType solid() {
      return Compat.entityCutoutNoCull(DeathGhost.white());
   }

   private static RenderType light() {
      return Compat.glow(GroundFx.soft());
   }

   private static float ease(float x) {
      x = Mth.clamp(x, 0.0F, 1.0F);
      return x * x * (3.0F - 2.0F * x);
   }

   private static float rnd(int i, int k) {
      int h = i * 374761393 + k * 668265263;
      h = (h ^ h >>> 13) * 1274126177;
      return (h >>> 8 & 65535) / 65535.0F;
   }

   private static void sparkle(VertexConsumer vc, Pose pose, float x, float y, float z, float r, int rgb, float a) {
      if (a > 0.01F) {
         Auras.cross(vc, pose, x, y, z, r * 1.25F, Auras.lit(0xFF000000 | rgb, a));
      }
   }

   private static RenderType stars() {
      return Auras.light(CapeFx.starTexture());
   }

   private static void throne(PoseStack m, Auras.Sink sink, float t, float s) {
      m.pushPose();
      m.scale(0.7F + 0.3F * s, s, 0.7F + 0.3F * s);
      sink.draw(m, solid(), (pose, vc) -> {
         GroundFx.box(vc, pose, -8.5F, 0.0F, -7.0F, 8.5F, 1.2F, 7.5F, -5080546);
         GroundFx.box(vc, pose, -7.5F, 1.2F, -6.2F, 7.5F, 2.2F, 6.2F, -8515552);
         GroundFx.box(vc, pose, -6.2F, 2.2F, -5.2F, 6.2F, 7.6F, 4.2F, -868018);
         GroundFx.box(vc, pose, -4.6F, 3.2F, 4.2F, 4.6F, 6.6F, 4.5F, -5236178);
         GroundFx.box(vc, pose, -5.0F, 7.6F, -4.0F, 5.0F, 8.8F, 4.6F, -5236178);

         for (int side = -1; side <= 1; side += 2) {
            GroundFx.box(vc, pose, side * 6.4F - 1.0F, 7.6F, -4.6F, side * 6.4F + 1.0F, 12.4F, -2.6F, -868018);
            GroundFx.box(vc, pose, side * 6.4F - 1.0F, 7.6F, 2.4F, side * 6.4F + 1.0F, 12.4F, 4.4F, -868018);
            GroundFx.box(vc, pose, side * 6.4F - 1.3F, 12.4F, -4.8F, side * 6.4F + 1.3F, 13.4F, 4.8F, -7270);
            GroundFx.box(vc, pose, side * 6.4F - 1.1F, 13.4F, 3.0F, side * 6.4F + 1.1F, 15.0F, 5.2F, -53419);
            GroundFx.box(vc, pose, side * 6.2F - 1.1F, 2.2F, -6.6F, side * 6.2F + 1.1F, 31.0F, -4.4F, -868018);
            GroundFx.box(vc, pose, side * 6.2F - 1.4F, 31.0F, -6.9F, side * 6.2F + 1.4F, 33.4F, -4.1F, -7270);
            GroundFx.box(vc, pose, side * 6.2F - 0.7F, 33.4F, -6.2F, side * 6.2F + 0.7F, 35.4F, -4.8F, -12616705);
         }

         GroundFx.box(vc, pose, -5.2F, 8.0F, -6.1F, 5.2F, 31.0F, -5.0F, -5236178);
         GroundFx.box(vc, pose, -5.6F, 8.0F, -6.6F, 5.6F, 32.0F, -6.1F, -5080546);

         for (int i = 0; i < 4; i++) {
            for (int k = -1; k <= 1; k++) {
               GroundFx.box(vc, pose, k * 3.0F - 0.4F, 24.5F - i * 3.6F, -5.05F, k * 3.0F + 0.4F, 25.3F - i * 3.6F, -4.7F, -7270);
            }
         }

         GroundFx.box(vc, pose, -5.2F, 30.0F, -6.5F, 5.2F, 33.0F, -4.6F, -868018);
         GroundFx.box(vc, pose, -3.4F, 33.0F, -6.4F, 3.4F, 35.4F, -4.7F, -868018);
         GroundFx.box(vc, pose, -1.5F, 35.4F, -6.3F, 1.5F, 38.4F, -4.8F, -7270);
         GroundFx.box(vc, pose, -1.0F, 33.6F, -4.75F, 1.0F, 35.6F, -4.3F, -53419);
      });
      m.popPose();
      sink.draw(
         m,
         stars(),
         (pose, vc) -> {
            for (int i = 0; i < 12; i++) {
               float life = 1.1F + rnd(i, 1);
               float p = t / life + rnd(i, 2) * 4.0F;
               float f = p - Mth.floor(p);
               int n = Mth.floor(p);
               sparkle(
                  vc,
                  pose,
                  -7.5F + 15.0F * rnd(i * 7 + n, 3),
                  8.0F + 29.0F * rnd(i * 5 + n, 4),
                  rnd(i + n, 5) < 0.5F ? -4.0F : -7.2F,
                  1.6F,
                  16773296,
                  s * Mth.sin(f * (float) Math.PI)
               );
            }

            if (t < 0.7F) {
               float q = t / 0.7F;

               for (int i = 0; i < 20; i++) {
                  float a = i * (float) (Math.PI * 2) / 20.0F;
                  float r = 7.0F + 9.0F * ease(q);
                  sparkle(vc, pose, Mth.cos(a) * r, 1.0F + 2.5F * q, Mth.sin(a) * r, 2.0F, 16765024, (1.0F - q) * s);
               }
            }
         }
      );
   }

   private static void lightThrone(PoseStack m, Auras.Sink sink, float t, float s, int rgb) {
      int c = 0xFF000000 | rgb;
      int hell = Auras.mix(c, -1, 0.55F);
      float up = 41.0F * s;
      sink.draw(
         m,
         Compat.glow(DeathGhost.white()),
         (pose, vc) -> {
            int glass = GroundFx.argb(rgb, 0.2F * s);
            int deep = GroundFx.argb(Auras.mix(c, -16777216, 0.25F) & 16777215, 0.26F * s);
            slab(vc, pose, -6.0F, 2.0F, -5.0F, 6.0F, 8.6F, 4.4F, up, glass);
            slab(vc, pose, -5.6F, 8.8F, -6.4F, 5.6F, 33.0F, -5.4F, up, deep);

            for (int side = -1; side <= 1; side += 2) {
               slab(vc, pose, side * 6.4F - 0.6F, 8.6F, -5.0F, side * 6.4F + 0.6F, 12.6F, 4.2F, up, glass);
            }

            float y = 8.8F + 30.0F * (t * 0.35F - Mth.floor(t * 0.35F));

            for (int i = 0; i < 4; i++) {
               slab(
                  vc,
                  pose,
                  -5.6F,
                  y - 1.4F * i,
                  -6.45F,
                  5.6F,
                  Math.min(33.0F, y - 1.4F * i + 1.4F),
                  -5.35F,
                  up,
                  GroundFx.argb(hell & 16777215, (0.34F - 0.08F * i) * s)
               );
            }
         }
      );
      sink.draw(m, Compat.glow(DeathGhost.white()), (pose, vc) -> {
         int edge = GroundFx.argb(hell & 16777215, 0.92F * s);
         int base = GroundFx.argb(rgb, 0.85F * s);
         frame(vc, pose, -8.5F, 0.0F, -7.2F, 8.5F, 0.9F, 7.4F, 0.28F, up, base);
         frame(vc, pose, -6.0F, 2.0F, -5.0F, 6.0F, 8.6F, 4.4F, 0.28F, up, edge);
         frame(vc, pose, -5.6F, 8.8F, -6.4F, 5.6F, 33.0F, -5.4F, 0.28F, up, edge);

         for (int side = -1; side <= 1; side += 2) {
            frame(vc, pose, side * 6.4F - 0.8F, 8.6F, -5.0F, side * 6.4F + 0.8F, 12.6F, 4.6F, 0.26F, up, edge);
            slab(vc, pose, side * 5.2F - 0.4F, 33.0F, -6.3F, side * 5.2F + 0.4F, 37.0F, -5.5F, up, edge);
            slab(vc, pose, side * 2.7F - 0.35F, 33.0F, -6.25F, side * 2.7F + 0.35F, 35.6F, -5.55F, up, edge);
         }

         slab(vc, pose, -0.45F, 33.0F, -6.35F, 0.45F, 38.0F, -5.45F, up, edge);
      });
      sink.draw(
         m,
         stars(),
         (pose, vc) -> {
            sparkle(
               vc,
               pose,
               0.0F,
               41.0F + 0.6F * Mth.sin(t * 2.0F),
               -5.9F,
               3.4F,
               hell & 16777215,
               s * s * (0.85F + 0.15F * Mth.sin(t * 5.0F))
            );

            for (int i = 0; i < 14; i++) {
               float life = 2.2F + rnd(i, 31);
               float p = t / life + rnd(i, 32) * 4.0F;
               float f = p - Mth.floor(p);
               int n = Mth.floor(p);
               float a = rnd(i * 7 + n, 33) * (float) (Math.PI * 2);
               float r = 7.0F + 4.0F * rnd(i * 3 + n, 34);
               sparkle(
                  vc,
                  pose,
                  Mth.cos(a) * r,
                  2.0F + 30.0F * f,
                  Mth.sin(a) * r,
                  1.3F,
                  rgb,
                  s * Mth.sin(f * (float) Math.PI) * 0.9F
               );
            }
         }
      );
   }

   private static void slab(VertexConsumer vc, Pose pose, float x1, float y1, float z1, float x2, float y2, float z2, float up, int color) {
      if (y1 < up && y2 > y1) {
         GroundFx.box(vc, pose, x1, y1, z1, x2, Math.min(y2, up), z2, color);
      }
   }

   private static void frame(VertexConsumer vc, Pose pose, float x1, float y1, float z1, float x2, float y2, float z2, float w, float up, int color) {
      for (int i = 0; i < 4; i++) {
         float x = (i & 1) == 0 ? x1 : x2;
         float z = (i & 2) == 0 ? z1 : z2;
         float y = (i & 1) == 0 ? y1 : y2;
         slab(vc, pose, x - w, y1, z - w, x + w, y2, z + w, up, color);
         slab(vc, pose, x1, y - w, z - w, x2, y + w, z + w, up, color);
         float xx = (i & 2) == 0 ? x1 : x2;
         slab(vc, pose, xx - w, y - w, z1, xx + w, y + w, z2, up, color);
      }
   }

   private static void money(PoseStack m, Auras.Sink sink, float t, float s) {
      int n = 46;
      float cycle = 3.4F;

      for (int i = 0; i < n; i++) {
         float at = t - i * cycle / n;
         if (!(at < 0.0F)) {
            int round = (int)(at / cycle);
            float f = at - round * cycle;
            int k = i * 31 + round * 977;
            boolean coin = i % 5 == 0;
            float a = rnd(k, 1) * (float) (Math.PI * 2);
            float far = 6.0F + 20.0F * rnd(k, 2);
            float up = 34.0F + 13.0F * rnd(k, 3);
            float rise = 0.55F;
            float x = 3.0F;
            float y = 20.0F;
            float z = 8.0F;
            float out = ease(f / 1.5F);
            float fall = Math.max(0.0F, f - rise);
            float drop = coin ? fall * fall * 55.0F : fall * (17.0F + 5.0F * rnd(k, 4));
            float py = f < rise ? Mth.lerp(1.0F - (1.0F - f / rise) * (1.0F - f / rise), y, up) : up - drop;
            float sway = coin ? 0.0F : 3.0F * Mth.sin(f * 4.0F + rnd(k, 5) * 6.0F) * Math.min(1.0F, fall * 2.0F);
            float px = x + (Mth.cos(a) * far - x) * out + Mth.cos(a + 1.57F) * sway;
            float pz = z + (Mth.sin(a) * far - z) * out + Mth.sin(a + 1.57F) * sway;
            boolean lies = py <= 0.15F;
            if (lies) {
               py = 0.15F + i * 0.004F;
            }

            float size = s * Mth.clamp(f / 0.12F, 0.0F, 1.0F) * Mth.clamp((cycle - f) / 0.3F, 0.0F, 1.0F);
            if (!(size < 0.02F)) {
               m.pushPose();
               m.translate(px, py, pz);
               m.mulPose(Axis.YP.rotation(a + (lies ? 0.0F : f * 1.4F)));
               if (!lies) {
                  m.mulPose(Axis.XP.rotation(coin ? f * 13.0F : 0.75F * Mth.sin(f * 5.0F + rnd(k, 6) * 6.0F)));
                  m.mulPose(Axis.ZP.rotation(coin ? 0.0F : 0.6F * Mth.sin(f * 3.7F + rnd(k, 7) * 6.0F)));
               }

               m.scale(size, size, size);
               if (coin) {
                  sink.draw(m, solid(), (pose, vc) -> coin(vc, pose));
               } else {
                  sink.draw(m, solid(), (pose, vc) -> bill(vc, pose));
               }

               m.popPose();
            }
         }
      }

      sink.draw(
         m,
         solid(),
         (pose, vc) -> {
            for (int ix = 0; ix < 5; ix++) {
               float b = ix * 0.35F;
               GroundFx.box(
                  vc, pose, 1.6F + ix % 2 * 0.2F, 18.6F + b, 5.6F, 4.4F + ix % 2 * 0.2F, 18.6F + b + 0.3F * s, 11.0F, ix % 2 == 0 ? -10964120 : -1510178
               );
            }
         }
      );
      sink.draw(
         m,
         stars(),
         (pose, vc) -> {
            for (int ix = 0; ix < 8; ix++) {
               float p = t / 0.9F + rnd(ix, 11) * 5.0F;
               float fx = p - Mth.floor(p);
               int r = Mth.floor(p);
               sparkle(
                  vc,
                  pose,
                  -16.0F + 32.0F * rnd(ix * 9 + r, 12),
                  6.0F + 34.0F * rnd(ix * 5 + r, 13),
                  -12.0F + 26.0F * rnd(ix + r * 3, 14),
                  1.5F,
                  16771216,
                  s * Mth.sin(fx * (float) Math.PI)
               );
            }
         }
      );
   }

   private static void bill(VertexConsumer vc, Pose pose) {
      GroundFx.box(vc, pose, -2.7F, -0.05F, -1.35F, 2.7F, 0.05F, 1.35F, -1510178);
      GroundFx.box(vc, pose, -2.4F, -0.08F, -1.1F, 2.4F, 0.08F, 1.1F, -10964120);
      GroundFx.box(vc, pose, -0.8F, -0.11F, -0.25F, 0.8F, 0.11F, 0.65F, -601502);
      GroundFx.box(vc, pose, -0.8F, -0.11F, -0.7F, -0.4F, 0.11F, -0.25F, -601502);
      GroundFx.box(vc, pose, -0.2F, -0.11F, -0.8F, 0.2F, 0.11F, -0.25F, -601502);
      GroundFx.box(vc, pose, 0.4F, -0.11F, -0.7F, 0.8F, 0.11F, -0.25F, -601502);

      for (int side = -1; side <= 1; side += 2) {
         GroundFx.box(vc, pose, side * 1.8F - 0.25F, -0.1F, -0.7F, side * 1.8F + 0.25F, 0.1F, 0.7F, -6562654);
      }
   }

   public static void coin(VertexConsumer vc, Pose pose) {
      GroundFx.box(vc, pose, -0.7F, -0.16F, -1.1F, 0.7F, 0.16F, 1.1F, -868018);
      GroundFx.box(vc, pose, -1.1F, -0.16F, -0.7F, 1.1F, 0.16F, 0.7F, -868018);
      GroundFx.box(vc, pose, -0.45F, -0.22F, -0.45F, 0.45F, 0.22F, 0.45F, -7270);
   }

   private static void carpet(PoseStack m, Auras.Sink sink, float t, float s) {
      float len = 44.0F * ease(t / 0.9F);
      float rise = s * ease((t - 0.35F) / 0.5F);
      sink.draw(m, solid(), (pose, vc) -> {
         GroundFx.box(vc, pose, -9.0F, 0.1F, -9.0F, 9.0F, 0.1F + 0.5F * s, -9.0F + len, -5236178);

         for (int side = -1; side <= 1; side += 2) {
            GroundFx.box(vc, pose, side * 8.2F - 0.5F, 0.12F, -9.0F, side * 8.2F + 0.5F, 0.12F + 0.6F * s, -9.0F + len, -868018);
         }

         float roll = 2.6F * (1.0F - len / 44.0F) * s;
         if (roll > 0.15F) {
            GroundFx.box(vc, pose, -9.0F, 0.1F, -9.0F + len - roll, 9.0F, 0.1F + roll * 2.0F, -9.0F + len + roll, -8515552);
         }

         if (rise > 0.02F) {
            for (int side = -1; side <= 1; side += 2) {
               for (int i = 0; i < 3; i++) {
                  float x = side * 12.5F;
                  float z = -5.0F + i * 15.0F;
                  GroundFx.box(vc, pose, x - 1.7F, 0.0F, z - 1.7F, x + 1.7F, 0.8F * rise, z + 1.7F, -5080546);
                  GroundFx.box(vc, pose, x - 0.5F, 0.8F * rise, z - 0.5F, x + 0.5F, 13.0F * rise, z + 0.5F, -868018);
                  GroundFx.box(vc, pose, x - 1.0F, 13.0F * rise, z - 1.0F, x + 1.0F, 15.0F * rise, z + 1.0F, -7270);
                  if (i != 2) {
                     for (int k = 0; k < 10; k++) {
                        float a = k / 10.0F;
                        float b = (k + 1) / 10.0F;
                        float ya = 12.4F - 13.0F * a * (1.0F - a);
                        float yb = 12.4F - 13.0F * b * (1.0F - b);
                        float y = (ya + yb) / 2.0F * rise;
                        GroundFx.box(vc, pose, x - 0.35F, y - 0.6F, z + a * 15.0F, x + 0.35F, y + 0.6F, z + b * 15.0F, -5236178);
                     }
                  }
               }
            }
         }
      });
      sink.draw(
         m,
         stars(),
         (pose, vc) -> {
            for (int i = 0; i < 26; i++) {
               float life = 1.6F + rnd(i, 21);
               float p = t / life + rnd(i, 22) * 3.0F;
               float f = p - Mth.floor(p);
               int r = Mth.floor(p);
               float fade = s * Math.min(1.0F, f * 6.0F) * (1.0F - f);
               sparkle(
                  vc,
                  pose,
                  -13.0F + 26.0F * rnd(i * 3 + r, 23),
                  44.0F * (1.0F - f),
                  -9.0F + 26.0F * rnd(i * 7 + r, 24),
                  1.1F + rnd(i, 25),
                  i % 3 == 0 ? 16777215 : 16765024,
                  fade
               );
            }
         }
      );
   }

   private static void circle(PoseStack m, Auras.Sink sink, float t, float s) {
      sink.draw(
         m,
         light(),
         (pose, vc) -> {
            float beat = 0.8F + 0.2F * Mth.sin(t * 2.2F);
            ring(vc, pose, 0.4F, 15.0F * s, 1.5F, 16762960, 0.85F * beat * s, 0.0F, 48);
            ring(vc, pose, 0.45F, 10.5F * s, 0.9F, 16771488, 0.75F * beat * s, 0.0F, 40);

            for (int q = 0; q < 2; q++) {
               float turn = t * 0.5F + q * (float) Math.PI / 4.0F;

               for (int i = 0; i < 4; i++) {
                  float a = turn + i * (float) (Math.PI / 2);
                  float b = a + (float) (Math.PI / 2);
                  float r = 13.2F * s;
                  bar(
                     vc,
                     pose,
                     Mth.cos(a) * r,
                     Mth.sin(a) * r,
                     Mth.cos(b) * r,
                     Mth.sin(b) * r,
                     0.5F,
                     0.8F,
                     GroundFx.argb(16758332, 0.8F * s)
                  );
               }
            }
         }
      );
      sink.draw(
         m,
         stars(),
         (pose, vc) -> {
            for (int i = 0; i < 8; i++) {
               float a = -t * 0.35F + i * (float) (Math.PI * 2) / 8.0F;
               sparkle(
                  vc,
                  pose,
                  Mth.cos(a) * 17.5F * s,
                  1.2F,
                  Mth.sin(a) * 17.5F * s,
                  1.5F,
                  16773296,
                  s * (0.6F + 0.4F * Mth.sin(t * 3.0F + i * 2.0F))
               );
            }

            for (int i = 0; i < 3; i++) {
               for (int k = 0; k < 14; k++) {
                  float back = t - k * 0.035F;
                  float a = back * 1.7F + i * (float) (Math.PI * 2) / 3.0F;
                  float y = 22.0F + 6.0F * Mth.sin(back * 1.3F + i * 2.1F);
                  float f = 1.0F - k / 14.0F;
                  sparkle(
                     vc,
                     pose,
                     Mth.cos(a) * 13.0F,
                     y,
                     Mth.sin(a) * 13.0F,
                     (k == 0 ? 3.0F : 1.9F) * f,
                     k == 0 ? 16777215 : 16762960,
                     s * f * f
                  );
               }
            }

            for (int i = 0; i < 22; i++) {
               float life = 1.4F + rnd(i, 31);
               float p = t / life + rnd(i, 32) * 3.0F;
               float f = p - Mth.floor(p);
               int r = Mth.floor(p);
               float a = rnd(i * 3 + r, 33) * (float) (Math.PI * 2);
               float d = 4.0F + 11.0F * rnd(i + r * 5, 34);
               sparkle(
                  vc,
                  pose,
                  Mth.cos(a) * d,
                  1.0F + 24.0F * f,
                  Mth.sin(a) * d,
                  1.0F,
                  16767096,
                  s * Mth.sin(f * (float) Math.PI) * 0.9F
               );
            }
         }
      );
   }

   private static void ring(VertexConsumer vc, Pose pose, float y, float r, float w, int rgb, float a, float turn, int n) {
      int c = GroundFx.argb(rgb, a);

      for (int i = 0; i < n; i++) {
         float p = turn + i * (float) (Math.PI * 2) / n;
         float q = turn + (i + 1) * (float) (Math.PI * 2) / n;
         GroundFx.vertex(vc, pose, Mth.cos(p) * (r - w), y, Mth.sin(p) * (r - w), 0.5F, 0.0F, c);
         GroundFx.vertex(vc, pose, Mth.cos(q) * (r - w), y, Mth.sin(q) * (r - w), 0.5F, 0.0F, c);
         GroundFx.vertex(vc, pose, Mth.cos(q) * (r + w), y, Mth.sin(q) * (r + w), 0.5F, 1.0F, c);
         GroundFx.vertex(vc, pose, Mth.cos(p) * (r + w), y, Mth.sin(p) * (r + w), 0.5F, 1.0F, c);
      }
   }

   private static void bar(VertexConsumer vc, Pose pose, float x0, float z0, float x1, float z1, float y, float w, int c) {
      float dx = x1 - x0;
      float dz = z1 - z0;
      float len = Math.max(0.01F, Mth.sqrt(dx * dx + dz * dz));
      float nx = -dz / len * w;
      float nz = dx / len * w;
      GroundFx.vertex(vc, pose, x0 - nx, y, z0 - nz, 0.5F, 0.0F, c);
      GroundFx.vertex(vc, pose, x1 - nx, y, z1 - nz, 0.5F, 0.0F, c);
      GroundFx.vertex(vc, pose, x1 + nx, y, z1 + nz, 0.5F, 1.0F, c);
      GroundFx.vertex(vc, pose, x0 + nx, y, z0 + nz, 0.5F, 1.0F, c);
   }

   public static void crownModel(VertexConsumer vc, Pose pose) {
      for (int i = 0; i < 4; i++) {
         float a = i % 2 == 0 ? 4.7F : -4.7F;
         if (i < 2) {
            GroundFx.box(vc, pose, -4.9F, -1.2F, a - 0.45F, 4.9F, 1.2F, a + 0.45F, -868018);
         } else {
            GroundFx.box(vc, pose, a - 0.45F, -1.2F, -4.9F, a + 0.45F, 1.2F, 4.9F, -868018);
         }

         if (i < 2) {
            GroundFx.box(vc, pose, -5.0F, -1.4F, a - 0.55F, 5.0F, -0.9F, a + 0.55F, -5080546);
         } else {
            GroundFx.box(vc, pose, a - 0.55F, -1.4F, -5.0F, a + 0.55F, -0.9F, 5.0F, -5080546);
         }
      }

      for (int i = -1; i <= 1; i++) {
         for (int side = -1; side <= 1; side += 2) {
            float h = i == 0 ? 4.4F : 3.2F;
            float x = i * 4.4F;
            float b = side * 4.7F;
            GroundFx.box(vc, pose, x - 0.7F, 1.2F, b - 0.45F, x + 0.7F, h, b + 0.45F, -868018);
            GroundFx.box(vc, pose, x - 0.55F, h, b - 0.55F, x + 0.55F, h + 1.1F, b + 0.55F, i == 0 ? -53419 : -7270);
            if (i == 0) {
               GroundFx.box(vc, pose, b - 0.45F, 1.2F, -0.7F, b + 0.45F, h, 0.7F, -868018);
               GroundFx.box(vc, pose, b - 0.55F, h, -0.55F, b + 0.55F, h + 1.1F, 0.55F, -53419);
            }

            GroundFx.box(vc, pose, i * 2.6F - 0.6F, -0.5F, side * 5.1F - 0.2F, i * 2.6F + 0.6F, 0.7F, side * 5.1F + 0.2F, i == 0 ? -53419 : -12616705);
            GroundFx.box(vc, pose, side * 5.1F - 0.2F, -0.5F, i * 2.6F - 0.6F, side * 5.1F + 0.2F, 0.7F, i * 2.6F + 0.6F, i == 0 ? -53419 : -12616705);
         }
      }
   }

   private static void crown(PoseStack m, Auras.Sink sink, float t, float s) {
      float up = ease((t - 0.7F) / 0.8F);
      float down = ease((t - 1.65F) / 0.4F);
      float in = ease(t / 0.45F);
      float y = Mth.lerp(up, 20.0F, 40.0F) - 8.4F * down;
      float z = 9.5F * (1.0F - up) + 1.2F * up * (1.0F - down);
      float size = s * in * (1.0F + 0.12F * Mth.sin(ease((t - 2.0F) / 0.35F) * (float) Math.PI));
      if (size > 0.02F) {
         m.pushPose();
         m.translate(0.0F, y, z);
         m.mulPose(Axis.YP.rotation((1.0F - in) * 5.0F));
         m.mulPose(Axis.XP.rotation(-0.25F * (1.0F - down)));
         m.scale(size, size, size);
         sink.draw(m, solid(), (pose, vc) -> crownModel(vc, pose));
         m.popPose();
      }

      float hit = (t - 2.02F) / 0.9F;
      if (hit > 0.0F && hit < 1.0F) {
         float left = 1.0F - hit;
         float go = 1.0F - left * left * left;
         sink.draw(m, light(), (pose, vc) -> ring(vc, pose, y, 5.0F + 20.0F * go, 1.8F * left + 0.2F, 16765024, left * s, 0.0F, 40));
      }

      sink.draw(
         m,
         stars(),
         (pose, vc) -> {
            for (int i = 0; i < 7; i++) {
               float a = t * 1.3F + i * (float) (Math.PI * 2) / 7.0F;
               float r = 7.0F + Mth.sin(t * 3.0F + i);
               sparkle(
                  vc,
                  pose,
                  Mth.cos(a) * r,
                  y + 2.0F * Mth.sin(t * 2.0F + i * 1.7F),
                  z + Mth.sin(a) * r,
                  1.5F,
                  16773296,
                  s * in * (0.6F + 0.4F * Mth.sin(t * 5.0F + i * 2.0F))
               );
            }

            if (hit > 0.0F && hit < 1.0F) {
               float leftx = 1.0F - hit;
               float gox = 1.0F - leftx * leftx * leftx;

               for (int i = 0; i < 30; i++) {
                  float a = rnd(i, 41) * (float) (Math.PI * 2);
                  float b = rnd(i, 42) * 2.2F - 0.5F;
                  float r = (8.0F + 16.0F * rnd(i, 43)) * gox;
                  sparkle(
                     vc,
                     pose,
                     Mth.cos(a) * r,
                     y + b * r - 9.0F * hit * hit,
                     Mth.sin(a) * r,
                     1.8F * leftx + 0.4F,
                     i % 3 == 0 ? 16777215 : 16762960,
                     leftx * s
                  );
               }
            }
         }
      );
   }
}
