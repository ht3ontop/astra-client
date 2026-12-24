package com.astra.studio.cosmetic;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.perf.FpsSaver;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Util;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.UUIDUtil;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import com.mojang.math.Axis;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.client.renderer.PlayerSkinRenderCache.RenderInfo;

public final class PocketPlayer {
   public static final List<String> POSES = List.of("hand", "head", "arm", "shoulder");
   public static final float MIN_SIZE = 0.2F;
   public static final float MAX_SIZE = 0.5F;
   public static final String PREVIEW_ID = "#pocket";
   private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
   private static final boolean TEST = System.getProperty("astrax.devshot") != null;
   private static final PlayerModel[][] MODELS = new PlayerModel[2][2];
   private static String lookupName = "";
   private static CompletableFuture<Optional<RenderInfo>> lookup;
   private static String waitingName = "";
   private static long waitingSince;
   private static final Map<UUID, PlayerModel[]> OTHERS = new HashMap<>();
   private static final Map<String, CompletableFuture<Optional<RenderInfo>>> SKINS = new HashMap<>();
   private static long nextLookup;

   private PocketPlayer() {
   }

   public static PocketPlayer.Look share() {
      ModConfig c = ModConfig.get();
      return c.pocketOn && c.cosmeticsOn ? new PocketPlayer.Look(name(), pose(), c.pocketLeft, size()) : null;
   }

   public static void clearRemote() {
      OTHERS.clear();
      SKINS.clear();
   }

   private static PlayerSkin skinOf(String name, PlayerSkin wearer) {
      Minecraft mc = Minecraft.getInstance();
      if (name.isEmpty()) {
         return wearer != null ? wearer : DefaultPlayerSkin.getDefaultSkin();
      } else if (name.equalsIgnoreCase(mc.getUser().getName())) {
         return own();
      } else {
         PlayerSkin fallback = DefaultPlayerSkin.get(UUIDUtil.createOfflinePlayerUUID(name));
         if (TEST) {
            return fallback;
         } else {
            String key = name.toLowerCase(Locale.ROOT);
            CompletableFuture<Optional<RenderInfo>> found = SKINS.get(key);
            if (found == null) {
               long now = Util.getMillis();
               if (now < nextLookup || SKINS.size() >= 100) {
                  return fallback;
               }

               nextLookup = now + 1000L;

               try {
                  found = mc.playerSkinRenderCache().lookup(ResolvableProfile.createUnresolved(name));
               } catch (Throwable var9) {
                  found = CompletableFuture.completedFuture(Optional.empty());
               }

               SKINS.put(key, found);
            }

            return found.isDone() && !found.isCompletedExceptionally()
               ? found.getNow(Optional.empty()).<PlayerSkin>map(RenderInfo::playerSkin).orElse(fallback)
               : fallback;
         }
      }
   }

   public static void submitOther(PoseStack matrices, SubmitNodeCollector collector, int light, AvatarRenderState state, PlayerModel host, UUID id, PocketPlayer.Look look) {
      if (look != null && !FpsSaver.off("cosmetics")) {
         PlayerSkin skin = skinOf(look.name(), state.skin);
         boolean slim = skin.model() == PlayerModelType.SLIM;
         PlayerModel[] models = OTHERS.computeIfAbsent(id, k -> new PlayerModel[2]);
         int i = slim ? 1 : 0;
         if (models[i] == null) {
            models[i] = bake(slim);
         }

         submit(matrices, collector, light, state, host, models[i], skin, look);
      }
   }

   private static PlayerModel bake(boolean slim) {
      return new PlayerModel(Minecraft.getInstance().getEntityModels().bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim);
   }

   public static boolean active() {
      ModConfig c = ModConfig.get();
      return c.pocketOn && c.cosmeticsOn && !FpsSaver.off("cosmetics");
   }

   public static String pose() {
      String p = ModConfig.get().pocketPose;
      return POSES.contains(p) ? p : "shoulder";
   }

   public static float size() {
      return Math.max(0.2F, Math.min(0.5F, ModConfig.get().pocketSize));
   }

   static PlayerModel model(boolean slim, boolean preview) {
      int a = preview ? 1 : 0;
      int b = slim ? 1 : 0;
      if (MODELS[a][b] == null) {
         MODELS[a][b] = bake(slim);
      }

      return MODELS[a][b];
   }

   private static String name() {
      String n = ModConfig.get().pocketName;
      return n == null ? "" : n.trim();
   }

