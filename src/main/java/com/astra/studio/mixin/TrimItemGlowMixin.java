package com.astra.studio.mixin;

import java.util.ArrayList;
import java.util.List;
import com.astra.studio.glow.AdditiveGlow;
import com.astra.studio.glow.TrimGlow;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.block.model.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   targets = {"net/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState"}
)
public abstract class TrimItemGlowMixin implements TrimGlow.TrimLayer {
   @Shadow
   private List<BakedQuad> quads;

   @Inject(
      method = {"submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"
      )}
   )
   private void astra$trimItemGlow(PoseStack matrices, SubmitNodeCollector collector, int light, int overlay, int outline, CallbackInfo ci) {
      if (this.quads != null && TrimGlow.active()) {
         List<BakedQuad> trim = null;
         TextureAtlasSprite sprite = null;

         for (BakedQuad q : this.astra$quads()) {
            TextureAtlasSprite s = astra$sprite(q);
            if (astra$isTrim(s)) {
               if (trim == null) {
                  trim = new ArrayList<>();
               }

               trim.add(q);
               sprite = s;
            }
         }

         if (trim != null) {
            int color = TrimGlow.colorFor(sprite.contents().name().getPath());
            int[] tints = new int[TrimGlow.passes()];

            for (int i = 0; i < tints.length; i++) {
               tints[i] = TrimGlow.tint(i, color);
            }

            List<BakedQuad> glowQuads = trim;
            TrimGlow.flushPending = true;
            RenderType glow = AdditiveGlow.of(sprite.atlasLocation());
            collector.order(1).submitCustomGeometry(matrices, glow, (pose, buffer) -> {
               for (int tint : tints) {
                  for (BakedQuad qx : glowQuads) {
                     buffer.putBulkData(pose, qx, (tint >> 16 & 0xFF) / 255.0F, (tint >> 8 & 0xFF) / 255.0F, (tint & 0xFF) / 255.0F, 1.0F, 15728880, overlay);
                  }
               }
            });
         }
      }
   }

   @Override
   public boolean astra$hasTrim() {
      if (this.quads == null) {
         return false;
      } else {
         for (BakedQuad q : this.astra$quads()) {
            if (astra$isTrim(astra$sprite(q))) {
               return true;
            }
         }

         return false;
      }
   }

   @Unique
   private List<BakedQuad> astra$quads() {
      return this.quads;
   }

   @Unique
   private static boolean astra$isTrim(TextureAtlasSprite s) {
      return s != null && s.contents().name().getPath().startsWith("trims/items/");
   }

   @Unique
   private static TextureAtlasSprite astra$sprite(BakedQuad q) {
      return q.sprite();
   }
}
