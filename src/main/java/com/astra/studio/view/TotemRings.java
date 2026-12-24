package com.astra.studio.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.hit.HitColor;
import com.astra.studio.perf.FpsSaver;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.LightTexture;
import com.mojang.blaze3d.vertex.PoseStack.Pose;

public final class TotemRings {
   private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("astrax", "totem_ring");
   private static final int SEGMENTS = 72;
   private static final int MAX_POPS = 16;
   private static final float BLOCKS_PER_SECOND = 2.0F;
   public static final HitColor.Choice[] CHOICES = new HitColor.Choice[]{
      new HitColor.Choice(-47660, "Neon pink", "Neon-Pink"),
      new HitColor.Choice(-4961025, "Neon purple", "Neon-Lila"),
      new HitColor.Choice(-13637889, "Neon cyan", "Neon-Cyan"),
      new HitColor.Choice(-12747777, "Neon blue", "Neon-Blau"),
      new HitColor.Choice(-12779654, "Neon green", "Neon-Grün"),
      new HitColor.Choice(-7860, "Neon yellow", "Neon-Gelb"),
      new HitColor.Choice(-50373, "Neon red", "Neon-Rot"),
      new HitColor.Choice(-1, "White", "Weiß")
   };
   public static boolean mobsForTest;
   private static final List<TotemRings.Pop> POPS = new ArrayList<>();
   private static boolean textureReady;
   private static final List<TotemRings.Shock> SHOCKS = new ArrayList<>();
   private static final int SHOCK_RGB = 11545855;
   private static final float SHOCK_TIME = 1.1F;
   private static final float SHOCK_START = 0.3F;
   private static final float SHOCK_END = 5.0F;
   private static final Map<Integer, Long> MACE_HITS = new HashMap<>();

   public static void shock(double x, double y, double z) {
      if (SHOCKS.size() >= 16) {
         SHOCKS.remove(0);
      }

      SHOCKS.add(new TotemRings.Shock(new Vec3(x, y, z), Util.getMillis()));
   }

