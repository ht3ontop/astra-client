package com.astra.geo;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** An emote prop (swing, hammock, campfire, stool, guitar...): a GeckoLib model with its looping animation. */
public class GeoProp extends Entity implements GeoEntity {
   public final String kind;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private final RawAnimation loop;

   public GeoProp(EntityType<?> type, Level level, String kind) {
      super(type, level);
      this.kind = kind;
      String anim = switch (kind) {
         case "swing" -> "swing";
         case "hammock" -> "sway";
         default -> "idle";
      };
      this.loop = RawAnimation.begin().thenLoop("animation." + kind + "." + anim);
   }

   @Override
   public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
      controllers.add(new AnimationController<GeoProp>("main", 0, test -> test.setAndContinue(this.loop)));
   }

   @Override
   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   @Override
   protected void defineSynchedData(SynchedEntityData.Builder builder) {
   }

   @Override
   public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
      return false;
   }

   @Override
   protected void readAdditionalSaveData(ValueInput input) {
   }

   @Override
   protected void addAdditionalSaveData(ValueOutput output) {
   }
}
