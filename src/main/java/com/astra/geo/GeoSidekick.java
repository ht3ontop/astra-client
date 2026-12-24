package com.astra.geo;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/** One of Astra's own sidekicks (anime cat, shiba, bunny, slime blob, mini dragon): idle, walk, sit, pat. */
public class GeoSidekick extends PathfinderMob implements GeoEntity {
   public final String kind;
   /** Set by Sidekicks every tick. */
   public boolean sittingNow;
   public boolean movingNow;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private final RawAnimation idle;
   private final RawAnimation walk;
   private final RawAnimation sit;
   private final RawAnimation pat;

   public GeoSidekick(EntityType<? extends PathfinderMob> type, Level level, String kind) {
      super(type, level);
      this.kind = kind;
      this.idle = RawAnimation.begin().thenLoop("animation." + kind + ".idle");
      this.walk = RawAnimation.begin().thenLoop("animation." + kind + ".walk");
      this.sit = RawAnimation.begin().thenLoop("animation." + kind + ".sit");
      this.pat = RawAnimation.begin().thenPlay("animation." + kind + ".pat");
   }

   @Override
   public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
      controllers.add(new AnimationController<GeoSidekick>("main", 4, test -> {
         GeoSidekick e = test.animatable();
         return test.setAndContinue(e.movingNow ? e.walk : e.sittingNow ? e.sit : e.idle);
      }));
      controllers.add(new AnimationController<GeoSidekick>("pat", 0, test -> PlayState.STOP).triggerableAnim("pat", this.pat));
   }

   /** Being petted: the squish animation. */
   public void pat() {
      this.triggerAnim("pat", "pat");
   }

   @Override
   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