   private static void renderShocks(PoseStack matrices, SubmitNodeCollector collector) {
      if (!SHOCKS.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            SHOCKS.clear();
         } else {
            ensureTexture(mc);
            long now = Util.getMillis();
            SHOCKS.removeIf(sx -> (float)(now - sx.start()) > 1100.0F);
            Vec3 cam = mc.gameRenderer.getMainCamera().position();

            for (TotemRings.Shock s : SHOCKS) {
               float p = clamp((float)(now - s.start()) / 1000.0F / 1.1F, 0.0F, 1.0F);
               float left = 1.0F - p;
               float r = 0.3F + 4.7F * (1.0F - left * left * left);
               float a = p > 0.45F ? (1.0F - p) / 0.55F : 1.0F;
               matrices.pushPose();
               matrices.translate(s.pos().x - cam.x, s.pos().y - cam.y + 0.22, s.pos().z - cam.z);
               collector.submitCustomGeometry(matrices, Compat.glow(TEXTURE), (pose, vc) -> {
                  int light = 15728880;
                  band(vc, pose, r, 0.0F, 1.1F, 11545855, a * 0.45F, light);
                  wall(vc, pose, r, 0.4F, 11545855, a * 0.45F, light);
                  band(vc, pose, r, 0.002F, 0.2F, brighten(11545855), a, light);
                  wall(vc, pose, r, 0.08F, brighten(11545855), a, light);
               });
               matrices.popPose();
            }
         }
      }
   }

   private static void wall(VertexConsumer vc, Pose pose, float r, float h, int rgb, float alpha, int light) {
      int color = Math.round(clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | rgb;

      for (int s = 0; s < 72; s++) {
         double a0 = (Math.PI * 2) * s / 72.0;
         double a1 = (Math.PI * 2) * (s + 1) / 72.0;
         float x0 = r * (float)Math.cos(a0);
         float z0 = r * (float)Math.sin(a0);
         float x1 = r * (float)Math.cos(a1);
         float z1 = r * (float)Math.sin(a1);
         vertex(vc, pose, x0, -h, z0, 0.0F, color, light, 1);
         vertex(vc, pose, x1, -h, z1, 0.0F, color, light, 1);
         vertex(vc, pose, x1, h, z1, 1.0F, color, light, 1);
         vertex(vc, pose, x0, h, z0, 1.0F, color, light, 1);
         vertex(vc, pose, x0, -h, z0, 0.0F, color, light, 1);
         vertex(vc, pose, x0, h, z0, 1.0F, color, light, 1);
         vertex(vc, pose, x1, h, z1, 1.0F, color, light, 1);
         vertex(vc, pose, x1, -h, z1, 0.0F, color, light, 1);
      }
   }

   public static void register() {
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, level, hand, entity, hit) -> {
         if (level.isClientSide() && player == Minecraft.getInstance().player) {
            long now = Util.getMillis();
            MACE_HITS.values().removeIf(t -> now - t > 3000L);
            if (player.getMainHandItem().is(Items.MACE)) {
               MACE_HITS.put(entity.getId(), now);
            } else {
               MACE_HITS.remove(entity.getId());
            }
         }

         return InteractionResult.PASS;
      });
   }

   private static boolean myMaceHit(Entity entity) {
      Long at = MACE_HITS.remove(entity.getId());
      if (at == null) {
         return false;
      } else {
         Minecraft mc = Minecraft.getInstance();
         PlayerInfo me = mc.getConnection() != null && mc.player != null ? mc.getConnection().getPlayerInfo(mc.player.getUUID()) : null;
         int ping = me == null ? 0 : Math.max(0, Math.min(1000, me.getLatency()));
         return Util.getMillis() - at <= 500 + ping;
      }
   }

   public static boolean runningForTest(Entity entity) {
      for (TotemRings.Pop p : POPS) {
         if (p.entityId == entity.getId()) {
            return true;
         }
      }

      return false;
   }

   public static boolean active() {
      return ModConfig.get().totemRingsOn && AccessControl.isAllowed() && !FpsSaver.off("effects");
   }

   public static void onKill(Entity entity) {
      if (entity != null && active() && ModConfig.get().totemRingMode == 0) {
         start(entity);
      }
   }

   public static void onPop(Entity entity) {
      if (entity != null && active()) {
         int mode = ModConfig.get().totemRingMode;
         if (mode != 0) {
            if (entity instanceof Player || mobsForTest) {
               if (mode != 1 || myMaceHit(entity)) {
                  start(entity);
               }
            }
         }
      }
   }

   public static void start(Entity entity) {
      long now = Util.getMillis();

      for (TotemRings.Pop p : POPS) {
         if (p.entityId == entity.getId() && now - p.start < 150L) {
            return;
         }
      }

      POPS.removeIf(px -> px.entityId == entity.getId());
      if (POPS.size() >= 16) {
         POPS.remove(0);
      }

      POPS.add(new TotemRings.Pop(entity.getId(), now, entity.position()));
   }

   public static int color(float t) {
      ModConfig c = ModConfig.get();
      return (c.totemRingRainbow ? HitColor.rainbow(t * 0.8F) : c.totemRingColor) & 16777215;
   }

   public static void render(PoseStack matrices, SubmitNodeCollector collector) {
      renderShocks(matrices, collector);
      if (!POPS.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && active()) {
            ensureTexture(mc);
            TotemRings.Shape shape = TotemRings.Shape.now();
            boolean glow = ModConfig.get().totemRingGlow;
            long now = Util.getMillis();
            Vec3 cam = mc.gameRenderer.getMainCamera().position();
            float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            Iterator<TotemRings.Pop> it = POPS.iterator();

            while (it.hasNext()) {
               TotemRings.Pop pop = it.next();
               float t = (float)(now - pop.start) / 1000.0F;
               Entity entity = mc.level.getEntity(pop.entityId);
               if (entity != null) {
                  pop.last = entity.getPosition(pt);
               }

               if (!(t > shape.duration()) && pop.last != null) {
                  Vec3 pos = pop.last;
                  int light = glow
                     ? 15728880
                     : LightTexture.pack(
                        mc.level.getBrightness(LightLayer.BLOCK, BlockPos.containing(pos)),
                        mc.level.getBrightness(LightLayer.SKY, BlockPos.containing(pos))
                     );
                  matrices.pushPose();
                  matrices.translate(pos.x - cam.x, pos.y - cam.y + 0.06, pos.z - cam.z);
                  collector.submitCustomGeometry(
                     matrices, glow ? Compat.glow(TEXTURE) : Compat.translucent(TEXTURE), (pose, vc) -> rings(vc, pose, shape, t, glow, light)
                  );
                  matrices.popPose();
               } else {
                  it.remove();
               }
            }
         } else {
            POPS.clear();
         }
      }
   }

   private static void rings(VertexConsumer vc, Pose pose, TotemRings.Shape shape, float t, boolean glow, int light) {
      int rgb = color(t);

      for (int i = 0; i < shape.amount(); i++) {
         float r = shape.radius(i, t);
         if (!Float.isNaN(r)) {
            float a = shape.alpha(r, t);
            if (!(a < 0.01F)) {
               float y = shape.y(i, t);
               if (glow) {
                  band(vc, pose, r, y, 0.42F, rgb, a * 0.38F, light);
               }

               band(vc, pose, r, y + 0.002F, glow ? 0.09F : 0.07F, glow ? brighten(rgb) : rgb, a, light);
            }
         }
      }
   }

   private static void band(VertexConsumer vc, Pose pose, float r, float y, float w, int rgb, float alpha, int light) {
      int color = Math.round(clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | rgb;
      float ri = Math.max(0.0F, r - w / 2.0F);
      float ro = r + w / 2.0F;

      for (int s = 0; s < 72; s++) {
         double a0 = (Math.PI * 2) * s / 72.0;
         double a1 = (Math.PI * 2) * (s + 1) / 72.0;
         float c0 = (float)Math.cos(a0);
         float s0 = (float)Math.sin(a0);
         float c1 = (float)Math.cos(a1);
         float s1 = (float)Math.sin(a1);
         vertex(vc, pose, ri * c0, y, ri * s0, 0.0F, color, light, 1);
         vertex(vc, pose, ri * c1, y, ri * s1, 0.0F, color, light, 1);
         vertex(vc, pose, ro * c1, y, ro * s1, 1.0F, color, light, 1);
         vertex(vc, pose, ro * c0, y, ro * s0, 1.0F, color, light, 1);
         vertex(vc, pose, ri * c0, y, ri * s0, 0.0F, color, light, -1);
         vertex(vc, pose, ro * c0, y, ro * s0, 1.0F, color, light, -1);
         vertex(vc, pose, ro * c1, y, ro * s1, 1.0F, color, light, -1);
         vertex(vc, pose, ri * c1, y, ri * s1, 0.0F, color, light, -1);
      }
   }

   private static void vertex(VertexConsumer vc, Pose pose, float x, float y, float z, float u, int color, int light, int ny) {
      vc.addVertex(pose, x, y, z)
         .setColor(color)
         .setUv(u, 0.5F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(light)
         .setNormal(pose, 0.0F, ny, 0.0F);
   }

   private static int brighten(int rgb) {
      int r = rgb >> 16 & 0xFF;
      int g = rgb >> 8 & 0xFF;
      int b = rgb & 0xFF;
      r += (255 - r) * 2 / 5;
      g += (255 - g) * 2 / 5;
      b += (255 - b) * 2 / 5;
      return r << 16 | g << 8 | b;
   }

   private static void ensureTexture(Minecraft mc) {
      if (!textureReady) {
         int w = 32;
         int h = 4;
         NativeImage img = new NativeImage(w, h, false);

         for (int x = 0; x < w; x++) {
            double d = (x + 0.5 - w / 2.0) / (w / 2.0);
            int a = (int)Math.round(255.0 * Math.exp(-d * d * 3.2));

            for (int y = 0; y < h; y++) {
               img.setPixel(x, y, a << 24 | 16777215);
            }
         }

         mc.getTextureManager().register(TEXTURE, Compat.smoothTexture("totem ring", img));
         textureReady = true;
      }
   }

   private static float clamp(float v, float lo, float hi) {
      return Math.max(lo, Math.min(hi, v));
   }

   private TotemRings() {
   }

   private static final class Pop {
      final int entityId;
      final long start;
      Vec3 last;

      Pop(int entityId, long start, Vec3 last) {
         this.entityId = entityId;
         this.start = start;
         this.last = last;
      }
   }

   public record Shape(int amount, float spacing, float speed, float startSize, float maxSize, float duration, float height, float vSpacing, float rise) {
      public static TotemRings.Shape now() {
         ModConfig c = ModConfig.get();
         float start = TotemRings.clamp(c.totemRingStartSize, 0.0F, 4.0F);
         return new TotemRings.Shape(
            Math.max(1, Math.min(12, c.totemRingAmount)),
            TotemRings.clamp(c.totemRingSpacing, 0.05F, 3.0F),
            TotemRings.clamp(c.totemRingSpeed, 0.1F, 5.0F),
            start,
            Math.max(start + 0.1F, TotemRings.clamp(c.totemRingMaxSize, 0.2F, 10.0F)),
            TotemRings.clamp(c.totemRingDuration, 0.2F, 10.0F),
            TotemRings.clamp(c.totemRingHeight, 0.0F, 3.0F),
            TotemRings.clamp(c.totemRingVSpacing, 0.0F, 1.5F),
            TotemRings.clamp(c.totemRingRise, 0.0F, 3.0F)
         );
      }

      public float y(int i, float t) {
         return this.height + i * this.vSpacing + this.rise * t;
      }

      public float radius(int i, float t) {
         float r = this.startSize + this.speed * 2.0F * t - i * this.spacing;
         return !(r < this.startSize) && !(r > this.maxSize) ? r : Float.NaN;
      }

      public float alpha(float r, float t) {
         float span = this.maxSize - this.startSize;
         float in = Math.min(1.0F, (r - this.startSize) / Math.max(0.05F, Math.min(0.25F, span * 0.15F)));
         float outZone = span * 0.3F;
         float out = r > this.maxSize - outZone ? (this.maxSize - r) / outZone : 1.0F;
         float end = t > this.duration * 0.75F ? (this.duration - t) / (this.duration * 0.25F) : 1.0F;
         return TotemRings.clamp(in, 0.0F, 1.0F) * TotemRings.clamp(out, 0.0F, 1.0F) * TotemRings.clamp(end, 0.0F, 1.0F);
      }
   }

   private record Shock(Vec3 pos, long start) {
   }
}
