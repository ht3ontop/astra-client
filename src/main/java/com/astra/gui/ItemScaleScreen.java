package com.astra.gui;

import com.astra.Effects;
import com.astra.ItemScale;
import com.astra.MenuTheme;
import com.astra.compat.AstraBaseScreen;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Item Scale: every item in a list with its own size for dropped items (and the size for all). */
public class ItemScaleScreen extends AstraBaseScreen {
   private static final float MIN = 0.2F;
   private static final float MAX = 4.0F;
   private static final int ROW = 22;
   private final Screen parent;
   private EditBox search;
   private String query = "";
   private boolean onlyChanged;
   private List<Item> list = List.of();
   private int x;
   private int w;
   private int top;
   private int rows;
   private int scroll;
   /** The slider being dragged: an item, or the "all items" slider (GLOBAL). */
   private Object dragging;
   private static final Object GLOBAL = new Object();

   public ItemScaleScreen(Screen parent) {
      super(Component.literal("Item Scale"));
      this.parent = parent;
   }

   private static List<Item> all;

   private static synchronized List<Item> allItems() {
      if (all == null) {
         all = BuiltInRegistries.ITEM.stream().filter(i -> i != Items.AIR).toList();
      }

      return all;
   }

   private void filter() {
      String q = this.query.trim().toLowerCase(Locale.ROOT);
      this.list = allItems().stream()
         .filter(i -> !this.onlyChanged || ItemScale.SIZES.containsKey(ItemScale.id(i)))
         .filter(i -> q.isEmpty() || ItemScale.id(i).contains(q.replace(' ', '_')) || new ItemStack(i).getHoverName().getString().toLowerCase(Locale.ROOT).contains(q))
         .toList();
      this.scroll = Math.max(0, Math.min(this.scroll, this.list.size() - this.rows));
   }

   @Override
   protected void init() {
      this.w = Math.min(this.width - 30, 340);
      this.x = (this.width - this.w) / 2;
      this.search = new EditBox(this.font, this.x + 1, 63, this.w - 92, 14, Component.literal("Search"));
      this.search.setMaxLength(40);
      this.search.setValue(this.query);
      this.search.setHint(Component.literal("Search an item… (e.g. totem, pearl)").withStyle(ChatFormatting.DARK_GRAY));
      this.search.setResponder(s -> {
         this.query = s;
         this.scroll = 0;
         this.filter();
      });
      this.addWidget(this.search);
      this.setFocused(this.search);
      this.top = 84;
      this.rows = Math.max(1, (this.height - 36 - this.top) / ROW);
      this.filter();
   }

   // --- slider maths -------------------------------------------------------------------------------

   private int sliderX() {
      return this.x + this.w - 150;
   }

   private static final int SLIDER_W = 104;

   private static float valueAt(double mx, int sx) {
      float k = (float)Math.max(0.0, Math.min(1.0, (mx - sx) / SLIDER_W));
      float v = MIN + (MAX - MIN) * k;
      return Math.round(v * 20.0F) / 20.0F;
   }

   private static int knob(float v, int sx) {
      return sx + Math.round((v - MIN) / (MAX - MIN) * SLIDER_W);
   }

   private void drawSlider(GuiGraphics ctx, int sx, int y, float v, boolean hot) {
      int accent = MenuTheme.accent() | 0xFF000000;
      ctx.fill(sx, y + 9, sx + SLIDER_W, y + 11, 0x50FFFFFF);
      int k = knob(v, sx);
      ctx.fill(sx, y + 9, k, y + 11, accent);
      int one = knob(1.0F, sx);
      ctx.fill(one, y + 7, one + 1, y + 13, 0x90FFFFFF);
      AstraScreen.round(ctx, k - 3, y + 5, 7, 10, hot ? 0xFFFFFFFF : accent);
      String text = String.format(Locale.ROOT, "%.2f×", v);
      ctx.drawString(this.font, text, sx + SLIDER_W + 8, y + 6, Math.abs(v - 1.0F) < 0.001F ? 0xFF9A96AA : 0xFFFFFFFF, false);
   }

   // --- input --------------------------------------------------------------------------------------

   @Override
   protected boolean onClick(AstraBaseScreen.Ptr click, boolean doubled) {
      if (click.button() == 0) {
         int sx = this.sliderX();
         // "all items"
         if (click.y() >= 40 && click.y() < 58 && click.x() >= sx - 6 && click.x() <= sx + SLIDER_W + 6) {
            this.dragging = GLOBAL;
            Effects.itemScaleGlobal = valueAt(click.x(), sx);
            return true;
         }

         // "only changed" filter
         if (click.y() >= 62 && click.y() < 78 && click.x() >= this.x + this.w - 86 && click.x() < this.x + this.w) {
            this.onlyChanged = !this.onlyChanged;
            this.scroll = 0;
            this.filter();
            return true;
         }

         int r = (int)((click.y() - this.top) / ROW);
         if (click.y() >= this.top && r < this.rows) {
            int i = this.scroll + r;
            if (i < this.list.size()) {
               Item item = this.list.get(i);
               int y = this.top + r * ROW;
               // reset (the ↺ at the right end)
               if (click.x() >= this.x + this.w - 18 && click.x() < this.x + this.w && click.y() >= y && click.y() < y + ROW) {
                  ItemScale.set(item, 1.0F);
                  this.filter();
                  return true;
               }

               if (click.x() >= sx - 6 && click.x() <= sx + SLIDER_W + 6) {
                  this.dragging = item;
                  ItemScale.set(item, valueAt(click.x(), sx));
                  return true;
               }
            }
         }

         if (click.y() >= this.height - 28 && click.y() < this.height - 10 && Math.abs(click.x() - this.width / 2.0) < 45.0) {
            this.onClose();
            return true;
         }
      }

      return super.onClick(click, doubled);
   }

