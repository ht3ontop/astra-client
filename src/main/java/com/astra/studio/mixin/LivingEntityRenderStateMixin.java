package com.astra.studio.mixin;

import com.astra.studio.emote.Pose;
import com.astra.studio.hit.HurtProgress;
import com.astra.studio.online.OnlineCosmetics;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({LivingEntityRenderState.class})
public abstract class LivingEntityRenderStateMixin implements HurtProgress {
   @Unique
   private float astra$hurtProgress = 1.0F;
   @Unique
   private boolean astra$self;
   @Unique
   private boolean astra$hidden;
   @Unique
   private int astra$shieldTint;
   @Unique
   private OnlineCosmetics.Remote astra$remote;
   @Unique
   private Pose.Shot astra$emote;

   @Override
   public float astra$getHurtProgress() {
      return this.astra$hurtProgress;
   }

   @Override
   public void astra$setHurtProgress(float progress) {
      this.astra$hurtProgress = progress;
   }

   @Override
   public boolean astra$isSelf() {
      return this.astra$self;
   }

   @Override
   public void astra$setSelf(boolean self) {
      this.astra$self = self;
   }

   @Override
   public boolean astra$hidden() {
      return this.astra$hidden;
   }

   @Override
   public void astra$setHidden(boolean hidden) {
      this.astra$hidden = hidden;
   }

   @Override
   public int astra$shieldTint() {
      return this.astra$shieldTint;
   }

   @Override
   public void astra$setShieldTint(int tint) {
      this.astra$shieldTint = tint;
   }

   @Override
   public OnlineCosmetics.Remote astra$remote() {
      return this.astra$remote;
   }

   @Override
   public void astra$setRemote(OnlineCosmetics.Remote remote) {
      this.astra$remote = remote;
   }

   @Override
   public Pose.Shot astra$emote() {
      return this.astra$emote;
   }

   @Override
   public void astra$setEmote(Pose.Shot shot) {
      this.astra$emote = shot;
   }
}
