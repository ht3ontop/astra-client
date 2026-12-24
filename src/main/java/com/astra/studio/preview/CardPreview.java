package com.astra.studio.preview;

import com.astra.studio.cosmetic.Cosmetics;
import com.astra.studio.cosmetic.LightArmor;
import com.astra.studio.ui.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/**
 * Card preview: the one look every style tile and every cosmetic tile in the client shares, wherever the item
 * comes from (Astra's own styles and cosmetics, the studio catalog, the Style Cloud). See docs/previews.md.
 *
 * <ul>
 *   <li>{@link #stage}: the box behind the item (dark gradient, accent glow on the picked / hovered card, a soft light).</li>
 *   <li>Styles are drawn live from their own textures by {@link StylePreviews#draw} (or the same renderer in
 *       com.astra.looks for Astra's own styles); a style that only has a finished picture goes through {@link #picture},
 *       which frames it like a live item.</li>
 *   <li>Cosmetics are drawn by {@link #cosmetic}: only the cosmetic (no player), close up, from the same camera.
 *       Astra's own cosmetics, which are drawn on a stand-in entity, use {@link #TILT} and {@link #bodyRot} for that camera.</li>
 * </ul>
 */
public final class CardPreview {
   /** The camera looks down at every 3D card by this many degrees. */
   public static final float TILT = 8.0F;
   /** Turn of a cosmetic worn in front (hats, face items...), seen a little from the side. */
   public static final float FRONT_YAW = 25.0F;
   /** Turn of a cosmetic worn on the back (capes, wings, back items): seen from behind, a little from the side. */
   public static final float BACK_YAW = 200.0F;
   public static final float TAIL_YAW = 235.0F;
   public static final float PET_YAW = -35.0F;
   /** Every 3D card sways this many degrees left and right, slowly. */
   public static final float SWAY = 20.0F;
   public static final float SWAY_SPEED = 0.8F;

   private CardPreview() {
   }

   /**
    * The box behind a preview, in (x, y, w, h). hover: 0..1, active: picked / worn, accent: the menu's accent colour.
    * light: draw the soft light behind the item (live style previews draw their own, only for kinds that have one).
    */
   public static void stage(GuiGraphics ctx, int x, int y, int w, int h, float hover, boolean active, int accent, boolean light) {
      ctx.fillGradient(x, y, x + w, y + h, Theme.PREVIEW_TOP, Theme.PREVIEW_BOTTOM);
      float glow = active ? 0.28F : 0.16F * hover;
      if (glow > 0.005F) {
         int acc = accent & 0xFFFFFF;
         ctx.fillGradient(x, y + h / 2, x + w, y + h, acc, Math.round(glow * 255.0F) << 24 | acc);
      }

      if (light) {
         StylePreviews.spotLight(ctx, x, y, w, h, hover);
      }
   }

   /** A finished picture framed like a live item preview (see {@link StylePreviews#picture}). */
   public static void picture(GuiGraphics ctx, Identifier id, int texW, int texH, int x, int y, int w, int h, int tint, float time, float hover) {
      StylePreviews.picture(ctx, id, texW, texH, x, y, w, h, tint, time, hover);
   }

   /** The sway of a 3D card; seed makes neighbouring cards sway out of step. */
   public static float sway(double time, double seed) {
      return (float)Math.sin(time * SWAY_SPEED + seed) * SWAY;
   }

   /** The seed the menus use for a card at (x, y). */
   public static double seed(int x, int y) {
      return x * 0.01 + y * 0.013;
   }

   /** The turn a studio cosmetic is shown at on its card (before the sway). */
   public static float baseYaw(Cosmetics.Def def) {
      Cosmetics.Slot ds = def.slot();
      boolean front = LightArmor.is(def.id()) || def.id().startsWith("heart_") || def.id().endsWith("_ring") && ds == Cosmetics.Slot.TAIL;
      if (front) {
         return FRONT_YAW;
      }

      return switch (ds) {
         case TAIL -> TAIL_YAW;
         case BACK, AURA -> BACK_YAW;
         case PET -> PET_YAW;
         default -> FRONT_YAW;
      };
   }

   /**
    * The ids string for {@link StylePreviews#cosmeticPreview}: "!" = close up, only the cosmetic. An aura is only
    * something around a body, so that one keeps the figure.
    */
   public static String ids(Cosmetics.Def def) {
      return (def.slot() == Cosmetics.Slot.AURA ? "" : "!") + def.id();
   }

   /** One studio cosmetic on its card, in (x, y, w, h). */
   public static void cosmetic(GuiGraphics ctx, Cosmetics.Def def, int x, int y, int w, int h, double time, double seed) {
      StylePreviews.cosmeticPreview(ctx, x, y, w, h, ids(def), baseYaw(def) + sway(time, seed));
   }

   /**
    * Astra's own cosmetics are drawn on a stand-in entity: the body turn that matches {@link #FRONT_YAW} /
    * {@link #BACK_YAW} on the studio cards (an entity faces you at 180).
    */
   public static float bodyRot(boolean back, double time, double seed) {
      return back ? BACK_YAW - 180.0F + sway(time, seed) : 180.0F + FRONT_YAW + sway(time, seed);
   }
}
