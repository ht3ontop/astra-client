package com.astra.gui;

import com.astra.Emotes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Matrix4f;

/**
 * Pictures of the emotes for the emote cards: your skin on a little figure in the emote's most telling
 * moment, playing the emote while the mouse is on the card (posed by the real emote code, whole-body turns
 * and jumps included, drawn with Box3D, no world needed).
 */
final class EmoteThumbs {
   /** One box of the figure: where it sits (Box3D space) and its cube with texture layout. */
   private record Part(Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int u, int v, int w, int h, int d) {
   }

   private static final Map<String, List<Part>> POSES = new HashMap<>();
   private static PlayerModel wide;
   private static PlayerModel slim;

   private EmoteThumbs() {
   }

   /** The moment shown on the card. */
   private static float moment(Emotes.Emote e) {
      return switch (e.id()) {
         case "melt" -> 3.2F;
         case "helicopter", "zen" -> 4.0F;
         case "chill" -> 3.0F;
         case "golem" -> 1.1F;
         case "minime" -> 0.5F;
         case "shout" -> 2.3F;
         case "trueheart" -> 1.5F;
         default -> Math.min(1.4F, e.seconds() * 0.4F);
      };
   }

   static void draw(GuiGraphics ctx, Emotes.Emote e, int x, int y, int w, int h) {
      draw(ctx, e, x, y, w, h, -1.0F);
   }

   /** playing >= 0: the emote that many seconds in (the card under the mouse plays it). */
   static void draw(GuiGraphics ctx, Emotes.Emote e, int x, int y, int w, int h, float playing) {
      PlayerSkin skin = TitleWardrobe.skin();
      boolean thin = skin.model() == PlayerModelType.SLIM;
      List<Part> parts;
      if (playing >= 0.0F) {
         // loop the first seconds of long emotes, skip the fade-in at the very start
         float len = Math.max(1.0F, Math.min(e.seconds() - 0.4F, 6.0F));
         parts = build(e, thin, 0.4F + playing % len);
      } else {
         parts = POSES.computeIfAbsent(e.id() + (thin ? "|slim" : "|wide"), k -> build(e, thin, moment(e)));
      }

      if (parts.isEmpty()) {
         return;
      }

      float scale = Math.max(1.0F, (h - 4) / 40.0F);
      Box3D r = new Box3D(skin.body().texturePath(), 64, 64, 0.12F, 0.55F, scale, x + w / 2.0F, y + h - 3);
      for (Part p : parts) {
         r.box(p.m, p.x0, p.y0, p.z0, p.x1, p.y1, p.z1, p.u, p.v, p.w, p.h, p.d);
      }
      ctx.enableScissor(x, y, x + w, y + h);
      r.draw(ctx);
      ctx.disableScissor();
   }

   private static List<Part> build(Emotes.Emote e, boolean thin, float at) {
      Minecraft mc = Minecraft.getInstance();
      if (thin && slim == null) {
         slim = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
      } else if (!thin && wide == null) {
         wide = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
      }
      PlayerModel m = thin ? slim : wide;
      ModelPart[] all = {m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
      for (ModelPart p : all) {
         p.resetPose();
         p.visible = true;
      }
      m.root().resetPose();
      Emotes.poseAt(m, e, at);
      // the whole-body turn / jump (backflips, levitating...) is on the root part
      ModelPart rp = m.root();
      rootM = new Matrix4f().translate(rp.x, rp.y, rp.z).rotateZYX(rp.zRot, rp.yRot, rp.xRot);
      com.astra.Bend.clear(m.rightArm, m.leftArm, m.rightLeg, m.leftLeg, m.body, m.rightSleeve, m.leftSleeve, m.rightPants, m.leftPants, m.jacket);

      List<Part> out = new ArrayList<>();
      int a = thin ? 3 : 4;
      // Head, body, arms, legs with their second layer: model-space cube (y down, front -z), texture spot.
      add(out, m.head, -4, -8, -4, 8, 8, 8, 0, 0, 0.0F);
      add(out, m.head, -4, -8, -4, 8, 8, 8, 32, 0, 0.5F);
      add(out, m.body, -4, 0, -2, 8, 12, 4, 16, 16, 0.0F);
      add(out, m.body, -4, 0, -2, 8, 12, 4, 16, 32, 0.25F);
      add(out, m.rightArm, -a + 1, -2, -2, a, 12, 4, 40, 16, 0.0F);
      add(out, m.rightArm, -a + 1, -2, -2, a, 12, 4, 40, 32, 0.25F);
      add(out, m.leftArm, -1, -2, -2, a, 12, 4, 32, 48, 0.0F);
      add(out, m.leftArm, -1, -2, -2, a, 12, 4, 48, 48, 0.25F);
      add(out, m.rightLeg, -2, 0, -2, 4, 12, 4, 0, 16, 0.0F);
      add(out, m.rightLeg, -2, 0, -2, 4, 12, 4, 0, 32, 0.25F);
      add(out, m.leftLeg, -2, 0, -2, 4, 12, 4, 16, 48, 0.0F);
      add(out, m.leftLeg, -2, 0, -2, 4, 12, 4, 0, 48, 0.25F);
      for (ModelPart p : all) {
         p.resetPose();
         p.visible = true;
      }
      m.root().resetPose();
      rootM = new Matrix4f();
      return out;
   }

   /** The root part's transform while a pose is read (identity otherwise). */
   private static Matrix4f rootM = new Matrix4f();

   /**
    * One cube of a posed part. Box3D has y up and the front at +z, so the part's matrix is turned
    * round the x axis (C = diag(1, -1, -1)) and lifted so the feet (y 24) stand at 0.
    */
   private static void add(List<Part> out, ModelPart p, float x, float y, float z, int w, int h, int d, int u, int v, float grow) {
      if (!p.visible) {
         return;
      }
      Matrix4f mp = new Matrix4f(rootM).translate(p.x, p.y, p.z).rotateZYX(p.zRot, p.yRot, p.xRot).scale(p.xScale, p.yScale, p.zScale);
      Matrix4f c = new Matrix4f().scale(1.0F, -1.0F, -1.0F);
      Matrix4f m = new Matrix4f().translate(0.0F, 24.0F, 0.0F).mul(c).mul(mp).mul(c);
      float x0 = x - grow;
      float x1 = x + w + grow;
      float y0 = y - grow;
      float y1 = y + h + grow;
      float z0 = z - grow;
      float z1 = z + d + grow;
      out.add(new Part(m, x0, -y1, -z1, x1, -y0, -z0, u, v, w, h, d));
   }
}
