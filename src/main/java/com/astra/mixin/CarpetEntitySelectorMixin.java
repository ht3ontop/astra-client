package com.astra.mixin;

import com.astra.carpet.HorizontalDistance;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** distanceH: the selector knows where it is evaluated from while it runs. */
@Mixin(EntitySelector.class)
public abstract class CarpetEntitySelectorMixin {
   @Shadow
   @Final
   private java.util.function.Function<Vec3, Vec3> position;

   @Inject(method = "findEntities", at = @At("HEAD"))
   private void astra$origin(CommandSourceStack source, CallbackInfoReturnable<List<? extends Entity>> cir) {
      HorizontalDistance.ORIGIN.set(this.position.apply(source.getPosition()));
   }

   @Inject(method = "findEntities", at = @At("RETURN"))
   private void astra$originDone(CommandSourceStack source, CallbackInfoReturnable<List<? extends Entity>> cir) {
      HorizontalDistance.ORIGIN.remove();
   }
}
