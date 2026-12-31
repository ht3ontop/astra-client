package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Drawn auras and trails (the ones with "render" in their data), made of glowing geometry instead of
 * particles: a rune circle on the ground, orbiting crystals, a ring of flames, rising energy rings,
 * orbs on tilted orbits, a saturn ring — and trails as a glowing ribbon that follows your path.
 * Model space here: y points down, the neck is at 0 and the feet at 1.5; it turns with the body.
 */
public class AuraFeature extends RenderLayer<AvatarRenderState, PlayerModel> {
   private static final int FULL = Companions.FULL;
   private static final float FEET = 1.5F;

   public AuraFeature(RenderLayerParent<AvatarRenderState, PlayerModel> ctx) {
      super(ctx);
   }

   @Override
   public void submit(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, float yaw, float pitch) {
      if (com.astra.PerfLimits.farCosmetic(state)) {
         return;
      }

      UUID owner = com.astra.AstraRenderState.owner(state);
      if (owner == null || state.isInvisible) {
         return;
      }

      double t = (System.nanoTime() % 1_000_000_000_000L) / 1.0E9 + (owner.hashCode() & 255) * 0.05;
      Cosmetics.Cosmetic aura = Cosmetics.wornFor(state, owner, "aura");
      if (aura != null && aura.data().has("render")) {
         int col = color(aura);
         String kind = aura.data().get("render").getAsString();
         int tint = Extras.tintOf(owner, "aura");
         if (kind.equals("fall")) {
            String tex = aura.data().has("tex") ? aura.data().get("tex").getAsString() : "sakura";
            queue.submitCustomGeometry(matrices, RenderTypes.entityTranslucent(fallTexture(tex)), (e, vc) -> fall(tex, e, vc, t, tint));
         } else {
            queue.submitCustomGeometry(matrices, RenderTypes.entityTranslucent(SongPanel.white()), (e, vc) -> Companions.tinted(tint, () -> aura(kind, e.pose(), e, vc, light, t, col)));
         }
      }

      Cosmetics.Cosmetic trail = Cosmetics.wornFor(state, owner, "trail");
      if (trail != null && trail.data().has("render") && !Cosmetics.PREVIEW_STATE.containsKey(state)) {
         ribbon(owner, state, matrices, queue, t, trail);
      }
   }

   private static int color(Cosmetics.Cosmetic c) {
      return 0xFF000000 | Cosmetics.color(c);
   }

   // --- auras ------------------------------------------------------------------------------------

   private static void aura(String kind, Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t, int col) {
      switch (kind) {
         case "runes" -> runes(m, e, vc, t, col);
         case "crystals" -> crystals(m, e, vc, t, col);
         case "flames" -> flames(m, e, vc, t);
         case "energy" -> energy(m, e, vc, t, col);
         case "orbs" -> orbs(m, e, vc, t, col);
         case "saturn" -> saturn(m, e, vc, t, col);
         default -> {
         }
      }
   }

   private static int alpha(int col, float a) {
      return (int)(Math.max(0, Math.min(1, a)) * 255) << 24 | col & 0xFFFFFF;
   }

