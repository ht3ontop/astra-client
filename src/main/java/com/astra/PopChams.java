package com.astra;

import com.astra.mixin.ModelPartCubesAccessor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Totem pop chams: a frozen see-through copy of the player's real model, in the exact pose they had when the
 * totem popped, filled and/or as a wireframe of the model's boxes, fading and (optionally) falling apart.
 *
 * Based on Totem Pop Chams by Walksy (MIT licence, see /licenses/TotemPopChams-LICENSE.txt), ported to
 * Mojang names and Astra's own settings and rendering.
 */
public final class PopChams {
   private static final int LIGHT = 0xF000F0;
   private static final List<Cham> ACTIVE = new CopyOnWriteArrayList<>();

   private PopChams() {
   }

   private enum Part {
      HEAD,
      BODY,
      LEFT_ARM,
      RIGHT_ARM,
      LEFT_LEG,
      RIGHT_LEG
   }

   /** One captured pop: where, which way the body faced, the posed model copy and the flying pose. */
   private record Cham(double x, double y, double z, float bodyYaw, PlayerModel model, UUID seed, long start,
                       float glide, float pitch, boolean spin, boolean flyYRot, float flyRot) {
   }

   public static void register() {
      com.astra.SafeTick.afterEntities(PopChams::render);
   }

   public static void clear() {
      ACTIVE.clear();
   }

   /** Gametest / preview: how many chams are showing. */
   public static int count() {
      return ACTIVE.size();
   }

   /** How long a cham lives, in ticks (the life slider in seconds, times the global effect length). */
   private static float lifeTicks() {
      return Math.max(0.5F, (float)Effects.popChamsLife) * (float)Trails.fxLength * 20.0F;
   }

   /** The player popped a totem: freeze a copy of their model in its current pose. */
   @SuppressWarnings({"unchecked", "rawtypes"})
   public static void capture(Player p) {
      Minecraft mc = Minecraft.getInstance();
      try {
         EntityRenderer<Entity, ?> r = (EntityRenderer)mc.getEntityRenderDispatcher().getRenderer(p);
         if (!(r.createRenderState(p, 1.0F) instanceof AvatarRenderState st)) {
            return;
         }

         PlayerModel model = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
         model.setupAnim(st);
         // Only the base body: no hat, jacket, sleeves or trouser layers.
         model.hat.visible = false;
         model.jacket.visible = false;
         model.leftSleeve.visible = false;
         model.rightSleeve.visible = false;
         model.leftPants.visible = false;
         model.rightPants.visible = false;
         if (ACTIVE.size() > 40) {
            ACTIVE.remove(0);
         }

         ACTIVE.add(new Cham(p.getX(), p.getY(), p.getZ(), p.yBodyRot, model, UUID.randomUUID(), System.nanoTime(),
            st.fallFlyingScale(), st.xRot, st.isAutoSpinAttack, st.shouldApplyFlyingYRot, st.flyingYRot));
      } catch (Throwable e) {
         AstraClient.LOGGER.debug("Pop chams capture failed: {}", e.toString());
      }
   }

   private static void render(WorldRenderContext ctx) {
      if (ACTIVE.isEmpty()) {
         return;
      }

      long now = System.nanoTime();
      float life = lifeTicks();
      ACTIVE.removeIf(c -> (now - c.start) / 1.0E9 * 20.0 >= life);
      Vec3 cam = ctx.worldState().cameraRenderState.pos;
      PoseStack ms = ctx.matrices();
      RenderType fillType = RenderTypes.entityTranslucent(SongPanel.white());
      for (Cham c : ACTIVE) {
         float age = (float)((now - c.start) / 1.0E9 * 20.0);
         float spread = displacement(age);
         float alpha = alpha(age, life, spread);
         if (Effects.popChamsFill) {
            int color = withAlpha(Effects.popChamsColor, Effects.popChamsFillAlpha / 100.0F * alpha);
            push(ms, c, cam);
            if (!Effects.popChamsDisperse) {
               ctx.commandQueue().submitCustomGeometry(ms, fillType, (e, vc) ->
                  c.model.renderToBuffer(from(e), vc, LIGHT, OverlayTexture.NO_OVERLAY, color));
            } else {
               for (Part part : Part.values()) {
                  Vec3 d = partDisplacement(c, part, spread);
                  ms.pushPose();
                  ms.translate(d.x, d.y, d.z);
                  ctx.commandQueue().submitCustomGeometry(ms, fillType, (e, vc) ->
                     part(c.model, part).render(from(e), vc, LIGHT, OverlayTexture.NO_OVERLAY, color));
                  ms.popPose();
               }
            }

            ms.popPose();
         }

         if (Effects.popChamsWire && Effects.popChamsWireThickness > 0.0) {
            int color = withAlpha(Effects.popChamsWireColor, 0.9F * alpha);
            float width = (float)Effects.popChamsWireThickness;
            push(ms, c, cam);
            for (Part part : Part.values()) {
               Vec3 d = partDisplacement(c, part, spread);
               ms.pushPose();
               ms.translate(d.x, d.y, d.z);
               ModelPart mp = part(c.model, part);
               ctx.commandQueue().submitCustomGeometry(ms, RenderTypes.lines(), (e, vc) -> wireframe(mp, from(e), vc, color, width));
               ms.popPose();
            }

            ms.popPose();
         }
      }
   }

