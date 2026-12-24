package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Emotes made in Blockbench: animation files in the Bedrock / GeckoLib format
 * (assets/astra/emotes/&lt;id&gt;.animation.json, listed in index.json). Bones: head, body, right_arm,
 * left_arm, right_leg, left_leg, right_forearm / left_forearm (elbows), right_shin / left_shin (knees),
 * waist, and root (turns and moves the whole body around the hips). Rotations in degrees like
 * Blockbench shows them; keyframes may carry "easing" (easeOutBack, ...) or "lerp_mode".
 */
public final class EmoteFiles {
   /** One file emote: a keyframe track per part, looping or not, its length in seconds. */
   public record Clip(Map<String, List<Emotes.Frame>> tracks, boolean loop, float length) {
   }

   private static final Map<String, Clip> CLIPS = new LinkedHashMap<>();
   private static final List<Emotes.Emote> EMOTES = new ArrayList<>();

   static {
      try (InputStream in = EmoteFiles.class.getResourceAsStream("/assets/astra/emotes/index.json")) {
         if (in != null) {
            for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
               JsonObject o = e.getAsJsonObject();
               String id = o.get("id").getAsString();
               Clip clip = load(id);
               if (clip == null) {
                  continue;
               }

               CLIPS.put(id, clip);
               float seconds = o.has("seconds") ? o.get("seconds").getAsFloat() : clip.length();
               EMOTES.add(new Emotes.Emote(id, o.get("name").getAsString(), seconds, o.has("bpm") ? o.get("bpm").getAsFloat() : 60.0F,
                  o.has("canMove") && o.get("canMove").getAsBoolean(), o.has("joinable") && o.get("joinable").getAsBoolean()));
            }
         }
      } catch (Exception ex) {
         System.out.println("[astra] emote files: " + ex);
      }
   }

   private EmoteFiles() {
   }

   public static List<Emotes.Emote> emotes() {
      return EMOTES;
   }

   public static Clip get(String id) {
      return CLIPS.get(id);
   }

   private static Clip load(String id) throws Exception {
      try (InputStream in = EmoteFiles.class.getResourceAsStream("/assets/astra/emotes/" + id + ".animation.json")) {
         if (in == null) {
            return null;
         }

         JsonObject anims = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("animations");
         JsonObject anim = anims.entrySet().iterator().next().getValue().getAsJsonObject();
         boolean loop = anim.has("loop") && anim.get("loop").isJsonPrimitive() && anim.get("loop").getAsJsonPrimitive().isBoolean() && anim.get("loop").getAsBoolean();
         float length = anim.has("animation_length") ? anim.get("animation_length").getAsFloat() : 1.0F;
         Map<String, List<Emotes.Frame>> tracks = new LinkedHashMap<>();
         JsonObject bones = anim.getAsJsonObject("bones");
         for (Map.Entry<String, JsonElement> bone : bones.entrySet()) {
            JsonObject b = bone.getValue().getAsJsonObject();
            String name = bone.getKey().toLowerCase(java.util.Locale.ROOT);
            if (b.has("rotation")) {
               channel(tracks, name, b.get("rotation"), false, loop, length);
            }

            if (b.has("position")) {
               channel(tracks, name, b.get("position"), true, loop, length);
            }
         }

         return new Clip(tracks, loop, length);
      }
   }

   /** Our part names for a bone channel: 3-value parts, single values, or the root's three. */
   private static String[] targets(String bone, boolean position) {
      if (bone.equals("root")) {
         return position ? new String[]{"px", "py", "pz"} : new String[]{"rx", "ry", "rz"};
      }

      if (position) {
         return null;
      }

      return switch (bone) {
         case "head" -> new String[]{"head"};
         case "body" -> new String[]{"body"};
         case "right_arm" -> new String[]{"ra"};
         case "left_arm" -> new String[]{"la"};
         case "right_leg" -> new String[]{"rl"};
         case "left_leg" -> new String[]{"ll"};
         case "right_forearm" -> new String[]{"rab"};
         case "left_forearm" -> new String[]{"lab"};
         case "right_shin" -> new String[]{"rlb"};
         case "left_shin" -> new String[]{"llb"};
         case "waist" -> new String[]{"bb"};
         default -> null;
      };
   }

   private static void channel(Map<String, List<Emotes.Frame>> tracks, String bone, JsonElement data, boolean position, boolean loop, float length) {
      String[] names = targets(bone, position);
      if (names == null) {
         return;
      }

      // time -> [x, y, z] (Blockbench units), easing into it
      List<float[]> keys = new ArrayList<>();
      List<String> eases = new ArrayList<>();
      if (data.isJsonArray()) {
         keys.add(prepend(0.0F, vec(data)));
         eases.add(null);
      } else {
         for (Map.Entry<String, JsonElement> k : data.getAsJsonObject().entrySet()) {
            float time = Float.parseFloat(k.getKey());
            JsonElement v = k.getValue();
            String ease = null;
            if (v.isJsonObject()) {
               JsonObject o = v.getAsJsonObject();
               if (o.has("easing")) {
                  ease = o.get("easing").getAsString();
               } else if (o.has("lerp_mode")) {
                  String mode = o.get("lerp_mode").getAsString();
                  ease = mode.equals("catmullrom") ? null : mode;
               }

               v = o.has("post") ? o.get("post") : o.get("pre");
               if (v != null && v.isJsonObject() && v.getAsJsonObject().has("vector")) {
                  v = v.getAsJsonObject().get("vector");
               }
            }

            keys.add(prepend(time, vec(v)));
            eases.add(ease);
         }
      }

      // sorted by time, covering 0..length so all parts loop in step
      Integer[] order = new Integer[keys.size()];
      for (int i = 0; i < order.length; i++) {
         order[i] = i;
      }

      java.util.Arrays.sort(order, (a, b) -> Float.compare(keys.get(a)[0], keys.get(b)[0]));
      List<float[]> sk = new ArrayList<>();
      List<String> se = new ArrayList<>();
      for (int i : order) {
         sk.add(keys.get(i));
         se.add(eases.get(i));
      }

      if (sk.get(0)[0] > 0.0F) {
         sk.add(0, prepend(0.0F, java.util.Arrays.copyOfRange(sk.get(0), 1, 4)));
         se.add(0, null);
      }

      float[] lastKey = sk.get(sk.size() - 1);
      if (lastKey[0] < length) {
         float[] fill = loop ? sk.get(0) : lastKey;
         sk.add(prepend(length, java.util.Arrays.copyOfRange(fill, 1, 4)));
         se.add(null);
      }

      if (names.length == 1) {
         // one part with x/y/z rotation, or one bend angle (its x)
         List<float[]> conv = new ArrayList<>();
         boolean single = names[0].length() == 3 || names[0].equals("bb");
         for (float[] k : sk) {
            float x = -rad(k[1]);
            conv.add(single ? new float[]{k[0], x} : new float[]{k[0], x, -rad(k[2]), rad(k[3])});
         }

         tracks.put(names[0], track(names[0], conv, se));
      } else {
         // the root: three single tracks
         for (int axis = 0; axis < 3; axis++) {
            List<float[]> conv = new ArrayList<>();
            for (float[] k : sk) {
               float v = k[1 + axis];
               float value = position ? (axis == 2 ? v : -v) : (axis == 2 ? rad(v) : -rad(v));
               conv.add(new float[]{k[0], value});
            }

            tracks.put(names[axis], track(names[axis], conv, se));
         }
      }
   }

   /** Keyframes for one part (built here, so loading never needs Emotes' static data). */
   private static List<Emotes.Frame> track(String name, List<float[]> keys, List<String> eases) {
      boolean single = keys.get(0).length == 2;
      List<Emotes.Frame> out = new ArrayList<>();
      for (int i = 0; i < keys.size(); i++) {
         float[] k = keys.get(i);
         out.add(new Emotes.Frame(k[0], Map.of(name, single ? new float[]{k[1]} : new float[]{k[1], k[2], k[3]}), eases.get(i)));
      }

      return out;
   }

   private static float rad(float deg) {
      return (float)Math.toRadians(deg);
   }

   private static float[] vec(JsonElement v) {
      float[] out = new float[3];
      if (v == null) {
         return out;
      }

      if (v.isJsonArray()) {
         JsonArray a = v.getAsJsonArray();
         for (int i = 0; i < 3 && i < a.size(); i++) {
            out[i] = a.get(i).isJsonPrimitive() && a.get(i).getAsJsonPrimitive().isNumber() ? a.get(i).getAsFloat() : 0.0F;
         }
      } else if (v.isJsonPrimitive() && v.getAsJsonPrimitive().isNumber()) {
         out[0] = out[1] = out[2] = v.getAsFloat();
      }

      return out;
   }

   private static float[] prepend(float t, float[] v) {
      return new float[]{t, v[0], v[1], v[2]};
   }
}
