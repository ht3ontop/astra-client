package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * Astra's own glow instead of Minecraft's flat outline: players get a soft light shell in your
 * colour (two blown-up copies of their model, added on top like light), end crystals a glowing orb
 * with a turning ring. Style "Outline" keeps the vanilla through-walls outline.
 */
public class GlowFeature extends RenderLayer<AvatarRenderState, PlayerModel> implements Looks.Shells {
   /** Shell models by size (steps of 0.05), baked when first needed. Render thread only. */
   private final PlayerModel[] wide = new PlayerModel[128 * 16];
   private final PlayerModel[] slimShells = new PlayerModel[128 * 16];
   // Set by submit() just before Looks hands back the shells (no lambda, so nothing is allocated per frame).
   private SubmitNodeCollector curQueue;
   private PoseStack curMatrices;
   private AvatarRenderState curState;
   private boolean curSlim;

   /** When the Renders preview last drew your model (GenPreview). */
   public static volatile long previewAt;

   public GlowFeature(RenderLayerParent<AvatarRenderState, PlayerModel> ctx) {
      super(ctx);
   }

   /**
    * The shell for a size, grown around what the player really looks like: armour is thicker than the skin
    * (helmet / chestplate / boots 1.0, leggings 0.5), so each part gets that on top - otherwise a shell smaller
    * than the armour hides inside it on some parts and pokes out on others (the legs).
    */
   private PlayerModel shellModel(boolean slim, float grow, int armour) {
      int k = Math.max(0, Math.min(127, Math.round(grow * 20.0F)));
      PlayerModel[] cache = slim ? this.slimShells : this.wide;
      int at = k * 16 + armour;
      if (at >= cache.length) {
         return this.bake(slim, k / 20.0F, armour);
      }

      PlayerModel m = cache[at];
      if (m == null) {
         m = this.bake(slim, k / 20.0F, armour);
         cache[at] = m;
      }

      return m;
   }

   private PlayerModel bake(boolean slim, float grow, int armour) {
      PlayerModel m = new PlayerModel(shell(slim, grow, armour), slim);
      // Only the body: the second skin layer (pants, jacket, sleeves, hat) would stack another bulky shell on top of each limb.
      m.jacket.visible = false;
      m.leftPants.visible = false;
      m.rightPants.visible = false;
      m.leftSleeve.visible = false;
      m.rightSleeve.visible = false;
      m.hat.visible = false;
      return m;
   }

   /** armour bits: 1 helmet, 2 chestplate, 4 leggings, 8 boots. */
   private static net.minecraft.client.model.geom.ModelPart shell(boolean slim, float grow, int armour) {
      var mesh = PlayerModel.createMesh(new net.minecraft.client.model.geom.builders.CubeDeformation(grow), slim);
      var root = mesh.getRoot();
      float head = grow + ((armour & 1) != 0 ? 1.0F : 0.0F);
      float chest = grow + ((armour & 2) != 0 ? 1.0F : 0.0F);
      float thigh = grow + ((armour & 4) != 0 ? 0.5F : 0.0F);
      float shin = grow + ((armour & 8) != 0 ? 1.0F : (armour & 4) != 0 ? 0.5F : 0.0F);
      root.addOrReplaceChild("head", box(0, 0, -4, -8, -4, 8, 8, 8, head), net.minecraft.client.model.geom.PartPose.offset(0.0F, 0.0F, 0.0F));
      root.addOrReplaceChild("body", box(16, 16, -4, 0, -2, 8, 12, 4, chest), net.minecraft.client.model.geom.PartPose.ZERO);
      int aw = slim ? 3 : 4;
      float ay = slim ? 2.5F : 2.0F;
      // Slim arms and the shins sit on free parts of the look textures (LookTex), so every face has its own edges there.
      root.addOrReplaceChild("right_arm", box(slim ? LookTex.SLIM_RIGHT_U : 40, slim ? LookTex.SLIM_RIGHT_V : 16, slim ? -2 : -3, -2, -2, aw, 12, 4, chest), net.minecraft.client.model.geom.PartPose.offset(-5.0F, ay, 0.0F));
      root.addOrReplaceChild("left_arm", box(slim ? LookTex.SLIM_LEFT_U : 32, slim ? LookTex.SLIM_LEFT_V : 48, -1, -2, -2, aw, 12, 4, chest), net.minecraft.client.model.geom.PartPose.offset(5.0F, ay, 0.0F));
      root.addOrReplaceChild("right_leg", legs(0, 16, 0, LookTex.RIGHT_SHIN_V, thigh, shin), net.minecraft.client.model.geom.PartPose.offset(-1.9F, 12.0F, 0.0F));
      root.addOrReplaceChild("left_leg", legs(16, 48, LookTex.LEFT_SHIN_U, LookTex.LEFT_SHIN_V, thigh, shin), net.minecraft.client.model.geom.PartPose.offset(1.9F, 12.0F, 0.0F));
      return net.minecraft.client.model.geom.builders.LayerDefinition.create(mesh, 64, 64).bakeRoot();
   }