   @Override
   protected boolean onDrag(AstraBaseScreen.Ptr click, double dx, double dy) {
      if (this.dragging == GLOBAL) {
         Effects.itemScaleGlobal = valueAt(click.x(), this.sliderX());
         return true;
      } else if (this.dragging instanceof Item item) {
         ItemScale.set(item, valueAt(click.x(), this.sliderX()));
         return true;
      }

      return super.onDrag(click, dx, dy);
   }

   @Override
   protected boolean onRelease(AstraBaseScreen.Ptr click) {
      if (this.dragging != null) {
         this.dragging = null;
         Effects.save();
         return true;
      }

      return super.onRelease(click);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double h, double v) {
      this.scroll = Math.max(0, Math.min(this.scroll - (int)Math.signum(v) * 3, this.list.size() - this.rows));
      return true;
   }

   @Override
   public void onClose() {
      Effects.save();
      this.minecraft.setScreen(this.parent);
   }

   // --- drawing ------------------------------------------------------------------------------------

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      AstraScreen.round(ctx, this.x - 10, 8, this.w + 20, this.height - 16, MenuTheme.panel());
      AstraScreen.outline(ctx, this.x - 10, 8, this.w + 20, this.height - 16, MenuTheme.edge());
      ctx.drawCenteredString(this.font, Component.literal("Item Scale").withStyle(ChatFormatting.BOLD), this.width / 2, 18, 0xFFFFFFFF);
      ctx.drawCenteredString(this.font, "How big dropped items are in the world", this.width / 2, 29, 0xFF9A96AA);
      // all items
      int sx = this.sliderX();
      ctx.drawString(this.font, "All items", this.x + 4, 45, 0xFFE6E3EF, false);
      this.drawSlider(ctx, sx, 40, Effects.itemScaleGlobal, this.dragging == GLOBAL);
      // search + filter
      AstraScreen.round(ctx, this.x, 62, this.w - 90, 16, 0x50000000);
      AstraScreen.outline(ctx, this.x, 62, this.w - 90, 16, MenuTheme.accent() | 0xFF000000);
      this.search.render(ctx, mx, my, delta);
      boolean fHover = my >= 62 && my < 78 && mx >= this.x + this.w - 86 && mx < this.x + this.w;
      MenuTheme.drawGlass(ctx, this.x + this.w - 86, 62, 86, 16, fHover, true, false);
      ctx.drawCenteredString(this.font, this.onlyChanged ? "Changed ✔" : "Only changed", this.x + this.w - 43, 66, this.onlyChanged ? MenuTheme.accent() | 0xFF000000 : 0xFFE6E3EF);
      // the list
      ctx.enableScissor(this.x - 4, this.top, this.x + this.w + 4, this.top + this.rows * ROW);
      for (int r = 0; r < this.rows; r++) {
         int i = this.scroll + r;
         if (i >= this.list.size()) {
            break;
         }

         Item item = this.list.get(i);
         int y = this.top + r * ROW;
         boolean hover = mx >= this.x && mx < this.x + this.w && my >= y && my < y + ROW;
         if (hover) {
            AstraScreen.round(ctx, this.x - 2, y, this.w + 4, ROW - 1, 0x22FFFFFF);
         }

         ItemStack stack = new ItemStack(item);
         ctx.renderItem(stack, this.x + 2, y + 3);
         String name = this.font.plainSubstrByWidth(stack.getHoverName().getString(), sx - this.x - 34);
         boolean changed = ItemScale.SIZES.containsKey(ItemScale.id(item));
         ctx.drawString(this.font, name, this.x + 24, y + 7, changed ? 0xFFFFFFFF : 0xFFC9C5D6, false);
         this.drawSlider(ctx, sx, y + 1, ItemScale.of(item), this.dragging == item);
         if (changed) {
            boolean rh = hover && mx >= this.x + this.w - 18;
            ctx.drawString(this.font, "↺", this.x + this.w - 12, y + 7, rh ? 0xFFFFFFFF : 0xFF9A96AA, false);
         }
      }

      ctx.disableScissor();
      if (this.list.size() > this.rows) {
         int trackH = this.rows * ROW;
         int barH = Math.max(12, trackH * this.rows / this.list.size());
         int barY = this.top + (trackH - barH) * this.scroll / Math.max(1, this.list.size() - this.rows);
         ctx.fill(this.x + this.w + 6, barY, this.x + this.w + 8, barY + barH, 0x80FFFFFF);
      }

      if (this.list.isEmpty()) {
         ctx.drawCenteredString(this.font, this.onlyChanged ? "No item has its own size yet" : "Nothing found", this.width / 2, this.top + 20, 0xFF9A96AA);
      }

      boolean back = my >= this.height - 28 && my < this.height - 10 && Math.abs(mx - this.width / 2.0) < 45.0;
      MenuTheme.drawGlass(ctx, this.width / 2 - 45, this.height - 28, 90, 18, back, true, false);
      ctx.drawCenteredString(this.font, "Done", this.width / 2, this.height - 23, 0xFFFFFFFF);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
