package com.astra.studio.hit;

import java.awt.Color;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.mixin.OverlayTextureAccessor;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;

public final class HitColor {
   private static final int VANILLA = -1291911168;
   private static final int VANILLA_ROW = 0;
   private static final int FULL_ROW = 3;
   private static final int NOT_HURT_ROW = 10;
   private static final float[] FADE = new float[]{0.8F, 0.6F, 0.4F, 0.2F};
   public static final HitColor.Choice[] CHOICES = new HitColor.Choice[]{
      new HitColor.Choice(-65536, "Red (Minecraft)", "Rot (Minecraft)"),
      new HitColor.Choice(-45136, "Pink", "Pink"),
      new HitColor.Choice(-12747777, "Blue", "Blau"),
      new HitColor.Choice(-6595329, "Purple", "Lila"),
      new HitColor.Choice(-13641240, "Cyan", "Cyan"),
      new HitColor.Choice(-13051798, "Green", "Grün"),
      new HitColor.Choice(-30166, "Orange", "Orange"),
      new HitColor.Choice(-14020, "Gold", "Gold"),
      new HitColor.Choice(-1, "White", "Weiß"),
      new HitColor.Choice(-16777216, "Black", "Schwarz")
   };

   public static int baseColor() {
      ModConfig c = ModConfig.get();
      return c.hitRainbow ? rainbow((float)Util.getMillis() / 1000.0F) : c.hitColor | 0xFF000000;
   }

   public static int rainbow(float seconds) {
      return Color.HSBtoRGB(seconds / 3.0F % 1.0F, 0.85F, 1.0F) | 0xFF000000;
   }

   public static float tint() {
      return AccessControl.isAllowed() ? ModConfig.get().hitTint : 0.3F;
   }

   public static void paint(DynamicTexture texture) {
      NativeImage image = texture.getPixels();
      if (image != null) {
         if (!active()) {
            for (int y = 0; y < 8; y++) {
               for (int x = 0; x < 16; x++) {
                  image.setPixel(x, y, -1291911168);
               }
            }

            texture.upload();
         } else {
            int rgb = baseColor() & 16777215;
            float tint = tint();

            for (int y = 0; y < 8; y++) {
               int c;
               if (y < 3) {
                  c = -1291911168;
               } else {
                  float f = y == 3 ? 1.0F : FADE[y - 3 - 1];
                  c = 255 - Math.round(tint * f * 255.0F) << 24 | rgb;
               }

               for (int x = 0; x < 16; x++) {
                  image.setPixel(x, y, c);
               }
            }

            texture.upload();
         }
      }
   }

   public static void tick(Minecraft client) {
      if (ModConfig.get().hitRainbow && AccessControl.isAllowed()) {
         refresh();
      }
   }

   private static ModConfig.HitTarget target() {
      return AccessControl.isAllowed() ? ModConfig.get().hitTarget : ModConfig.HitTarget.BODY;
   }

   public static boolean active() {
      return AccessControl.isAllowed() && ModConfig.get().hitTarget != ModConfig.HitTarget.NONE;
   }

   public static int row(float hurtProgress) {
      if (active() && ModConfig.get().hitFade) {
         for (int i = 0; i < FADE.length; i++) {
            if (hurtProgress > FADE[i]) {
               return 3 + i;
            }
         }

         return 3 + FADE.length;
      } else {
         return 3;
      }
   }

   private static float progress(LivingEntityRenderState state) {
      return state instanceof HurtProgress p ? p.astra$getHurtProgress() : 1.0F;
   }

   private static boolean vanillaForSelf(LivingEntityRenderState state) {
      return state instanceof HurtProgress p && p.astra$isSelf() && !ModConfig.get().hitSelf;
   }

   public static int bodyOverlay(LivingEntityRenderState state, int vanilla) {
      if (state.hasRedOverlay && active()) {
         int u = vanilla & 65535;
         if (vanillaForSelf(state)) {
            return u | 0;
         } else {
            ModConfig.HitTarget t = target();
            boolean lights = t == ModConfig.HitTarget.ALL || t == ModConfig.HitTarget.BODY;
            return u | (lights ? row(progress(state)) : 10) << 16;
         }
      } else {
         return vanilla;
      }
   }

   public static boolean armorHurt(Object renderState) {
      if (!(renderState instanceof LivingEntityRenderState living && living.hasRedOverlay && active())) {
         return false;
      } else if (vanillaForSelf(living)) {
         return false;
      } else {
         ModConfig.HitTarget t = target();
         return t == ModConfig.HitTarget.ALL || t == ModConfig.HitTarget.ARMOR;
      }
   }

   public static int hurtOverlay(Object renderState) {
      float p = renderState instanceof LivingEntityRenderState living ? progress(living) : 1.0F;
      return OverlayTexture.pack(OverlayTexture.u(0.0F), row(p));
   }

   public static boolean previewBody() {
      ModConfig.HitTarget t = target();
      return !active() || t == ModConfig.HitTarget.ALL || t == ModConfig.HitTarget.BODY;
   }

   public static boolean previewArmor() {
      ModConfig.HitTarget t = target();
      return active() && (t == ModConfig.HitTarget.ALL || t == ModConfig.HitTarget.ARMOR);
   }

   public static void refresh() {
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.gameRenderer != null) {
         paint(((OverlayTextureAccessor)client.gameRenderer.overlayTexture()).astra$getTexture());
      }
   }

   private HitColor() {
   }

   public record Choice(int color, String en, String de) {
   }
}