   private static net.minecraft.client.model.geom.builders.CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d, float grow) {
      return net.minecraft.client.model.geom.builders.CubeListBuilder.create().texOffs(u, v)
         .addBox(x, y, z, w, h, d, new net.minecraft.client.model.geom.builders.CubeDeformation(grow));
   }

   /** A leg in two halves: the thigh (under the leggings) and the shin (under leggings / boots). */
   private static net.minecraft.client.model.geom.builders.CubeListBuilder legs(int u, int v, int su, int sv, float thigh, float shin) {
      return net.minecraft.client.model.geom.builders.CubeListBuilder.create().texOffs(u, v)
         .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, new net.minecraft.client.model.geom.builders.CubeDeformation(thigh))
         .texOffs(su, sv)
         .addBox(-2.0F, 6.0F, -2.0F, 4.0F, 6.0F, 4.0F, new net.minecraft.client.model.geom.builders.CubeDeformation(shin));
   }

   public static void register() {
      com.astra.SafeTick.afterEntities(GlowFeature::crystals);
   }

   /** Aura style on for players (else the vanilla outline is used). */
   public static boolean aura() {
      return Effects.glowPlayers && Effects.glowStyle == 1;
   }

   public static boolean crystalAura() {
      return Effects.crystalOutline && Effects.crystalStyle == 1;
   }

   private int armourBits(AvatarRenderState state) {
      return (state.headEquipment.isEmpty() ? 0 : 1) | (state.chestEquipment.isEmpty() ? 0 : 2)
         | (state.legsEquipment.isEmpty() ? 0 : 4) | (state.feetEquipment.isEmpty() ? 0 : 8);
   }

   @Override
   public void draw(float grow, net.minecraft.client.renderer.rendertype.RenderType type, int argb, int order) {
      AvatarRenderState state = this.curState;
      this.curQueue.order(order).submitModel(this.shellModel(this.curSlim, grow, this.armourBits(state)), state, this.curMatrices, type, 0xF000F0, OverlayTexture.NO_OVERLAY, argb, null, state.outlineColor, null);
   }

   @Override
   public void submit(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, float yaw, float pitch) {
      if (com.astra.PerfLimits.farCosmetic(state)) {
         return;
      }

      java.util.UUID owner = com.astra.AstraRenderState.owner(state);
      Minecraft mc = Minecraft.getInstance();
      boolean self = owner != null && mc.player != null && owner.equals(mc.player.getUUID());
      // The Renders page's preview window: your model shows the look even with Renders or "Yourself" off.
      boolean preview = self && mc.screen instanceof com.astra.gui.AstraScreen && System.currentTimeMillis() - previewAt < 300L;
      if (!preview && !Effects.glowPlayers) {
         return;
      }

      if (owner == null || state.isInvisible || !preview && !Effects.glowSelf && self) {
         return;
      }

      this.curQueue = queue;
      this.curMatrices = matrices;
      this.curState = state;
      this.curSlim = state.skin.model() == net.minecraft.world.entity.player.PlayerModelType.SLIM;
      net.minecraft.world.entity.player.Player who = mc.level != null ? mc.level.getPlayerByUUID(owner) : null;
      if (who != null && Looks.skip(who)) {
         this.curQueue = null;
         this.curMatrices = null;
         this.curState = null;
         return;
      }

      Looks.playerShells(Effects.glowStyle, state.id, this);
      this.curQueue = null;
      this.curMatrices = null;
      this.curState = null;
   }

   /** Crystals: an orb of light around each one with a ring that turns. */
   private static void crystals(WorldRenderContext ctx) {
      Minecraft mc = Minecraft.getInstance();
      if (!crystalAura() || mc.level == null || mc.player == null) {
         return;
      }

      Vec3 cam = ctx.worldState().cameraRenderState.pos;
      PoseStack ms = ctx.matrices();
      float delta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      int rgb = Effects.outlineColor & 0xFFFFFF;
      float spin = (System.currentTimeMillis() % 6000L) / 6000.0F * (float)Math.PI * 2.0F;
      for (var ent : mc.level.entitiesForRendering()) {
         if (!(ent instanceof EndCrystal) || ent.distanceToSqr(mc.player) > 64.0 * 64.0) {
            continue;
         }

         double x = ent.xo + (ent.getX() - ent.xo) * delta;
         double y = ent.yo + (ent.getY() - ent.yo) * delta;
         double z = ent.zo + (ent.getZ() - ent.zo) * delta;
         ms.pushPose();
         ms.translate(x - cam.x, y + 1.0 - cam.y, z - cam.z);
         ctx.commandQueue().submitCustomGeometry(ms, RenderTypes.entityTranslucent(SongPanel.white()), (e, vc) -> {
            Matrix4f m = e.pose();
            WorldFx.orb(m, e, vc, 1.15F, 0x30000000 | rgb);
            WorldFx.orb(m, e, vc, 0.8F, 0x48000000 | rgb);
            Matrix4f r = new Matrix4f(m).rotateY(spin).rotateX(0.5F);
            Companions.ring(r, e, vc, 1.05F, 1.2F, 0xC0000000 | rgb, 0.0F);
            Matrix4f r2 = new Matrix4f(m).rotateY(-spin * 0.7F).rotateZ(0.9F);
            Companions.ring(r2, e, vc, 0.95F, 1.05F, 0x90000000 | rgb, 0.0F);
         });
         ms.popPose();
      }
   }
}