   private static PlayerSkin own() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null ? mc.player.getSkin() : DefaultPlayerSkin.getDefaultSkin();
   }

   public static PlayerSkin skin() {
      String name = name();
      if (!name.isEmpty() && NAME.matcher(name).matches()) {
         Minecraft mc = Minecraft.getInstance();
         if (name.equalsIgnoreCase(mc.getUser().getName())) {
            return own();
         } else {
            PlayerSkin fallback = DefaultPlayerSkin.get(UUIDUtil.createOfflinePlayerUUID(name));
            if (TEST) {
               return fallback;
            } else if (!name.equalsIgnoreCase(lookupName)) {
               long now = Util.getMillis();
               if (!name.equalsIgnoreCase(waitingName)) {
                  waitingName = name;
                  waitingSince = now;
               } else if (now - waitingSince > 800L) {
                  lookupName = name;

                  try {
                     lookup = mc.playerSkinRenderCache().lookup(ResolvableProfile.createUnresolved(name));
                  } catch (Throwable var6) {
                     lookup = CompletableFuture.completedFuture(Optional.empty());
                  }
               }

               return fallback;
            } else {
               if (lookup != null && lookup.isDone() && !lookup.isCompletedExceptionally()) {
                  Optional<RenderInfo> info = lookup.getNow(Optional.empty());
                  if (info.isPresent()) {
                     return info.get().playerSkin();
                  }
               }

               return fallback;
            }
         }
      } else {
         return own();
      }
   }

   public static int status() {
      String name = name();
      if (name.isEmpty()) {
         return 0;
      } else if (!NAME.matcher(name).matches()) {
         return 4;
      } else if (name.equalsIgnoreCase(Minecraft.getInstance().getUser().getName())) {
         return 0;
      } else if (TEST) {
         return 3;
      } else if (!name.equalsIgnoreCase(lookupName) || lookup == null || !lookup.isDone()) {
         return 1;
      } else if (lookup.isCompletedExceptionally()) {
         return 3;
      } else {
         return lookup.getNow(Optional.empty()).isPresent() ? 2 : 3;
      }
   }

   public static void submit(PoseStack matrices, SubmitNodeCollector collector, int light, AvatarRenderState state, PlayerModel host) {
      if (active()) {
         PlayerSkin skin = skin();
         submit(
            matrices,
            collector,
            light,
            state,
            host,
            model(skin.model() == PlayerModelType.SLIM, false),
            skin,
            new PocketPlayer.Look(name(), pose(), ModConfig.get().pocketLeft, size())
         );
      }
   }

   private static void submit(
      PoseStack matrices, SubmitNodeCollector collector, int light, AvatarRenderState state, PlayerModel host, PlayerModel mini, PlayerSkin skin, PocketPlayer.Look look
   ) {
      boolean hostSlim = state.skin != null && state.skin.model() == PlayerModelType.SLIM;
      boolean left = look.left();
      String pose = look.pose();
      matrices.pushPose();
      host.root().translateAndRotate(matrices);
      place(
         matrices,
         host,
         hostSlim,
         pose,
         left,
         look.size(),
         !state.headEquipment.isEmpty(),
         !state.chestEquipment.isEmpty(),
         state.ageInTicks,
         state.walkAnimationPos,
         Math.min(1.0F, state.walkAnimationSpeed)
      );
      animate(mini, pose, left, state.ageInTicks);
      collector.submitModelPart(mini.root(), matrices, Compat.entityCutoutNoCull(skin.body().texturePath()), light, OverlayTexture.NO_OVERLAY, null);
      matrices.popPose();
   }

   public static void preview(PoseStack matrices, PlayerModel host, boolean hostSlim, float ageTicks, BiConsumer<ModelPart, RenderType> draw) {
      PlayerSkin skin = skin();
      PlayerModel mini = model(skin.model() == PlayerModelType.SLIM, true);
      boolean left = ModConfig.get().pocketLeft;
      String pose = pose();
      matrices.pushPose();
      place(matrices, host, hostSlim, pose, left, size(), false, false, ageTicks, 0.0F, 0.0F);
      animate(mini, pose, left, ageTicks);
      draw.accept(mini.root(), Compat.entityCutoutNoCull(skin.body().texturePath()));
      matrices.popPose();
   }

   static void place(
      PoseStack m, PlayerModel host, boolean hostSlim, String pose, boolean left, float s, boolean helmet, boolean chest, float age, float walkPos, float walk
   ) {
      float side = left ? 1.0F : -1.0F;
      switch (pose) {
         case "hand": {
            ModelPart arm = left ? host.leftArm : host.rightArm;
            arm.translateAndRotate(m);
            m.translate(side * (hostSlim ? 0.5F : 1.0F) / 16.0F, (chest ? 10.8F : 9.8F) / 16.0F, 0.0F);
            m.mulPose(Axis.XP.rotation(-arm.xRot));
            m.mulPose(Axis.YP.rotation(-arm.yRot));
            m.mulPose(Axis.ZP.rotation(-arm.zRot));
            float swingX = (float)Math.sin(walkPos * 0.6662F - 0.9F) * 0.45F * walk + (float)Math.sin(age * 0.07F) * 0.06F;
            float swingZ = (float)Math.sin(age * 0.053F) * 0.05F;
            m.mulPose(Axis.XP.rotation(swingX));
            m.mulPose(Axis.ZP.rotation(swingZ));
            m.translate(0.0F, 8.0F * s / 16.0F, 0.0F);
            break;
         }
         case "head":
            host.head.translateAndRotate(m);
            m.translate(0.0F, (helmet ? -9.05F : -8.02F) / 16.0F, (helmet ? -3.9F : -3.3F) / 16.0F);
            m.translate(0.0F, -12.0F * s / 16.0F, 0.0F);
            break;
         case "arm": {
            ModelPart arm = left ? host.leftArm : host.rightArm;
            arm.translateAndRotate(m);
            float outer = (hostSlim ? 2.0F : 3.0F) + (chest ? 1.0F : 0.0F);
            m.translate(side * (outer + 2.1F * s) / 16.0F, 0.1625F, 0.0F);
            m.mulPose(Axis.YP.rotation(side * (float) Math.PI / 2.0F));
            break;
         }
         default:
            host.body.translateAndRotate(m);
            m.translate(side * (hostSlim ? 5.5F : 6.0F) / 16.0F, (chest ? -1.05F : -0.03F) / 16.0F, -0.0125F);
            m.translate(0.0F, -12.0F * s / 16.0F, 0.0F);
      }

      m.scale(s, s, s);
   }

   static void animate(PlayerModel mini, String pose, boolean left, float t) {
      mini.resetPose();
      switch (pose) {
         case "hand":
            mini.rightArm.xRot = (float) Math.PI;
            mini.leftArm.xRot = (float) Math.PI;
            mini.rightArm.zRot = 0.14F;
            mini.leftArm.zRot = -0.14F;
            float kick = (float)Math.sin(t * 0.16F) * 0.38F;
            mini.rightLeg.xRot = kick;
            mini.leftLeg.xRot = -kick;
            mini.head.xRot = 0.22F + (float)Math.sin(t * 0.05F) * 0.12F;
            mini.head.yRot = (float)Math.sin(t * 0.031F) * 0.55F;
            break;
         case "arm":
            mini.rightArm.xRot = -1.45F;
            mini.leftArm.xRot = -1.45F;
            mini.rightArm.yRot = -0.18F;
            mini.leftArm.yRot = 0.18F;
            float hug = (float)Math.sin(t * 0.09F) * 0.05F;
            mini.rightLeg.xRot = -0.6F + hug;
            mini.leftLeg.xRot = -0.6F - hug;
            mini.rightLeg.yRot = 0.2F;
            mini.leftLeg.yRot = -0.2F;
            mini.head.yRot = (left ? -1.15F : 1.15F) + (float)Math.sin(t * 0.03F) * 0.25F;
            mini.head.xRot = (float)Math.sin(t * 0.047F) * 0.08F;
            break;
         default:
            float sw = (float)Math.sin(t * 0.11F) * 0.2F;
            float legs = pose.equals("head") ? -1.0F : -1.35F;
            mini.rightLeg.xRot = legs + sw;
            mini.leftLeg.xRot = legs - sw;
            mini.rightLeg.yRot = 0.1F;
            mini.leftLeg.yRot = -0.1F;
            mini.rightArm.xRot = -0.35F;
            mini.leftArm.xRot = -0.35F;
            mini.head.yRot = (float)Math.sin(t * 0.027F) * 0.6F;
            mini.head.xRot = (float)Math.sin(t * 0.043F) * 0.1F;
            float cyc = t % 200.0F / 20.0F;
            if (cyc < 2.0F) {
               float k = Math.min(1.0F, Math.min(cyc / 0.3F, (2.0F - cyc) / 0.3F));
               boolean leftArm = left && pose.equals("shoulder");
               ModelPart a = leftArm ? mini.leftArm : mini.rightArm;
               float raise = 2.5F + (float)Math.sin(t * 0.9F) * 0.35F;
               a.xRot = -0.35F * (1.0F - k);
               a.zRot = (leftArm ? -raise : raise) * k;
            }
      }
   }

   public record Look(String name, String pose, boolean left, float size) {
      public Look(String name, String pose, boolean left, float size) {
         if (name == null || !PocketPlayer.NAME.matcher(name).matches()) {
            name = "";
         }

         if (!PocketPlayer.POSES.contains(pose)) {
            pose = "shoulder";
         }

         size = size >= 0.2F && size <= 0.5F ? size : 0.32F;
         this.name = name;
         this.pose = pose;
         this.left = left;
         this.size = size;
      }
   }
}
