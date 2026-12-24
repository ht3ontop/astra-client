package com.astra.studio.cosmetic;

import java.awt.Color;
import java.util.Map;
import com.astra.studio.compat.Compat;
import com.astra.studio.view.DeathGhost;
import com.astra.studio.view.GroundFx;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.RandomSource;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.model.geom.ModelPart.Cube;

public final class LightArmor {
   public static final String ID = "lightarmor";
   public static final int RAINBOW = -16711423;
   private static final int CYAN = 1630463;
   private static final int BLUE = 3046399;
   private static final Map<String, Integer> OLD = Map.of(
      "lightarmor_cyan",
      -15146753,
      "lightarmor_violet",
      -6140929,
      "lightarmor_fire",
      -46564,
      "lightarmor_green",
      -13893782,
      "lightarmor_gold",
      -14020,
      "lightarmor_white",
      -1445121,
      "lightarmor_rainbow",
      -16711423
   );
   private static final RandomSource RANDOM = RandomSource.create();
   private static final LightArmor.Fit HEAD = new LightArmor.Fit(0.85F, 0.85F, 0.85F, 0.35F, 0.85F);
   private static final LightArmor.Fit BODY = new LightArmor.Fit(0.5F, 0.5F, 0.1F, 0.35F, 0.5F);
   private static final LightArmor.Fit ARM = new LightArmor.Fit(-0.5F, 0.5F, 0.5F, 0.5F, 0.45F);
   private static final LightArmor.Fit LEG = new LightArmor.Fit(0.0F, 0.45F, -0.4F, 0.3F, 0.42F);

   static void register() {
      Cosmetics.auraDef("lightarmor", "Skin Shell", "Skin-Hülle");

      for (String id : OLD.keySet()) {
         Cosmetics.hiddenDef(new Cosmetics.Builder(id, Cosmetics.Slot.AURA, Cosmetics.Anchor.BODY, "Skin Shell", "Skin-Hülle").build());
      }
   }

   public static boolean is(String id) {
      return "lightarmor".equals(id) || OLD.containsKey(id);
   }

   public static void render(
      String id, PlayerModel model, PoseStack matrices, float age, boolean head, boolean chest, boolean legs, boolean feet, Auras.Sink sink
   ) {
      Cosmetics.Def def = Cosmetics.byId(id);
      if (def != null && is(id)) {
         Integer color = "lightarmor".equals(id) ? Cosmetics.color(def) : OLD.get(id);
         boolean rainbow = color != null && color == -16711423;
         int a = color == null ? 1630463 : color & 16777215;
         int b = color == null ? 3046399 : partner(a);
         float leg = feet ? 0.75F : (legs ? 0.3F : 0.0F);
         part(a, b, rainbow, model.head, HEAD, head ? 0.4F : 0.0F, 0, 0.0F, matrices, age, sink);
         part(a, b, rainbow, model.body, BODY, chest ? 0.7F : 0.0F, 0, 9.0F, matrices, age, sink);
         part(a, b, rainbow, model.leftArm, ARM, chest ? 0.7F : 0.0F, 1, 11.0F, matrices, age, sink);
         part(a, b, rainbow, model.rightArm, ARM, chest ? 0.7F : 0.0F, -1, 11.0F, matrices, age, sink);
         part(a, b, rainbow, model.leftLeg, LEG, leg, 1, 21.0F, matrices, age, sink);
         part(a, b, rainbow, model.rightLeg, LEG, leg, -1, 21.0F, matrices, age, sink);
      }
   }

   private static int partner(int rgb) {
      float[] h = Color.RGBtoHSB(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, null);
      return h[1] < 0.12F ? GroundFx.mix(rgb, 9221375, 0.35F) : Color.HSBtoRGB(h[0] + 0.055F, h[1], Math.min(1.0F, h[2] * 1.1F)) & 16777215;
   }