   private static void runes(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, double t, int col) {
      float y = FEET - 0.01F;
      float pulse = 0.75F + 0.25F * (float)Math.sin(t * 2.0);
      Matrix4f r = new Matrix4f(m).translate(0, y, 0).rotateY((float)(t * 0.5));
      Companions.ring(r, e, vc, 0.78F, 0.82F, alpha(col, 0.85F * pulse), 0.0F);
      Companions.ring(r, e, vc, 0.62F, 0.645F, alpha(col, 0.7F * pulse), -0.001F);
      Companions.ring(r, e, vc, 0.0F, 0.82F, alpha(col, 0.12F), 0.002F);
      // Rune marks between the two rings.
      for (int i = 0; i < 16; i++) {
         double a = i * Math.PI * 2 / 16;
         Matrix4f g = new Matrix4f(r).translate((float)Math.cos(a) * 0.72F, -0.002F, (float)Math.sin(a) * 0.72F).rotateY((float)-a);
         boolean tall = i % 2 == 0;
         Companions.box(g, e, vc, new Quaternionf(), -0.012F, -0.001F, -0.05F, 0.012F, 0.0F, 0.05F, alpha(col, pulse), FULL);
         Companions.box(g, e, vc, new Quaternionf().rotateY(tall ? 0.8F : -0.8F), -0.03F, -0.001F, -0.008F, 0.03F, 0.0F, 0.008F, alpha(col, pulse), FULL);
      }

      // Inner triangle turning the other way.
      Matrix4f in = new Matrix4f(m).translate(0, y - 0.003F, 0).rotateY((float)(-t * 0.8));
      for (int i = 0; i < 3; i++) {
         double a0 = i * Math.PI * 2 / 3;
         double a1 = (i + 1) * Math.PI * 2 / 3;
         Vector3f p0 = new Vector3f((float)Math.cos(a0) * 0.6F, 0, (float)Math.sin(a0) * 0.6F);
         Vector3f p1 = new Vector3f((float)Math.cos(a1) * 0.6F, 0, (float)Math.sin(a1) * 0.6F);
         Vector3f mid = new Vector3f(p0).add(p1).mul(0.5F);
         float len = p0.distance(p1);
         double ang = Math.atan2(p1.z - p0.z, p1.x - p0.x);
         Matrix4f s = new Matrix4f(in).translate(mid).rotateY((float)-ang);
         Companions.box(s, e, vc, new Quaternionf(), -len / 2, -0.001F, -0.01F, len / 2, 0.0F, 0.01F, alpha(col, 0.8F * pulse), FULL);
      }

      // Glyph sparks rising from the circle.
      for (int i = 0; i < 6; i++) {
         double life = (t * 0.6 + i / 6.0) % 1.0;
         double a = i * 2.1 + Math.floor(t * 0.6 + i / 6.0) * 1.3;
         float sx = (float)Math.cos(a) * 0.7F;
         float sz = (float)Math.sin(a) * 0.7F;
         float sy = y - (float)life * 1.4F;
         float s = 0.03F;
         Companions.box(m, e, vc, new Quaternionf().rotateY((float)(t * 3 + i)), sx - s, sy - s, sz - s, sx + s, sy + s, sz + s, alpha(col, 1.0F - (float)life), FULL);
      }
   }

   private static void crystals(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, double t, int col) {
      for (int i = 0; i < 6; i++) {
         double a = t * 0.7 + i * Math.PI * 2 / 6;
         float x = (float)Math.cos(a) * 0.7F;
         float z = (float)Math.sin(a) * 0.7F;
         float y = 0.75F + (float)Math.sin(t * 1.8 + i) * 0.12F;
         Matrix4f c = new Matrix4f(m).translate(x, y, z).rotateY((float)(t * 1.5 + i));
         Hats3D.frustum(c, e, vc, new Vector3f(0, -0.16F, 0), 0.0F, new Vector3f(0, 0, 0), 0.06F, 4, alpha(col, 0.9F), FULL);
         Hats3D.frustum(c, e, vc, new Vector3f(0, 0, 0), 0.06F, new Vector3f(0, 0.1F, 0), 0.0F, 4, alpha(mix(col, 0xFFFFFFFF, 0.3F), 0.9F), FULL);
         Hats3D.frustum(c, e, vc, new Vector3f(0, -0.2F, 0), 0.0F, new Vector3f(0, 0.0F, 0), 0.1F, 4, alpha(col, 0.18F), FULL);
      }
   }

   private static void flames(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, double t) {
      for (int i = 0; i < 14; i++) {
         double a = i * Math.PI * 2 / 14 + t * 0.4;
         float r = 0.62F;
         float x = (float)Math.cos(a) * r;
         float z = (float)Math.sin(a) * r;
         float flick = 0.7F + 0.3F * (float)Math.sin(t * 9 + i * 1.7);
         float h = 0.28F * flick + 0.06F * (float)Math.sin(t * 5 + i);
         float lean = (float)Math.sin(t * 3 + i) * 0.04F;
         Hats3D.frustum(m, e, vc, new Vector3f(x, FEET, z), 0.07F, new Vector3f(x + lean, FEET - h, z), 0.0F, 6, 0xC0FF5A1F, FULL);
         Hats3D.frustum(m, e, vc, new Vector3f(x, FEET, z), 0.045F, new Vector3f(x + lean * 0.6F, FEET - h * 0.65F, z), 0.0F, 6, 0xE0FFD54A, FULL);
      }

      Companions.ring(new Matrix4f(m).translate(0, FEET - 0.005F, 0), e, vc, 0.5F, 0.72F, 0x50FF7A2A, 0.0F);
   }

