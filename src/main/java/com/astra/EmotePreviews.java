package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;

/**
 * Admin panel previews of the emotes: every emote is posed on a real player model 15 times a
 * second and the joint angles are saved as JSON (deploy uploads it; the panel plays it on a 3D figure).
 */
public final class EmotePreviews {
   private EmotePreviews() {
   }

   public static int export(Path out) throws Exception {
      PlayerModel model = new PlayerModel(Minecraft.getInstance().getEntityModels().bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER), false);
      ModelPart[] parts = {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
      String[] names = {"head", "body", "ra", "la", "rl", "ll"};
      JsonObject all = new JsonObject();
      for (Emotes.Emote e : Emotes.ALL) {
         JsonArray frames = new JsonArray();
         float len = Math.min(e.seconds(), 6.0F);
         for (float t = 0.0F; t < len; t += 1.0F / 15.0F) {
            for (ModelPart p : parts) {
               p.resetPose();
               p.visible = true;
            }

            Emotes.poseAt(model, e, t);
            JsonObject f = new JsonObject();
            for (int i = 0; i < parts.length; i++) {
               ModelPart p = parts[i];
               JsonArray a = new JsonArray();
               a.add(round(p.xRot));
               a.add(round(p.yRot));
               a.add(round(p.zRot));
               a.add(round(p.y));
               a.add(p.visible ? round(p.yScale) : 0.0F);
               f.add(names[i], a);
            }

            frames.add(f);
         }

         JsonObject o = new JsonObject();
         o.addProperty("name", e.name());
         o.add("frames", frames);
         all.add(e.id(), o);
      }

      Files.createDirectories(out.getParent());
      com.astra.AtomicIo.writeString(out, all.toString(), StandardCharsets.UTF_8);
      return all.size();
   }


   /**
    * Everything the renderer needs to redraw an emote outside the game (tools/emote_film.py): per frame, every
    * part's pivot, turn and scale, the elbow / knee / waist bends and the whole-body root. Angles in radians.
    */
   public static int exportFilm(Path out, float fps, float maxSeconds) throws Exception {
      PlayerModel model = new PlayerModel(Minecraft.getInstance().getEntityModels().bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER), false);
      ModelPart[] parts = {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
      String[] names = {"head", "body", "ra", "la", "rl", "ll"};
      JsonObject all = new JsonObject();
      for (Emotes.Emote e : Emotes.ALL) {
         JsonArray frames = new JsonArray();
         float len = Math.min(e.seconds(), maxSeconds);
         for (float t = 0.0F; t < len; t += 1.0F / fps) {
            model.root().resetPose();
            Bend.clear(model.rightArm, model.leftArm, model.rightLeg, model.leftLeg, model.body);
            for (ModelPart p : parts) {
               p.resetPose();
               p.visible = true;
            }

            Emotes.poseAt(model, e, t);
            JsonObject f = new JsonObject();
            for (int i = 0; i < parts.length; i++) {
               ModelPart p = parts[i];
               JsonArray a = new JsonArray();
               for (float v : new float[]{p.x, p.y, p.z, p.xRot, p.yRot, p.zRot, p.xScale, p.yScale, p.zScale}) {
                  a.add(round(v));
               }

               Float bend = Bend.angle(p);
               a.add(bend == null ? 0.0F : round(bend));
               a.add(p.visible ? 1 : 0);
               f.add(names[i], a);
            }

            ModelPart r = model.root();
            JsonArray ra = new JsonArray();
            for (float v : new float[]{r.x, r.y, r.z, r.xRot, r.yRot, r.zRot}) {
               ra.add(round(v));
            }

            f.add("root", ra);
            frames.add(f);
         }

         JsonObject o = new JsonObject();
         o.addProperty("name", e.name());
         o.addProperty("fps", fps);
         o.addProperty("seconds", e.seconds());
         o.add("frames", frames);
         all.add(e.id(), o);
      }

      Files.createDirectories(out.getParent());
      Files.writeString(out, all.toString(), StandardCharsets.UTF_8);
      return all.size();
   }

   private static float round(float v) {
      return Math.round(v * 1000.0F) / 1000.0F;
   }
}
