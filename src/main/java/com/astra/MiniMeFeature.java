package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * "Mini Me": a small copy of a player sitting on your shoulder, on your head or floating next to
 * you. It wears your own skin, or the skin of any Minecraft name you type in (Cosmetics → Mini Me).
 * data: {"spot": "shoulder"|"head"|"float"|"hand"|"pocket"|..., "scale": 0.36}
 */
public class MiniMeFeature extends RenderLayer<AvatarRenderState, PlayerModel> {
   /**
    * Wardrobe cards draw their stand-in with a see-through skin (only the cosmetic shows): the skin it had before,
    * for the Mini Me and the player-head pet, which wear your skin.
    */
   public static final java.util.Map<AvatarRenderState, net.minecraft.world.entity.player.PlayerSkin> CARD_SKIN =
      java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

   private static net.minecraft.world.entity.player.PlayerSkin skinOf(AvatarRenderState state) {
      net.minecraft.world.entity.player.PlayerSkin s = CARD_SKIN.get(state);
      return s != null ? s : state.skin;
   }

   private static final Map<String, Object> SKINS = new ConcurrentHashMap<>();
   private static final Object LOADING = new Object();
   private static final Object MISSING = new Object();
   private final PlayerModel wide;
   private final PlayerModel slim;
   private final AvatarRenderState mini = new AvatarRenderState();

   public MiniMeFeature(RenderLayerParent<AvatarRenderState, PlayerModel> ctx, EntityRendererProvider.Context models) {
      super(ctx);
      this.wide = new PlayerModel(models.bakeLayer(ModelLayers.PLAYER), false);
      this.slim = new PlayerModel(models.bakeLayer(ModelLayers.PLAYER_SLIM), true);
   }

