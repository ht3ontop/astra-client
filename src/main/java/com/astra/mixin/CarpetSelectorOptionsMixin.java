package com.astra.mixin;

import com.astra.carpet.HorizontalDistance;
import net.minecraft.commands.arguments.selector.EntitySelectorParser;
import net.minecraft.commands.arguments.selector.options.EntitySelectorOptions;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the selector option distanceH (distance ignoring height), which practice maps use. */
@Mixin(EntitySelectorOptions.class)
public abstract class CarpetSelectorOptionsMixin {
   @Invoker("register")
   private static void astra$register(String id, EntitySelectorOptions.Modifier handler, java.util.function.Predicate<EntitySelectorParser> predicate, Component description) {
      throw new AssertionError();
   }

   @Inject(method = "bootStrap", at = @At("TAIL"))
   private static void astra$addDistanceH(CallbackInfo ci) {
      astra$register("distanceH", HorizontalDistance::parse, parser -> true, Component.literal("Horizontal distance"));
   }
}
