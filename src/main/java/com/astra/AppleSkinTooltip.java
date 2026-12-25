package com.astra;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import net.minecraft.util.StringDecomposer;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Consumable;

/**
 * AppleSkin's tooltip (Unlicense, squeek502), ported: under every food a row of drumsticks for the
 * hunger it fills and a row of small saturation icons, drawn as a tooltip image. The line put into
 * the tooltip is an empty text that {@link com.astra.mixin.AppleSkinTooltipMixin} turns into the image.
 */
public final class AppleSkinTooltip {
   private AppleSkinTooltip() {
   }

   /** Fabric's tooltip event: add the food line (hold Shift, or always). */
   public static void onTooltip(ItemStack stack, TooltipFlag flag, List<Component> lines) {
      if (!AppleSkin.on() || !Effects.foodTooltip || stack == null || stack.isEmpty() || lines == null) {
         return;
      }

      if (!flag.isAdvanced() && stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, net.minecraft.world.item.component.TooltipDisplay.DEFAULT).hideTooltip()) {
         return;
      }

      if (!Effects.foodTooltipAlways && !com.astra.HoldKeys.down(com.astra.HoldKeys.foodTooltip)) {
         return;
      }

      if (!AppleSkin.isFood(stack)) {
         return;
      }

      FoodProperties food = AppleSkin.food(stack);
      Overlay overlay = new Overlay(food, food, AppleSkin.consumable(stack));
      if (overlay.hungerBars > 0) {
         try {
            lines.add(new Line(overlay));
         } catch (UnsupportedOperationException ignored) {
         }
      }
   }

   /** The tooltip image: hunger drumsticks (row 1), saturation icons (row 2). */
   public static final class Overlay implements ClientTooltipComponent, TooltipComponent {
      private final FoodProperties defaultFood;
      private final FoodProperties modifiedFood;
      private final Consumable consumable;
      private int hungerBars;
      private String hungerBarsText;
      private int saturationBars;
      private String saturationBarsText;

      Overlay(FoodProperties defaultFood, FoodProperties modifiedFood, Consumable consumable) {
         this.defaultFood = defaultFood;
         this.modifiedFood = modifiedFood;
         this.consumable = consumable;
         int biggestHunger = Math.max(defaultFood.nutrition(), modifiedFood.nutrition());
         float biggestSat = Math.max(defaultFood.saturation(), modifiedFood.saturation());
         this.hungerBars = (int)Math.ceil(Math.abs(biggestHunger) / 2.0F);
         if (this.hungerBars > 10) {
            this.hungerBarsText = "x" + (biggestHunger < 0 ? -1 : 1) * this.hungerBars;
            this.hungerBars = 1;
         }

         this.saturationBars = (int)Math.ceil(Math.abs(biggestSat) / 2.0F);
         if (this.saturationBars > 10 || this.saturationBars == 0) {
            this.saturationBarsText = "x" + (biggestSat < 0.0F ? -1 : 1) * this.saturationBars;
            this.saturationBars = 1;
         }
      }

      @Override
      public int getHeight(Font font) {
         return 20;
      }

      @Override
      public int getWidth(Font font) {
         int hunger = this.hungerBars * 9 + (this.hungerBarsText != null ? font.width(this.hungerBarsText) : 0);
         int sat = this.saturationBars * 7 + (this.saturationBarsText != null ? font.width(this.saturationBarsText) : 0);
         return Math.max(hunger, sat);
      }

      @Override
      //#if MC >= 26.1
      //$$ public void extractImage(Font font, int toolTipX, int toolTipY, int width, int height, GuiGraphics ctx) {
      //#else
      public void renderImage(Font font, int toolTipX, int toolTipY, int width, int height, GuiGraphics ctx) {
      //#endif
         int defaultHunger = this.defaultFood.nutrition();
         int modifiedHunger = this.modifiedFood.nutrition();
         int x = toolTipX + (this.hungerBars - 1) * 9;
         int y = toolTipY;
         boolean rotten = AppleSkin.isRotten(this.consumable);
         for (int i = 0; i < this.hungerBars * 2; i += 2) {
            ctx.blitSprite(RenderPipelines.GUI_TEXTURED, AppleSkin.FOOD_EMPTY, x, y, 9, 9);
            int outline = outline(modifiedHunger, defaultHunger, i);
            if (outline != 0) {
               ctx.blitSprite(RenderPipelines.GUI_TEXTURED, AppleSkin.HUNGER_OUTLINE, x, y, 9, 9, outline);
            }

            boolean defaultHalf = defaultHunger - 1 == i;
            ctx.blitSprite(RenderPipelines.GUI_TEXTURED, AppleSkin.foodTexture(rotten, defaultHalf ? 1 : 2), x, y, 9, 9, AppleSkin.argb(1.0F, 1.0F, 1.0F, 0.25F));
            if (modifiedHunger > i) {
               boolean modifiedHalf = modifiedHunger - 1 == i;
               ctx.blitSprite(RenderPipelines.GUI_TEXTURED, AppleSkin.foodTexture(rotten, modifiedHalf ? 1 : 2), x, y, 9, 9);
            }

            x -= 9;
         }

         if (this.hungerBarsText != null) {
            x += 18;
            com.astra.compat.Gui.push(ctx);
            com.astra.compat.Gui.translate(ctx, x, y);
            com.astra.compat.Gui.scale(ctx, 0.75F, 0.75F);
            ctx.drawString(font, this.hungerBarsText, 2, 2, -5592406);
            com.astra.compat.Gui.pop(ctx);
         }

         x = toolTipX;
         y += 10;
         float satIncrement = this.modifiedFood.saturation();
         float absSat = Math.abs(satIncrement);
         x += (this.saturationBars - 1) * 7;
         for (int i = 0; i < this.saturationBars * 2; i += 2) {
            float bar = (absSat - i) / 2.0F;
            boolean faded = absSat <= i;
            int color = faded ? AppleSkin.argb(1.0F, 1.0F, 1.0F, 0.5F) : AppleSkin.argb(1.0F, 1.0F, 1.0F, 1.0F);
            float u = bar >= 1.0F ? 21.0F : bar > 0.5 ? 14.0F : bar > 0.25 ? 7.0F : bar > 0.0F ? 0.0F : 28.0F;
            com.astra.compat.Gui.region(ctx, AppleSkin.ICONS, x, y, 7, 7, u, satIncrement >= 0.0F ? 27.0F : 34.0F, 7, 7, 256, 256, color);
            x -= 7;
         }

         if (this.saturationBarsText != null) {
            x += 14;
            com.astra.compat.Gui.push(ctx);
            com.astra.compat.Gui.translate(ctx, x, y);
            com.astra.compat.Gui.scale(ctx, 0.75F, 0.75F);
            ctx.drawString(font, this.saturationBarsText, 2, 1, -5592406);
            com.astra.compat.Gui.pop(ctx);
         }
      }

      /** Outline colour round a drumstick (0 = none): negative, extra, partial, missing. */
      private static int outline(int modified, int def, int i) {
         if (modified < 0) {
            return AppleSkin.argb(1.0F, 1.0F, 1.0F, 1.0F);
         }

         if (modified > def && def <= i) {
            return AppleSkin.argb(0.06F, 0.32F, 0.02F, 1.0F);
         }

         if (modified > i + 1 || def == modified) {
            return 0;
         }

         if (modified == i + 1) {
            return AppleSkin.argb(0.53F, 0.21F, 0.08F, 1.0F);
         }

         return AppleSkin.argb(0.62F, 0.0F, 0.0F, 0.5F);
      }
   }

   /** The empty tooltip line that stands for the image. */
   public static final class Line implements Component, FormattedCharSequence, TooltipImageLine {
      private static final List<Component> NONE = new ArrayList<>();
      public final Overlay overlay;

      Line(Overlay overlay) {
         this.overlay = overlay;
      }

      @Override
      public ClientTooltipComponent image() {
         return this.overlay;
      }

      @Override
      public Style getStyle() {
         return Style.EMPTY;
      }

      @Override
      public ComponentContents getContents() {
         return PlainTextContents.EMPTY;
      }

      @Override
      public List<Component> getSiblings() {
         return NONE;
      }

      @Override
      public FormattedCharSequence getVisualOrderText() {
         return this;
      }

      @Override
      public boolean accept(FormattedCharSink sink) {
         return StringDecomposer.iterateFormatted(this, this.getStyle(), sink);
      }
   }
}