   @Override
   public void submit(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, float yaw, float pitch) {
      if (com.astra.PerfLimits.farCosmetic(state)) {
         return;
      }

      java.util.UUID owner = com.astra.AstraRenderState.owner(state);
      if (owner == null || state.isInvisible) {
         return;
      }

      // Pets have their own slot, so a pet and a Mini Me can be worn together.
      Cosmetics.Cosmetic pet = Cosmetics.wornFor(state, owner, "pet");
      Cosmetics.Cosmetic c = Cosmetics.wornFor(state, owner, "mini");
      if (pet == null && c != null && Companions.has(c)) {
         pet = c; // picked before pets had their own slot
         c = null;
      }

      if (pet != null && Companions.has(pet)) {
         matrices.pushPose();
         this.getParentModel().body.translateAndRotate(matrices);
         String petModel = pet.data().get("model").getAsString();
         // Floating pets (UFO, drone, orb, planet, head) lag behind and bob with your movement.
         // (not on a Wardrobe card: there it stays in its place)
         if (Cosmetics.standInFor(owner) == null) {
            CosmeticPhysics.drift(matrices, CosmeticPhysics.of(owner), 1.4F);
         }
         Identifier headSkin = null;
         if (petModel.equals("head")) {
            String name = Extras.petHeadOf(owner);
            Object sk = name.isEmpty() ? null : skin(name);
            headSkin = sk instanceof Skin s2 ? s2.tex : skinOf(state).body().texturePath();
         }

         Companions.onCard = Cosmetics.standInFor(owner) != null;
         Companions.draw(petModel, matrices, queue, SongPanel.white(), light, (System.nanoTime() % 1_000_000_000_000L) / 1.0E9, owner.hashCode(),
            Extras.petSpeedOf(owner), Extras.petSizeOf(owner), headSkin, Extras.tintOf(owner, "pet"));
         Companions.onCard = false;
         matrices.popPose();
      }

      if (c == null || Companions.has(c)) {
         return;
      }

      String skinName = Extras.miniSkinOf(owner);
      Identifier tex = null;
      boolean slimArms = skinOf(state).model() == net.minecraft.world.entity.player.PlayerModelType.SLIM;
      if (!skinName.isEmpty()) {
         Object s = skin(skinName);
         if (s instanceof Skin sk) {
            tex = sk.tex;
            slimArms = sk.slim;
         }
      }

      if (tex == null) {
         tex = skinOf(state).body().texturePath();
      }

      String spot = c.data().has("spot") ? c.data().get("spot").getAsString() : "shoulder";
      // Don't sit where something else you wear already is: move to a free spot.
      boolean hat = Cosmetics.wornFor(state, owner, "hat") != null;
      boolean backWear = Cosmetics.wornFor(state, owner, "back") != null || Cosmetics.wornFor(state, owner, "wings") != null
         || Cosmetics.wornFor(state, owner, "cape") != null || Cosmetics.wornFor(state, owner, "costume") != null;
      boolean waist = Cosmetics.wornFor(state, owner, "waist") != null;
      switch (spot) {
         case "head" -> {
            if (hat) {
               spot = "hover";
            }
         }
         case "back" -> {
            if (backWear) {
               spot = "shoulder_r";
            }
         }
         case "belt" -> {
            if (waist) {
               spot = "necklace";
            }
         }
         case "hip" -> {
            if (waist) {
               spot = "shoulder_r";
            }
         }
         default -> {
         }
      }

      float scale = c.data().has("scale") ? c.data().get("scale").getAsFloat() : 0.36F;
      float t = state.ageInTicks;
      // The mini figure's own little pose.
      this.mini.ageInTicks = t;
      boolean hanging = spot.equals("necklace") || spot.equals("belt");
      boolean pocketed = spot.equals("pocket");
      this.mini.isPassenger = !(spot.equals("float") || spot.equals("orbit") || spot.equals("hover") || spot.equals("walk") || hanging || pocketed);
      // Realistic life: it walks when you walk (the Buddy), looks where you look (a bit less, with a slight
      // delay from the spring), ducks when you sneak, and swings its arms when you do.
      boolean walking = spot.equals("walk");
      this.mini.walkAnimationPos = state.walkAnimationPos;
      this.mini.walkAnimationSpeed = walking ? state.walkAnimationSpeed : 0.0F;
      this.mini.yRot = state.yRot * 0.7F;
      this.mini.xRot = state.xRot * 0.7F;
      this.mini.isCrouching = state.isCrouching && !hanging;
      this.mini.attackTime = state.attackTime;
      this.mini.skin = skinOf(state);
      this.mini.showHat = true;
      this.mini.showJacket = true;
      this.mini.showLeftPants = true;
      this.mini.showRightPants = true;
      this.mini.showLeftSleeve = true;
      this.mini.showRightSleeve = true;
      CosmeticPhysics.Motion motion = CosmeticPhysics.of(owner);
      matrices.pushPose();
      // Every spot is the point the figure sits on; it's hung from there, so it rides along with the
      // body part (arm swings, head turns) instead of sinking into you, and leans on a spring.
      switch (spot) {
         case "head" -> {
            this.getParentModel().head.translateAndRotate(matrices);
            matrices.translate(0.0, -0.5, 0.0);
         }
         case "float" -> {
            this.getParentModel().body.translateAndRotate(matrices);
            matrices.translate(0.75, -0.1 + Math.sin(t * 0.08) * 0.06, 0.2);
            // A floating buddy lags behind you (starts late, overshoots when you stop, bobs when you jump).
            CosmeticPhysics.drift(matrices, motion, 1.3F);
            matrices.mulPose(new org.joml.Quaternionf().rotateY((float)Math.sin(t * 0.03) * 0.4F));
         }
         case "necklace" -> {
            // Hangs from a gold chain round your neck, in front of the chest, swinging a little.
            this.getParentModel().body.translateAndRotate(matrices);
            chain(matrices, queue, light, new org.joml.Vector3f(-0.17F, 0.0F, -0.13F), new org.joml.Vector3f(0.0F, 0.26F, -0.19F), new org.joml.Vector3f(0.17F, 0.0F, -0.13F));
            matrices.translate(0.0, 0.26, -0.19);
         }
         case "belt" -> {
            // Dangles from your belt on a short chain, at the hip.
            this.getParentModel().body.translateAndRotate(matrices);
            chain(matrices, queue, light, new org.joml.Vector3f(0.2F, 0.62F, -0.13F), new org.joml.Vector3f(0.27F, 0.74F, -0.16F), null);
            matrices.translate(0.27, 0.74, -0.16);
         }
         case "back" -> {
            // Piggyback: sits on your upper back, looking over your shoulder.
            this.getParentModel().body.translateAndRotate(matrices);
            matrices.translate(0.0, 0.18, 0.2);
         }
         case "orbit" -> {
            // Flies round you at chest height, facing where it flies.
            this.getParentModel().body.translateAndRotate(matrices);
            double a = t * 0.05;
            // A wider circle when wings, a back item or a cape are worn, so it doesn't fly through them.
            double r = backWear ? 1.15 : 0.8;
            matrices.translate(Math.cos(a) * r, 0.1 + Math.sin(t * 0.11) * 0.08, Math.sin(a) * r);
            CosmeticPhysics.drift(matrices, motion, 1.3F);
            matrices.mulPose(new org.joml.Quaternionf().rotateY((float)(-a)).rotateZ(0.15F));
         }
         case "shoulder_r" -> {
            // The other shoulder (right arm).
            this.getParentModel().rightArm.translateAndRotate(matrices);
            matrices.translate(-0.0625, -0.125, 0.0);
         }
         case "hover" -> {
            // Floats above your head (above the hat too), bobbing and lagging a little.
            this.getParentModel().head.translateAndRotate(matrices);
            matrices.translate(0.0, -0.85 - (hat ? 0.2 : 0.0) + Math.sin(t * 0.09) * 0.05, 0.0);
            CosmeticPhysics.drift(matrices, motion, 0.8F);
         }
         case "walk" -> {
            // Walks beside you on the ground (left side), lagging behind when you speed up.
            this.getParentModel().body.translateAndRotate(matrices);
            matrices.translate(0.7, 1.5 - 0.75 * scale, 0.05);
            CosmeticPhysics.drift(matrices, motion, 0.9F);
            matrices.mulPose(new org.joml.Quaternionf().rotateY(0.3F));
         }
         case "hip" -> {
            // Sits on your right hip.
            this.getParentModel().body.translateAndRotate(matrices);
            matrices.translate(-0.6, 0.85, 0.0);
         }
         case "pocket" -> {
            // Peeks out of a little chest pocket (left side), so only the upper half shows.
            this.getParentModel().body.translateAndRotate(matrices);
            pocket(matrices, queue, light);
            matrices.translate(0.13, 0.30 + Math.sin(t * 0.05) * 0.008, -0.17);
         }
         case "hand" -> {
            this.getParentModel().leftArm.translateAndRotate(matrices);
            matrices.translate(0.0625, 0.62, -0.05);
         }
         default -> {
            // On top of the left arm (moves with it while walking or hitting).
            this.getParentModel().leftArm.translateAndRotate(matrices);
            matrices.translate(0.0625, -0.125, 0.0);
         }
      }

      // Hanging figures swing like a pendulum; sitting ones lean the other way (the head lags, the seat doesn't).
      float lean = hanging ? 1.0F : -1.0F;
      matrices.mulPose(new org.joml.Quaternionf().rotateX(motion.pitch * 0.9F * lean).rotateZ(motion.roll * 0.9F * lean));
      // Hanging figures hang by the top of their head; the others sit on their hips.
      matrices.translate(0.0, hanging ? 0.5 * scale : -0.75 * scale, 0.0);
      matrices.scale(scale, scale, scale);
      PlayerModel model = slimArms ? this.slim : this.wide;
      queue.order(0).submitModel(model, this.mini, matrices, RenderTypes.entityTranslucent(tex), light, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor, null);
      matrices.popPose();
   }