   private static void energy(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, double t, int col) {
      for (int i = 0; i < 4; i++) {
         double life = (t * 0.5 + i / 4.0) % 1.0;
         float y = FEET - (float)life * 1.9F;
         float r = 0.55F + 0.1F * (float)Math.sin(life * Math.PI);
         float a = (float)Math.sin(life * Math.PI);
         Matrix4f g = new Matrix4f(m).translate(0, y, 0).rotateY((float)(t + i));
         Companions.ring(g, e, vc, r - 0.025F, r, alpha(col, 0.9F * a), 0.0F);
         Companions.ring(g, e, vc, r - 0.08F, r - 0.025F, alpha(col, 0.25F * a), 0.001F);
      }
   }

   private static void orbs(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, double t, int col) {
      float[] tilt = {0.5F, -0.5F, 1.2F};
      for (int i = 0; i < 3; i++) {
         Matrix4f o = new Matrix4f(m).translate(0, 0.8F, 0).rotateZ(tilt[i]).rotateX(i * 0.7F);
         for (int k = 0; k < 7; k++) {
            double a = t * (1.6 + i * 0.3) - k * 0.12 + i * 2.0;
            float x = (float)Math.cos(a) * 0.65F;
            float z = (float)Math.sin(a) * 0.65F;
            float s = k == 0 ? 0.045F : 0.03F * (1 - k / 8.0F);
            int c = k == 0 ? 0xFFFFFFFF : alpha(col, 1.0F - k / 7.0F);
            Companions.box(o, e, vc, new Quaternionf().rotateY((float)a), x - s, -s, z - s, x + s, s, z + s, c, FULL);
         }
      }
   }

   private static void saturn(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, double t, int col) {
      Matrix4f r = new Matrix4f(m).translate(0, 0.55F, 0).rotateZ(0.3F).rotateX(0.25F).rotateY((float)(t * 0.6));
      Companions.ring(r, e, vc, 0.62F, 0.72F, alpha(col, 0.75F), 0.0F);
      Companions.ring(r, e, vc, 0.74F, 0.8F, alpha(mix(col, 0xFFFFFFFF, 0.4F), 0.5F), 0.001F);
      for (int i = 0; i < 18; i++) {
         double a = i * Math.PI * 2 / 18 + t * 0.9;
         float rr = 0.67F + (i % 3) * 0.04F;
         Companions.box(r, e, vc, new Quaternionf().rotateY((float)a), (float)Math.cos(a) * rr - 0.015F, -0.015F, (float)Math.sin(a) * rr - 0.015F,
            (float)Math.cos(a) * rr + 0.015F, 0.015F, (float)Math.sin(a) * rr + 0.015F, 0xFFFFFFFF, FULL);
      }
   }


   // --- textured falling auras: petals, leaves, snow, feathers --------------------------------------

   private static final Map<String, net.minecraft.resources.Identifier> FALL_TEX = new ConcurrentHashMap<>();
   private static final Matrix4f SCRATCH = new Matrix4f();
   private static final Vector3f P = new Vector3f();

   private static net.minecraft.resources.Identifier fallTexture(String name) {
      return FALL_TEX.computeIfAbsent(name, n -> net.minecraft.resources.Identifier.fromNamespaceAndPath("astra", "textures/fx/aura_" + n + ".png"));
   }

   /** Count, size, fall time (s), turning speed, flutter and sideways drift for each look. */
   private static float[] fallParams(String tex) {
      return switch (tex) {
         case "maple" -> new float[]{16, 0.15F, 6.0F, 2.6F, 1.0F, 0.9F};
         case "snow" -> new float[]{30, 0.09F, 9.0F, 1.2F, 0.5F, 0.5F};
         case "feather" -> new float[]{12, 0.18F, 8.0F, 1.5F, 1.2F, 0.4F};
         default -> new float[]{22, 0.13F, 7.0F, 2.0F, 0.8F, 0.7F};
      };
   }

