package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * Skin overlays: the player model drawn a second time with a moving effect over the skin, like a
 * charged creeper (energy swirl with any texture and colour) or an enchanted item (glint).
 * data: {"type": "swirl"|"glint", "texture": "minecraft:textures/entity/creeper/creeper_armor.png",
 * "color": "rrggbb", "speed": 0.01}
 */
public class OverlayFeature extends RenderLayer<AvatarRenderState, PlayerModel> {
   private final PlayerModel wide;
   private final PlayerModel slim;

   public OverlayFeature(RenderLayerParent<AvatarRenderState, PlayerModel> ctx, net.minecraft.client.renderer.entity.EntityRendererProvider.Context models) {
      super(ctx);
      this.wide = new BaseLayer(shell(false), false);
      this.slim = new BaseLayer(shell(true), true);
   }

   /**
    * The player model blown up a little past the second skin layer (hat 0.5, jacket 0.25), like the
    * charged creeper's aura: the effect lies over the whole skin instead of under its outer layer
    * (which made it look like holes where that layer has pixels).
    */
   private static net.minecraft.client.model.geom.ModelPart shell(boolean slim) {
      return shell(slim, 0.6F);
   }

   private static net.minecraft.client.model.geom.ModelPart shell(boolean slim, float grow) {
      return net.minecraft.client.model.geom.builders.LayerDefinition.create(PlayerModel.createMesh(new net.minecraft.client.model.geom.builders.CubeDeformation(grow), slim), 64, 64).bakeRoot();
   }

   /** Only the inflated base boxes: the outer-layer boxes would double the effect. */
   private static final class BaseLayer extends PlayerModel {
      BaseLayer(net.minecraft.client.model.geom.ModelPart root, boolean slim) {
         super(root, slim);
      }

      @Override
      public void setupAnim(AvatarRenderState state) {
         super.setupAnim(state);
         this.hat.visible = false;
         this.jacket.visible = false;
         this.leftSleeve.visible = false;
         this.rightSleeve.visible = false;
         this.leftPants.visible = false;
         this.rightPants.visible = false;
      }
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

      Cosmetics.Cosmetic c = Cosmetics.wornFor(state, owner, "overlay");
      if (c == null) {
         return;
      }

      RenderType rt = renderType(c, owner, state.ageInTicks);
      PlayerModel model = state.skin.model() == net.minecraft.world.entity.player.PlayerModelType.SLIM ? this.slim : this.wide;
      queue.order(1).submitModel(model, state, matrices, rt, light, OverlayTexture.NO_OVERLAY, color(c, owner), null, state.outlineColor, null);
   }

   /**
    * The moving texture: "glint" uses the enchantment glint picture (so its speed and strength can be
    * set), "swirl" any texture. Speed and opacity come from the wearer's settings.
    */
   private static RenderType renderType(Cosmetics.Cosmetic c, java.util.UUID owner, float ticks) {
      var d = c.data();
      String type = d.has("type") ? d.get("type").getAsString() : "swirl";
      String tex = type.equals("glint") ? "minecraft:textures/misc/enchanted_glint_armor.png"
         : d.has("texture") ? d.get("texture").getAsString() : "minecraft:textures/entity/creeper/creeper_armor.png";
      float speed = (d.has("speed") ? d.get("speed").getAsFloat() : type.equals("glint") ? 0.004F : 0.01F) * Extras.overlaySpeedOf(owner);
      float t = ticks * speed;
      return RenderTypes.energySwirl(Identifier.parse(tex), t % 1.0F, t * 0.7F % 1.0F);
   }

   /**
    * Tint × opacity. The effect is drawn additively (it only ever adds light, black adds nothing), so
    * a lower opacity is a darker colour; the skin underneath always stays visible.
    */
   private static int color(Cosmetics.Cosmetic c, java.util.UUID owner) {
      var d = c.data();
      int rgb = 0xFFFFFF;
      try {
         if (d.has("color")) {
            rgb = Integer.parseInt(d.get("color").getAsString().replace("#", ""), 16);
         }
      } catch (NumberFormatException ignored) {
      }

      int tint = Extras.tintOf(owner, "overlay");
      if (tint >= 0) {
         rgb = tint;
      }

      float o = Extras.overlayOpacityOf(owner) / 100.0F;
      int r = (int)((rgb >> 16 & 255) * o);
      int g = (int)((rgb >> 8 & 255) * o);
      int b = (int)((rgb & 255) * o);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   private static net.minecraft.client.model.geom.ModelPart handWide;
   private static net.minecraft.client.model.geom.ModelPart handSlim;

   /**
    * First person: the same effect over your own arm, on a slightly bigger copy of the arm and drawn
    * after it. On the arm itself the two fought over the same surface, which punched see-through
    * holes into the hand.
    */
   public static void hand(PoseStack matrices, SubmitNodeCollector queue, int light, net.minecraft.client.model.geom.ModelPart arm) {
      net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
      java.util.UUID me = mc.getUser().getProfileId();
      Cosmetics.Cosmetic c = me == null ? null : Cosmetics.worn(me, "overlay");
      if (c == null) {
         return;
      }

      boolean slim = mc.player != null && mc.player.getSkin().model() == net.minecraft.world.entity.player.PlayerModelType.SLIM;
      if (handWide == null) {
         // Close to the camera a thin shell is enough (0.6 looked like a glass box around the hand).
         handWide = shell(false, 0.2F);
         handSlim = shell(true, 0.2F);
      }

      // The arm we were given is the player model's right arm (x < 0) or left arm.
      String side = arm.x < 0.0F ? "right" : "left";
      net.minecraft.client.model.geom.ModelPart shellArm = (slim ? handSlim : handWide).getChild(side + "_arm");
      shellArm.loadPose(arm.storePose());
      if (shellArm.hasChild(side + "_sleeve")) {
         shellArm.getChild(side + "_sleeve").visible = false;
      }

      float ticks = (System.currentTimeMillis() % 10_000_000L) / 50.0F;
      // Half as strong as on the body: right in front of you it would wash the hand out white.
      int col = color(c, me);
      col = 0xFF000000 | (col >> 16 & 255) / 2 << 16 | (col >> 8 & 255) / 2 << 8 | (col & 255) / 2;
      queue.order(1).submitModelPart(shellArm, matrices, renderType(c, me, ticks), light, OverlayTexture.NO_OVERLAY, null, col, null);
   }
}
