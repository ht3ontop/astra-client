package com.astra.mixin;

import java.util.function.Consumer;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shulker Box Tooltip: Minecraft's own "first five items" list goes, the preview replaces it. */
@Mixin(ItemContainerContents.class)
public abstract class ShulkerTooltipMixin {
   @Inject(method = "addToTooltip", at = @At("HEAD"), cancellable = true)
   private void astra$noVanillaList(Item.TooltipContext context, Consumer<Component> lines, TooltipFlag flag, DataComponentGetter components, CallbackInfo ci) {
      if (com.astra.ShulkerTooltip.on()) {
         ci.cancel();
      }
   }
}
