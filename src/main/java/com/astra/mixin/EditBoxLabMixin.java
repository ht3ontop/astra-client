package com.astra.mixin;

import com.astra.gui.LabFields;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Astra's own text fields in the Glass / Graphite look: the typed text, cursor and selection in the new font.
 * Only fields Astra marked with {@link LabFields#mark}; every other field (vanilla, other mods, Classic) is untouched.
 */
@Mixin(EditBox.class)
public abstract class EditBoxLabMixin {
   @Shadow private String value;
   @Shadow private int displayPos;
   @Shadow private int cursorPos;
   @Shadow private int highlightPos;
   @Shadow private long focusedTime;
   @Shadow private int textX;
   @Shadow private int textY;
   @Shadow private Component hint;
   @Shadow private String suggestion;
   @Shadow private boolean isEditable;

   @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
   private void astra$labText(GuiGraphics ctx, int mx, int my, float delta, CallbackInfo ci) {
      EditBox self = (EditBox)(Object)this;
      if (LabFields.active(self)) {
         LabFields.render(self, ctx, this.value, this.displayPos, this.cursorPos, this.highlightPos, this.focusedTime, this.textX, this.textY,
            this.hint, this.suggestion, this.isEditable);
         ci.cancel();
      }
   }
}
