package com.astra.mixin;

import com.astra.fastquit.FastQuit;
import com.astra.fastquit.FastQuitSettings;
import com.astra.fastquit.WorldInfo;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fast Quit (FastQuit port): the world list edits/deletes a world that is still saving through the
 * saving server's session, returns to the list when opening it failed, and shows how long it has been saving.
 */
@Mixin(WorldSelectionList.WorldListEntry.class)
public abstract class FastQuitWorldListEntryMixin {
   @Shadow
   @Final
   private Screen screen;

   @Shadow
   @Final
   private Minecraft minecraft;

   @Shadow
   @Final
   LevelSummary summary;

   @WrapOperation(method = {"editWorld", "recreateWorld"}, at = @At(value = "INVOKE",
      target = "Lnet/minecraft/world/level/storage/LevelStorageSource;validateAndCreateAccess(Ljava/lang/String;)Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;"))
   private LevelStorageSource.LevelStorageAccess astra$fastquitEditSavingWorld(LevelStorageSource storage, String directoryName,
         Operation<LevelStorageSource.LevelStorageAccess> original) {
      if (!FastQuit.engaged()) {
         return original.call(storage, directoryName);
      }
      return FastQuit.getSession(storage.getBaseDir().resolve(directoryName)).orElseGet(() -> original.call(storage, directoryName));
   }

   @WrapOperation(method = "doDeleteWorld", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/world/level/storage/LevelStorageSource;createAccess(Ljava/lang/String;)Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;"))
   private LevelStorageSource.LevelStorageAccess astra$fastquitDeleteSavingWorld(LevelStorageSource storage, String directoryName,
         Operation<LevelStorageSource.LevelStorageAccess> original) {
      if (!FastQuit.engaged()) {
         return original.call(storage, directoryName);
      }
      return FastQuit.getSession(storage.getBaseDir().resolve(directoryName)).orElseGet(() -> original.call(storage, directoryName));
   }

   @Inject(method = "editWorld", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/client/gui/components/toasts/SystemToast;onWorldAccessFailure(Lnet/minecraft/client/Minecraft;Ljava/lang/String;)V"))
   private void astra$fastquitOpenWorldListWhenFailed(CallbackInfo ci) {
      if (FastQuit.enabled()) {
         this.minecraft.setScreen(this.screen);
      }
   }

   @Inject(method = "renderContent", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/client/gui/components/StringWidget;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", ordinal = 0, shift = At.Shift.AFTER))
   private void astra$fastquitRenderSavingTime(GuiGraphics context, int mouseX, int mouseY, boolean hovered, float deltaTicks, CallbackInfo ci) {
      if (!FastQuit.engaged() || FastQuitSettings.showSavingTime != FastQuitSettings.ShowSavingTime.TRUE || FastQuit.HAS_WORLDPLAYTIME
         || FastQuit.savingWorlds.isEmpty()) {
         return;
      }
      FastQuit.getSavingWorld(this.minecraft.getLevelSource().getBaseDir().resolve(this.summary.getLevelId())).ifPresent(server -> {
         WorldInfo info = FastQuit.savingWorlds.get(server);
         if (info != null) {
            String time = info.getTimeSaving() + " ⌛";
            LayoutElement self = (LayoutElement) this;
            context.drawString(this.minecraft.font, time, self.getX() + self.getWidth() - this.minecraft.font.width(time) - 4, self.getY() + 1, -6939106, false);
         }
      });
   }
}