   /** Where the model stands and how it's turned, like a living entity is drawn (a bit slimmer). */
   private static void push(PoseStack ms, Cham c, Vec3 cam) {
      ms.pushPose();
      ms.translate(c.x - cam.x, c.y - cam.y, c.z - cam.z);
      ms.mulPose(Axis.YP.rotationDegrees(180.0F - c.bodyYaw));
      ms.scale(-1.0F, -1.0F, 1.0F);
      ms.scale(0.8F, 0.9F, 0.8F);
      ms.translate(0.0F, -1.5F, 0.0F);
      // Elytra / riptide pose.
      if (!c.spin) {
         ms.mulPose(Axis.XP.rotationDegrees(c.glide * (90.0F - c.pitch)));
      }

      if (c.flyYRot) {
         ms.mulPose(Axis.YP.rotation(c.flyRot));
      }
   }

   /** How far the parts have drifted apart (0 = together). */
   private static float displacement(float age) {
      if (!Effects.popChamsDisperse) {
         return 0.0F;
      }

      float s = Math.max(0.0F, age - 1.0F);
      float speed = (float)Mth.clamp(Effects.popChamsSpeed, 1.0, 10.0);
      float k = (float)Math.pow(speed / 10.0F, 2.0) * 2.0F;
      return (float)Math.min(s * k, Effects.popChamsDistance);
   }

   /** Fades over the last fifth of the life, and as the parts drift apart. */
   private static float alpha(float age, float life, float spread) {
      if (!Effects.popChamsFade) {
         return 1.0F;
      }

      float s = Math.max(0.0F, age - 1.0F);
      float from = life * 0.8F;
      float l = s >= from ? 1.0F - (s - from) / (life - from) : 1.0F;
      float d = Effects.popChamsDisperse && Effects.popChamsDistance > 0.0 ? (float)(1.0 - spread / Effects.popChamsDistance) : 1.0F;
      return Mth.clamp(l * d, 0.0F, 1.0F);
   }

   /** Each part drifts its own way (with a little random wobble that stays the same for this pop). */
   private static Vec3 partDisplacement(Cham c, Part part, float spread) {
      if (!Effects.popChamsDisperse || spread <= 0.0F) {
         return Vec3.ZERO;
      }

      RandomSource rand = RandomSource.create(c.seed.getMostSignificantBits() ^ c.seed.getLeastSignificantBits() ^ part.ordinal());
      Vec3 base = switch (part) {
         case HEAD -> new Vec3(0.0, -1.0, 0.0);
         case BODY -> Vec3.ZERO;
         case LEFT_ARM -> new Vec3(1.0, 0.0, 0.0);
         case RIGHT_ARM -> new Vec3(-1.0, 0.0, 0.0);
         case LEFT_LEG -> new Vec3(0.3, 1.0, 0.0);
         case RIGHT_LEG -> new Vec3(-0.3, 1.0, 0.0);
      };
      Vec3 noise = new Vec3((rand.nextDouble() - 0.5) * 0.5, (rand.nextDouble() - 0.5) * 0.5, (rand.nextDouble() - 0.5) * 0.5);
      return base.add(noise).normalize().scale(spread);
   }

   private static ModelPart part(PlayerModel m, Part part) {
      return switch (part) {
         case HEAD -> m.head;
         case BODY -> m.body;
         case LEFT_ARM -> m.leftArm;
         case RIGHT_ARM -> m.rightArm;
         case LEFT_LEG -> m.leftLeg;
         case RIGHT_LEG -> m.rightLeg;
      };
   }

   /** The twelve edges of every box of this model part, as lines. */
   private static void wireframe(ModelPart part, PoseStack ps, VertexConsumer vc, int argb, float width) {
      ps.pushPose();
      part.translateAndRotate(ps);
      PoseStack.Pose e = ps.last();
      for (ModelPart.Cube cube : ((ModelPartCubesAccessor)(Object)part).astra$cubes()) {
         float x1 = cube.minX / 16.0F;
         float y1 = cube.minY / 16.0F;
         float z1 = cube.minZ / 16.0F;
         float x2 = cube.maxX / 16.0F;
         float y2 = cube.maxY / 16.0F;
         float z2 = cube.maxZ / 16.0F;
         Vector3f[] v = {
            new Vector3f(x1, y1, z1), new Vector3f(x2, y1, z1), new Vector3f(x2, y2, z1), new Vector3f(x1, y2, z1),
            new Vector3f(x1, y1, z2), new Vector3f(x2, y1, z2), new Vector3f(x2, y2, z2), new Vector3f(x1, y2, z2)
         };
         int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
         for (int[] edge : edges) {
            Vector3f a = v[edge[0]];
            Vector3f b = v[edge[1]];
            Vector3f n = new Vector3f(b).sub(a).normalize();
            vc.addVertex(e, a.x, a.y, a.z).setColor(argb).setNormal(e, n.x, n.y, n.z).setLineWidth(width);
            vc.addVertex(e, b.x, b.y, b.z).setColor(argb).setNormal(e, n.x, n.y, n.z).setLineWidth(width);
         }
      }

      ps.popPose();
   }

   private static PoseStack from(PoseStack.Pose e) {
      PoseStack m = new PoseStack();
      m.last().pose().set(e.pose());
      m.last().normal().set(e.normal());
      return m;
   }

   private static int withAlpha(int rgb, float a) {
      int alpha = Mth.clamp((int)(Mth.clamp(a, 0.0F, 1.0F) * 255.0F), 0, 255);
      return alpha << 24 | rgb & 0xFFFFFF;
   }
}