   /** The pocket the pocket player sits in: a small pouch on the chest, drawn in front of the figure's legs. */
   private static void pocket(PoseStack matrices, SubmitNodeCollector queue, int light) {
      queue.submitCustomGeometry(matrices, RenderTypes.entityTranslucent(SongPanel.white()), (entry, vc) -> {
         org.joml.Matrix4f m = entry.pose();
         org.joml.Quaternionf id = new org.joml.Quaternionf();
         Companions.box(m, entry, vc, id, 0.03F, 0.28F, -0.215F, 0.23F, 0.48F, -0.14F, 0xFF5B3A26, light);
         Companions.box(m, entry, vc, id, 0.03F, 0.275F, -0.222F, 0.23F, 0.295F, -0.14F, 0xFF7A5236, light);
         Companions.box(m, entry, vc, id, 0.12F, 0.30F, -0.226F, 0.14F, 0.32F, -0.218F, 0xFFE0B24A, light);
      });
   }

   /** A gold chain from a through b (and on to c), made of small links. */
   private static void chain(PoseStack matrices, SubmitNodeCollector queue, int light, org.joml.Vector3f a, org.joml.Vector3f b, org.joml.Vector3f c) {
      queue.submitCustomGeometry(matrices, RenderTypes.entityTranslucent(SongPanel.white()), (entry, vc) -> {
         org.joml.Matrix4f m = entry.pose();
         links(m, entry, vc, a, b, light);
         if (c != null) {
            links(m, entry, vc, b, c, light);
         }
      });
   }