   /** Textured quads that tumble down around you while slowly circling; no allocations per frame. */
   private static void fall(String tex, PoseStack.Pose e, VertexConsumer vc, double t, int tint) {
      float[] p = fallParams(tex);
      int n = (int)p[0];
      float size = p[1];
      for (int i = 0; i < n; i++) {
         float seed = (i * 0.6180339F) % 1.0F;
         double life = (t / p[2] + seed * 7.0 + i / (double)n) % 1.0;
         float lf = (float)life;
         float y = -0.75F + lf * (FEET + 0.73F);
         double a = seed * 6.2831853 + t * 0.35 * p[5] * (i % 2 == 0 ? 1 : -0.6) + Math.sin(t * 0.9 + i) * 0.35;
         float r = 0.45F + 0.5F * ((i * 0.37F) % 1.0F) + 0.08F * (float)Math.sin(t * 1.3 + i * 2.1);
         float x = (float)Math.cos(a) * r;
         float z = (float)Math.sin(a) * r;
         float a0 = Math.min(1.0F, Math.min(lf * 8.0F, (1.0F - lf) * 10.0F));
         float flutter = (float)Math.sin(t * 2.3 * p[4] + i * 1.9) * 0.5F;
         SCRATCH.set(e.pose()).translate(x, y, z).rotateY((float)(t * p[3] * 0.4 + i)).rotateX(0.45F + flutter * 0.6F).rotateZ((float)Math.sin(t * 1.7 * p[4] + i) * 0.6F);
         int c = tint >= 0 ? 0xFF000000 | tint : 0xFFFFFFFF;
         float s = size * (0.8F + 0.5F * ((i * 0.73F) % 1.0F));
         texQuad(SCRATCH, e, vc, s, alpha(c, a0));
      }
   }

   private static void texQuad(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, float s, int argb) {
      float r = (argb >> 16 & 255) / 255.0F;
      float g = (argb >> 8 & 255) / 255.0F;
      float b = (argb & 255) / 255.0F;
      float al = (argb >>> 24) / 255.0F;
      for (int pass = 0; pass < 2; pass++) {
         for (int k = 0; k < 4; k++) {
            int c = pass == 0 ? k : 3 - k;
            float cx = c == 0 || c == 3 ? -s : s;
            float cz = c < 2 ? -s : s;
            P.set(cx, 0.0F, cz);
            m.transformPosition(P);
            vc.addVertex(P.x, P.y, P.z).setColor(r, g, b, al).setUv(c == 0 || c == 3 ? 0.0F : 1.0F, c < 2 ? 0.0F : 1.0F)
               .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(FULL).setNormal(e, 0.0F, -1.0F, 0.0F);
         }
      }
   }

