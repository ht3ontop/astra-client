package com.astra.mixin;

import com.astra.studio.ui.StudioText;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** While a studio screen draws in the Glass / Graphite look, text is measured with the new font (see StudioText). */
@Mixin(Font.class)
public abstract class StudioTextFontMixin {
   @Inject(method = "width(Ljava/lang/String;)I", at = @At("HEAD"), cancellable = true)
   private void astra$studioWidth(String text, CallbackInfoReturnable<Integer> cir) {
      if (StudioText.active()) {
         int w = StudioText.width((Font)(Object)this, text);
         if (w >= 0) {
            cir.setReturnValue(w);
         }
      }
   }

   @Inject(method = "width(Lnet/minecraft/network/chat/FormattedText;)I", at = @At("HEAD"), cancellable = true)
   private void astra$studioWidthText(FormattedText text, CallbackInfoReturnable<Integer> cir) {
      if (StudioText.active()) {
         int w = StudioText.width((Font)(Object)this, text);
         if (w >= 0) {
            cir.setReturnValue(w);
         }
      }
   }

   @Inject(method = "width(Lnet/minecraft/util/FormattedCharSequence;)I", at = @At("HEAD"), cancellable = true)
   private void astra$studioWidthSeq(FormattedCharSequence text, CallbackInfoReturnable<Integer> cir) {
      if (StudioText.active()) {
         int w = StudioText.width((Font)(Object)this, text);
         if (w >= 0) {
            cir.setReturnValue(w);
         }
      }
   }

   @Inject(method = "plainSubstrByWidth(Ljava/lang/String;I)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
   private void astra$studioSubstr(String text, int max, CallbackInfoReturnable<String> cir) {
      if (StudioText.active()) {
         String s = StudioText.substr((Font)(Object)this, text, max, false);
         if (s != null) {
            cir.setReturnValue(s);
         }
      }
   }

   @Inject(method = "plainSubstrByWidth(Ljava/lang/String;IZ)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
   private void astra$studioSubstrTail(String text, int max, boolean tail, CallbackInfoReturnable<String> cir) {
      if (StudioText.active()) {
         String s = StudioText.substr((Font)(Object)this, text, max, tail);
         if (s != null) {
            cir.setReturnValue(s);
         }
      }
   }
}