   private static void links(org.joml.Matrix4f m, PoseStack.Pose e, com.mojang.blaze3d.vertex.VertexConsumer vc, org.joml.Vector3f a, org.joml.Vector3f b, int light) {
      int n = Math.max(3, (int)(a.distance(b) / 0.03F));
      for (int i = 0; i <= n; i++) {
         float k = i / (float)n;
         // A little sag in the middle, like a real chain.
         org.joml.Vector3f p = new org.joml.Vector3f(a).lerp(b, k).add(0, (float)Math.sin(k * Math.PI) * 0.03F, 0);
         org.joml.Quaternionf q = new org.joml.Quaternionf().rotateZ(i % 2 == 0 ? 0.0F : 1.5708F);
         Companions.box(new org.joml.Matrix4f(m).translate(p), e, vc, q, -0.011F, -0.006F, -0.004F, 0.011F, 0.006F, 0.004F, i % 2 == 0 ? 0xFFF2C230 : 0xFFD9A21E, light);
      }
   }

   private record Skin(Identifier tex, boolean slim) {
   }

   /** The skin texture of a Minecraft name, or null while it loads / if there is none. */
   public static Identifier skinTexture(String name) {
      return skin(name) instanceof Skin sk ? sk.tex() : null;
   }

   /** Whether that player's skin has slim (3 pixel) arms. */
   public static boolean skinSlim(String name) {
      return skin(name) instanceof Skin sk && sk.slim();
   }

   /** The skin of a Minecraft name: fetched once from Mojang, then kept. */
   static Object skin(String name) {
      String key = name.toLowerCase();
      Object have = SKINS.get(key);
      if (have != null) {
         return have;
      }

      SKINS.put(key, LOADING);
      Thread th = new Thread(() -> {
         try {
            String prof = Stats.HTTP.send(HttpRequest.newBuilder(URI.create("https://api.mojang.com/users/profiles/minecraft/" + key)).timeout(Duration.ofSeconds(8L)).build(), BodyHandlers.ofString()).body();
            String id = JsonParser.parseString(prof).getAsJsonObject().get("id").getAsString();
            String session = Stats.HTTP.send(HttpRequest.newBuilder(URI.create("https://sessionserver.mojang.com/session/minecraft/profile/" + id)).timeout(Duration.ofSeconds(8L)).build(), BodyHandlers.ofString()).body();
            String b64 = JsonParser.parseString(session).getAsJsonObject().getAsJsonArray("properties").get(0).getAsJsonObject().get("value").getAsString();
            JsonObject skin = JsonParser.parseString(new String(Base64.getDecoder().decode(b64), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("textures").getAsJsonObject("SKIN");
            String url = skin.get("url").getAsString().replace("http://", "https://");
            boolean slim = skin.has("metadata") && "slim".equals(skin.getAsJsonObject("metadata").get("model").getAsString());
            byte[] png = Stats.HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8L)).build(), BodyHandlers.ofByteArray()).body();
            Minecraft.getInstance().execute(() -> {
               try {
                  NativeImage img = NativeImage.read(png);
                  if (img.getHeight() == 32) {
                     img = legacy(img);
                  }

                  Identifier tex = Identifier.fromNamespaceAndPath("astra", "mini/" + key.replaceAll("[^a-z0-9_]", "_"));
                  Minecraft.getInstance().getTextureManager().register(tex, com.astra.compat.Gui.dynamicTexture("mini me " + key, img));
                  SKINS.put(key, new Skin(tex, slim));
               } catch (Exception e) {
                  SKINS.put(key, MISSING);
               }
            });
         } catch (Exception e) {
            AstraClient.LOGGER.info("No skin for mini figure {}: {}", key, e.toString());
            SKINS.put(key, MISSING);
         }
      }, "Astra mini skin");
      th.setDaemon(true);
      th.start();
      return LOADING;
   }

   /** Old 64x32 skins: copy arm and leg onto the left side like vanilla does. */
   static NativeImage legacy(NativeImage src) {
      NativeImage out = new NativeImage(64, 64, true);
      for (int y = 0; y < 32; y++) {
         for (int x = 0; x < 64; x++) {
            com.astra.compat.Gui.setPx(out, x, y, com.astra.compat.Gui.px(src, x, y));
         }
      }

      for (int y = 16; y < 32; y++) {
         for (int x = 0; x < 16; x++) {
            com.astra.compat.Gui.setPx(out, x + 16, y + 32, com.astra.compat.Gui.px(src, x, y));
         }

         for (int x = 40; x < 56; x++) {
            com.astra.compat.Gui.setPx(out, x - 8, y + 32, com.astra.compat.Gui.px(src, x, y));
         }
      }

      src.close();
      return out;
   }
}