   private static void part(
      int a, int b, boolean rainbow, ModelPart part, LightArmor.Fit fit, float grow, int side, float down, PoseStack matrices, float age, Auras.Sink sink
   ) {
      if (part.visible && !part.isEmpty()) {
         Cube cube = part.getRandomCube(RANDOM);
         float left = side < 0 ? fit.outer + grow : fit.inner + (side == 0 ? grow : 0.0F);
         float right = side < 0 ? fit.inner : fit.outer + grow;
         float x0 = cube.minX - left;
         float x1 = cube.maxX + right;
         float y0 = cube.minY - fit.top - (fit.top > 0.2F ? grow : 0.0F);
         float y1 = cube.maxY + fit.bottom + grow;
         float z0 = cube.minZ - fit.depth - grow;
         float z1 = cube.maxZ + fit.depth + grow;
         matrices.pushPose();
         part.translateAndRotate(matrices);
         matrices.scale(0.0625F, 0.0625F, 0.0625F);

         for (int pass = 0; pass < 2; pass++) {
            boolean light = pass == 1;
            sink.draw(matrices, light ? Auras.light(DeathGhost.white()) : Compat.glow(DeathGhost.white()), (pose, vc) -> {
               LightArmor.Paint p = new LightArmor.Paint(vc, pose, a, b, rainbow, down, age, light);
               p.face(x0, y0, z0, x1 - x0, 0.0F, 0.0F, 0.0F, y1 - y0, 0.0F);
               p.face(x1, y0, z1, x0 - x1, 0.0F, 0.0F, 0.0F, y1 - y0, 0.0F);
               p.face(x1, y0, z0, 0.0F, 0.0F, z1 - z0, 0.0F, y1 - y0, 0.0F);
               p.face(x0, y0, z1, 0.0F, 0.0F, z0 - z1, 0.0F, y1 - y0, 0.0F);
               p.face(x0, y0, z1, x1 - x0, 0.0F, 0.0F, 0.0F, 0.0F, z0 - z1);
               p.face(x0, y1, z0, x1 - x0, 0.0F, 0.0F, 0.0F, 0.0F, z1 - z0);
            });
         }

         matrices.popPose();
      }
   }

   private LightArmor() {
   }

   private record Fit(float inner, float outer, float top, float bottom, float depth) {
   }

   private record Paint(VertexConsumer vc, Pose pose, int a, int b, boolean rainbow, float down, float age, boolean light) {
      void face(float x, float y, float z, float ux, float uy, float uz, float vx, float vy, float vz) {
         float w = Math.abs(ux) + Math.abs(uy) + Math.abs(uz);
         float h = Math.abs(vx) + Math.abs(vy) + Math.abs(vz);
         float[] s = steps(w);
         float[] t = steps(h);
         int[][] c = new int[s.length][t.length];

         for (int i = 0; i < s.length; i++) {
            for (int j = 0; j < t.length; j++) {
               float px = x + ux * s[i] + vx * t[j];
               float py = y + uy * s[i] + vy * t[j];
               float pz = z + uz * s[i] + vz * t[j];
               float edge = Math.min(Math.min(s[i], 1.0F - s[i]) * w, Math.min(t[j], 1.0F - t[j]) * h);
               c[i][j] = this.color(px, py, pz, (float)Math.exp(-edge * 1.5F));
            }
         }

         for (int i = 0; i + 1 < s.length; i++) {
            for (int j = 0; j + 1 < t.length; j++) {
               for (int k = 0; k < 4; k++) {
                  int m = k != 0 && k != 3 ? i : i + 1;
                  int n = k < 2 ? j : j + 1;
                  GroundFx.vertex(this.vc, this.pose, x + ux * s[m] + vx * t[n], y + uy * s[m] + vy * t[n], z + uz * s[m] + vz * t[n], 0.5F, 0.5F, c[m][n]);
               }
            }
         }
      }

      private static float[] steps(float size) {
         int mid = Math.max(1, Math.round((size - 2.6F) / 2.5F));
         float[] s = new float[mid + 5];
         s[1] = 0.4F / size;

         for (int i = 0; i <= mid; i++) {
            s[2 + i] = (1.3F + (size - 2.6F) * i / mid) / size;
         }

         s[mid + 3] = 1.0F - 0.4F / size;
         s[mid + 4] = 1.0F;
         return s;
      }

      private int color(float x, float y, float z, float edge) {
         float all = y + this.down;
         int rgb = this.rainbow
            ? Color.HSBtoRGB(all * 0.022F - this.age * 0.008F, 0.8F, 1.0F) & 16777215
            : GroundFx.mix(this.a, this.b, 0.5F + 0.5F * (float)Math.sin(all * 0.16F + z * 0.1F - this.age * 0.06F));
         float flow = 0.5F + 0.5F * (float)Math.sin(all * 0.42F + x * 0.35F - this.age * 0.08F + 1.6F * Math.sin(z * 0.45F + x * 0.3F + this.age * 0.045F));
         flow *= flow * flow;
         float run = (all + 12.0F - this.age * 0.75F % 90.0F) / 2.6F;
         float flash = (float)Math.exp(-run * run);
         return !this.light
            ? GroundFx.argb(rgb, 0.2F + 0.34F * edge + 0.12F * flow)
            : Auras.lit(0xFF000000 | GroundFx.mix(rgb, 16777215, 0.3F * edge + 0.4F * flash), 0.08F + 0.5F * edge + 0.24F * flow + 0.4F * flash);
      }
   }
}
