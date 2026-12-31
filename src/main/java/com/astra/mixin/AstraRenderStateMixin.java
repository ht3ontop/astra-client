package com.astra.mixin;

import com.astra.AstraRenderState;
import com.astra.Cosmetics;
import com.astra.WingMotion;
import java.util.UUID;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Astra's per-frame facts about a living entity, kept in its render state (see AstraRenderState). */
@Mixin(LivingEntityRenderState.class)
public abstract class AstraRenderStateMixin implements AstraRenderState {
   @Unique
   private UUID astra$owner;
   @Unique
   private Cosmetics.Cosmetic astra$wings;
   @Unique
   private WingMotion.Pose astra$wingPose;
   @Unique
   private float astra$hatScale = Float.NaN;
   @Unique
   private boolean astra$tagCarrier;
   @Unique
   private float astra$tagLift;
   @Unique
   private Component astra$totemLine;
   @Unique
   private int astra$skinTake;

   @Override
   public UUID astra$owner() {
      return this.astra$owner;
   }

   @Override
   public void astra$setOwner(UUID owner) {
      this.astra$owner = owner;
   }

   @Override
   public Cosmetics.Cosmetic astra$wings() {
      return this.astra$wings;
   }

   @Override
   public void astra$setWings(Cosmetics.Cosmetic wings) {
      this.astra$wings = wings;
   }

   @Override
   public WingMotion.Pose astra$wingPose() {
      return this.astra$wingPose;
   }

   @Override
   public void astra$setWingPose(WingMotion.Pose pose) {
      this.astra$wingPose = pose;
   }

   @Override
   public float astra$hatScale() {
      return this.astra$hatScale;
   }

   @Override
   public void astra$setHatScale(float scale) {
      this.astra$hatScale = scale;
   }

   @Override
   public boolean astra$tagCarrier() {
      return this.astra$tagCarrier;
   }

   @Override
   public void astra$setTagCarrier(boolean carrier) {
      this.astra$tagCarrier = carrier;
   }

   @Override
   public float astra$tagLift() {
      return this.astra$tagLift;
   }

   @Override
   public void astra$setTagLift(float lift) {
      this.astra$tagLift = lift;
   }

   @Override
   public Component astra$totemLine() {
      return this.astra$totemLine;
   }

   @Override
   public void astra$setTotemLine(Component line) {
      this.astra$totemLine = line;
   }

   @Override
   public int astra$skinTake() {
      return this.astra$skinTake;
   }

   @Override
   public void astra$setSkinTake(int take) {
      this.astra$skinTake = take;
   }
}
