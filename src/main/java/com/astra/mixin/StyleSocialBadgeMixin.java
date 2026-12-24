package com.astra.mixin;

import com.astra.styles.SocialBadge;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** the social badge: the recipe book button draws your platform logo instead of the book. */
@Mixin(ImageButton.class)
public abstract class StyleSocialBadgeMixin {
   @Shadow
   @Final
   protected WidgetSprites sprites;

   @Inject(method = "renderContents", at = @At("HEAD"), cancellable = true)
   private void astra$styleBadge(GuiGraphics ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (this.sprites.enabled().getPath().contains("recipe_book") && SocialBadge.draw(ctx, (ImageButton)(Object)this)) {
         ci.cancel();
      }
   }
}
