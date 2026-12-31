package com.astra.mixin;

import com.astra.Effects;
import com.astra.InvTools;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Inventory Tools: the search box, dimmed slots, the lock padlock and the click blocks for locked slots. */
@Mixin(AbstractContainerScreen.class)
public abstract class InvToolsScreenMixin {
   @Shadow
   protected int leftPos;
   @Shadow
   protected int topPos;
   @Shadow
   protected int imageWidth;
   @Shadow
   protected Slot hoveredSlot;

   @Inject(method = "init", at = @At("TAIL"))
   private void astra$box(CallbackInfo ci) {
      InvTools.box = null;
      if (InvTools.searchOn(this)) {
         var b = InvTools.create(Minecraft.getInstance().font, this.leftPos + this.imageWidth - 112, Math.max(2, this.topPos - 17));
         ((ScreenAddInvoker)this).astra$add(b);
      }
   }

   @Inject(method = "render", at = @At("TAIL"))
   private void astra$label(GuiGraphics ctx, int mx, int my, float delta, CallbackInfo ci) {
      if (InvTools.box != null && InvTools.searchOn(this) && InvTools.searching()) {
         InvTools.countFor((AbstractContainerScreen<?>)(Object)this);
         String s = InvTools.found() + " found";
         var font = Minecraft.getInstance().font;
         ctx.drawString(font, s, InvTools.box.getX() - font.width(s) - 4, InvTools.box.getY() + 3, InvTools.found() > 0 ? 0xFF7CE38B : 0xFFFF6B6B, true);
      }
   }

   // 26.4: slots are SlotWidgets; the dimming and padlock are drawn by SlotWidgetLooksMixin (ports/mc26.4.1/override).
   //#if MC < 26.4
   @Inject(method = "renderSlot(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/inventory/Slot;II)V", at = @At("TAIL"))
   private void astra$dim(GuiGraphics ctx, Slot slot, int mx, int my, CallbackInfo ci) {
      if (!Effects.invTools) {
         return;
      }

      if (InvTools.box != null && InvTools.searching() && !InvTools.matches(slot.getItem())) {
         ctx.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0xB0101010);
      }

      if (InvTools.locked(slot)) {
         com.astra.DropGuard.drawLock(ctx, slot.x + 10, slot.y + 9);
      }
   }
   //#endif

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
   private void astra$altClick(MouseButtonEvent event, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
      if (Effects.invTools && Effects.invToolsLocks && event.button() == 0 && this.hoveredSlot != null && InvTools.altDown()
         && this.hoveredSlot.container instanceof net.minecraft.world.entity.player.Inventory) {
         InvTools.toggle(this.hoveredSlot);
         cir.setReturnValue(true);
      }
   }

   //#if MC >= 26.4
   //$$ @Inject(method = "slotClicked(Lnet/minecraft/client/gui/components/inventory/SlotWidget;IILnet/minecraft/world/inventory/ClickType;)V", at = @At("HEAD"), cancellable = true)
   //$$ private void astra$locked(net.minecraft.client.gui.components.inventory.SlotWidget widget, int slotId, int button, ClickType type, CallbackInfo ci) {
   //$$    Slot slot = widget == null ? null : widget.slot();
   //#else
   @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
   private void astra$locked(Slot slot, int slotId, int button, ClickType type, CallbackInfo ci) {
   //#endif
      if (!Effects.invTools || !Effects.invToolsLocks) {
         return;
      }

      if (InvTools.locked(slot) || type == ClickType.SWAP && (button >= 0 && button <= 8 || button == 40) && InvTools.lockedIndex(button)) {
         ci.cancel();
      }
   }

   @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
   private void astra$typing(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
      var b = InvTools.box;
      if (b != null && b.isFocused() && event.key() != com.astra.compat.Keys.of(256)) {
         b.keyPressed(event);
         cir.setReturnValue(true);
      }
   }
}