   private static int mix(int a, int b, float k) {
      int r = (int)((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * k);
      int g = (int)((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * k);
      int bl = (int)((a & 255) + ((b & 255) - (a & 255)) * k);
      return 0xFF000000 | r << 16 | g << 8 | bl;
   }

   // --- trails: glowing footprints on the ground along the path you walked ---------------------------

   /** One footprint: where, which way the foot pointed, left or right foot, when it was set down. */
   private record Step(double x, double y, double z, float fx, float fz, boolean left, long at, int n) {
   }

   private record Walk(Deque<Step> steps, double[] last, boolean[] left, int[] count) {
   }

   private static final Map<UUID, Walk> WALKS = new ConcurrentHashMap<>();
   private static final long LIFE = 2600L;
   private static final double STRIDE = 0.62;

   private static void ribbon(UUID owner, AvatarRenderState state, PoseStack matrices, SubmitNodeCollector queue, double t, Cosmetics.Cosmetic trail) {
      long now = System.currentTimeMillis();
      Walk w = WALKS.computeIfAbsent(owner, k -> new Walk(new ArrayDeque<>(), new double[]{Double.NaN, 0, 0}, new boolean[]{false}, new int[]{0}));
      double px = state.x;
      double py = state.y;
      double pz = state.z;
      double[] last = w.last();
      if (Double.isNaN(last[0])) {
         last[0] = px;
         last[1] = py;
         last[2] = pz;
      } else {
         double dx = px - last[0];
         double dz = pz - last[2];
         double dist = Math.sqrt(dx * dx + dz * dz);
         if (dist > 4.0) {
            // Teleported: start a new path.
            last[0] = px;
            last[1] = py;
            last[2] = pz;
         } else if (dist >= STRIDE) {
            // Only while walking on the ground (not mid-jump or falling).
            if (Math.abs(py - last[1]) < 0.3) {
               float fx = (float)(dx / dist);
               float fz = (float)(dz / dist);
               boolean left = w.left()[0] = !w.left()[0];
               w.steps().addLast(new Step(px - dx * 0.25, py, pz - dz * 0.25, fx, fz, left, now, w.count()[0]++));
            }

            last[0] = px;
            last[1] = py;
            last[2] = pz;
         }
      }

      Deque<Step> steps = w.steps();
      while (!steps.isEmpty() && now - steps.peekFirst().at() > LIFE) {
         steps.removeFirst();
      }

      while (steps.size() > 24) {
         steps.removeFirst();
      }

      if (steps.isEmpty()) {
         return;
      }

      String style = trail.data().has("style") ? trail.data().get("style").getAsString() : "rainbow";
      int col = 0xFF000000 | Cosmetics.color(trail);
      float body = state instanceof net.minecraft.client.renderer.entity.state.LivingEntityRenderState ls ? ls.bodyRot : 0.0F;
      // World -> this model space: undo the renderer's body turn, flip and the 1.501 shift.
      Quaternionf undo = new Quaternionf().rotateY((float)Math.toRadians(-(180.0F - body)));
      Step[] all = steps.toArray(new Step[0]);
      int tint = Extras.tintOf(owner, "trail");
      boolean sparks = Extras.trailParticles();
      queue.submitCustomGeometry(matrices, RenderTypes.entityTranslucent(SongPanel.white()), (e, vc) -> Companions.tinted(tint, () -> {
         Matrix4f m = e.pose();
         for (Step s : all) {
            float age = (now - s.at()) / (float)LIFE;
            // Pressed in at full strength, then slowly fading away.
            float a = age < 0.55F ? 1.0F : 1.0F - (age - 0.55F) / 0.45F;
            a *= Math.min(1.0F, (now - s.at()) / 90.0F + 0.35F);
            if (a <= 0.01F) {
               continue;
            }

            int n = s.n();
            int c0;
            switch (style) {
               case "fire" -> c0 = mix(0xFFFF3A00, 0xFFFFD84A, (float)(0.5 + 0.5 * Math.sin(t * 6 + n)));
               case "ice" -> c0 = mix(0xFF7FDBFF, 0xFFFFFFFF, 0.3F + 0.4F * age);
               case "void" -> c0 = mix(0xFFB46CFF, 0xFF2A0050, age);
               case "sakura" -> c0 = mix(0xFFFF7AA8, 0xFFFFE3EE, (float)(0.5 + 0.5 * Math.sin(n * 1.7)));
               case "aurora" -> c0 = mix(mix(0xFF3DFFA8, 0xFF2AD7FF, (float)(0.5 + 0.5 * Math.sin(n * 0.4 + t * 1.5))), 0xFFB06CFF, age);
               case "gold" -> c0 = mix(0xFFFFE680, 0xFFB8860B, (float)(0.5 + 0.5 * Math.sin(n * 0.9 + t * 3)));
               case "candy" -> c0 = n % 2 == 0 ? 0xFFE8243C : 0xFFFFF4F0;
               case "lava" -> c0 = mix(0xFFFFB02E, 0xFF5A0A02, age * 0.8F + 0.2F * (float)Math.abs(Math.sin(n * 1.3)));
               case "ocean" -> c0 = mix(mix(0xFF0A5BD8, 0xFF3FE8FF, (float)(0.5 + 0.5 * Math.sin(n * 0.6 + t * 2))), 0xFFE8FBFF, age * 0.6F);
               case "toxic" -> c0 = mix(0xFF6BFF2E, 0xFF1C4A08, (float)(0.5 + 0.5 * Math.sin(n * 1.1 + t * 4)) * 0.6F + age * 0.4F);
               case "galaxy" -> c0 = n % 5 == 0 ? 0xFFFFFFFF : mix(0xFF2A0C6E, 0xFFE04CFF, (float)(0.5 + 0.5 * Math.sin(n * 0.5 + t)));
               case "sunset" -> c0 = mix(mix(0xFFFF5A3C, 0xFFFFB347, (float)(0.5 + 0.5 * Math.sin(n * 0.35))), 0xFF8A2BE2, age * 0.7F);
               case "frost" -> c0 = mix(0xFFFFFFFF, 0xFF9AD8FF, (float)Math.abs(Math.sin(n * 2.3)) * 0.7F + age * 0.3F);
               case "color" -> c0 = col;
               default -> c0 = 0xFF000000 | Companions.hsv((n * 0.07 + t * 0.05) % 1.0);
            }

            float fx = s.fx();
            float fz = s.fz();
            // to the side of the walking direction: left foot left, right foot right
            float sx = s.left() ? -fz : fz;
            float sz = s.left() ? fx : -fx;
            double cx = s.x() + sx * 0.15;
            double cz = s.z() + sz * 0.15;
            float gy = (float)(s.y() - py);
            // A soft glow under the print, then the print itself: sole, heel and four toes.
            print(m, e, vc, undo, px, pz, gy, cx, cz, fx, fz, sx, sz, 0.0F, 0.0F, 0.15F, 0.1F, alpha(c0, 0.07F * a));
            print(m, e, vc, undo, px, pz, gy, cx, cz, fx, fz, sx, sz, 0.035F, 0.0F, 0.085F, 0.05F, alpha(c0, 0.85F * a));
            print(m, e, vc, undo, px, pz, gy, cx, cz, fx, fz, sx, sz, -0.085F, 0.0F, 0.045F, 0.042F, alpha(c0, 0.85F * a));
            for (int toe = 0; toe < 4; toe++) {
               float side = (toe - 1.5F) * 0.024F * (s.left() ? -1 : 1);
               float fwd = 0.135F - Math.abs(toe - 1.0F) * 0.012F;
               float r = toe == 0 ? 0.017F : 0.012F;
               print(m, e, vc, undo, px, pz, gy, cx, cz, fx, fz, sx, sz, fwd, side, r, r, alpha(c0, 0.8F * a));
            }

            if (style.equals("sakura") && n % 2 == 0) {
               // A couple of petals dropped next to the print.
               for (int k = 0; k < 2; k++) {
                  double ox = Math.sin(n * 3.1 + k * 2.0) * 0.22;
                  double oz = Math.cos(n * 2.3 + k * 1.7) * 0.22;
                  int pc = k == 0 ? 0xFFFF8FB7 : 0xFFFFC2D9;
                  print(m, e, vc, undo, px, pz, gy, cx + ox, cz + oz, (float)Math.cos(n + k), (float)Math.sin(n + k), -(float)Math.sin(n + k), (float)Math.cos(n + k), 0.0F, 0.0F, 0.03F, 0.02F, alpha(pc, 0.9F * a));
               }
            }

            if (sparks && age < 0.35F && !style.equals("sakura")) {
               // A few motes rise from a fresh print.
               float rise = age / 0.35F;
               for (int k = 0; k < 2; k++) {
                  double ox = cx + Math.sin(n * 1.9 + k * 2.4) * 0.08;
                  double oz = cz + Math.cos(n * 1.3 + k * 2.4) * 0.08;
                  Vector3f d = new Vector3f((float)(ox - px), gy + 0.05F + rise * 0.45F, (float)(oz - pz));
                  undo.transform(d);
                  Vector3f q = new Vector3f(-d.x, -d.y + 1.501F, d.z);
                  float z = 0.018F * (1.0F - rise);
                  Companions.box(m, e, vc, new Quaternionf().rotateY((float)(t * 4 + n + k)), q.x - z, q.y - z, q.z - z, q.x + z, q.y + z, q.z + z, alpha(mix(c0, 0xFFFFFFFF, 0.5F), 1.0F - rise), FULL);
               }
            }
         }
      }));
   }

   /** A flat rounded-ish patch on the ground (an octagon) around a point of the footprint. */
   private static void print(Matrix4f m, com.mojang.blaze3d.vertex.PoseStack.Pose e, com.mojang.blaze3d.vertex.VertexConsumer vc, Quaternionf undo, double px, double pz,
      float gy, double cx, double cz, float fx, float fz, float sx, float sz, float fwd, float side, float halfLen, float halfWid, int argb) {
      fwd *= 1.4F;
      side *= 1.4F;
      halfLen *= 1.4F;
      halfWid *= 1.4F;
      double ox = cx + fx * fwd + sx * side;
      double oz = cz + fz * fwd + sz * side;
      Vector3f[] ring = new Vector3f[8];
      for (int i = 0; i < 8; i++) {
         double ang = i * Math.PI / 4.0 + Math.PI / 8.0;
         double l = Math.cos(ang) * halfLen;
         double wd = Math.sin(ang) * halfWid;
         Vector3f d = new Vector3f((float)(ox + fx * l + sx * wd - px), gy + 0.012F, (float)(oz + fz * l + sz * wd - pz));
         undo.transform(d);
         ring[i] = new Vector3f(-d.x, -d.y + 1.501F, d.z);
      }

      for (int i = 0; i < 8; i += 2) {
         Vector3f a = ring[i];
         Vector3f b = ring[(i + 1) % 8];
         Vector3f c = ring[(i + 2) % 8];
         Vector3f mid = new Vector3f(ring[0]).add(ring[4]).mul(0.5F);
         Companions.quad(m, e, vc, mid, a, b, c, argb, 1.0F, FULL);
         Companions.quad(m, e, vc, c, b, a, mid, argb, 1.0F, FULL);
      }
   }
}
