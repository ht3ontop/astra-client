package com.astra.gui;

import com.astra.ItemTextures;
import com.astra.compat.AstraBaseScreen;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

public class ItemPickScreen extends AstraBaseScreen {
   private static final int SLOT = 22;
   private final Screen parent;
   private final Consumer<ItemTextures.Entry> onPick;
   private EditBox search;
   private String query = "";
   private List<ItemTextures.Entry> list = List.of();
   private int gx;
   private int gy;
   private int cols;
   private int rows;
   private int scroll;
   private final Glide glide = new Glide();
   /** The grid's scroll as drawn this frame, in pixels. */
   private int drawn;


   /** Where the list comes from: items with textures to edit (default) or every item in the game. */
   private java.util.function.Supplier<List<ItemTextures.Entry>> source = ItemTextures::everything;

   public ItemPickScreen(Screen parent, Consumer<ItemTextures.Entry> onPick) {
      super(Component.literal("Pick an item"));
      this.parent = parent;
      this.onPick = onPick;
   }

   private java.util.function.Predicate<net.minecraft.world.item.Item> marked = i -> false;
   private String titleText = "pick the item to animate";
   private String doneText = "Cancel";

   /** A multi-pick screen: picked items get a green frame, the title and button text change. */
   public ItemPickScreen marking(java.util.function.Predicate<net.minecraft.world.item.Item> marked, String title, String done) {
      this.marked = marked;
      this.titleText = title;
      this.doneText = done;
      return this;
   }

   /** Every item in the game (tools, potions, food…), not only the ones with editable textures. */
   public ItemPickScreen allItems() {
      this.source = ItemPickScreen::registryItems;
      return this;
   }

   private static List<ItemTextures.Entry> registry;

   private static synchronized List<ItemTextures.Entry> registryItems() {
      if (registry == null) {
         registry = net.minecraft.core.registries.BuiltInRegistries.ITEM.stream()
            .filter(i -> i != net.minecraft.world.item.Items.AIR)
            .map(i -> {
               String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i).getPath();
               return new ItemTextures.Entry(id, "item/" + id, i);
            })
            .toList();
      }

      return registry;
   }

   private void filter() {
      String q = this.query.trim().toLowerCase(Locale.ROOT);
      this.list = this.source.get()
         .stream()
         .filter(e -> q.isEmpty() || ItemTextures.searchName(e).contains(q) || e.id().replace('_', ' ').contains(q) || e.id().contains(q))
         .toList();
      int total = (this.list.size() + this.cols - 1) / Math.max(1, this.cols);
      this.scroll = Math.max(0, Math.min(this.scroll, total - this.rows));
   }

   @Override
   protected void init() {
      int w = Math.min(this.width - 40, 272);
      this.gx = (this.width - w) / 2;
      this.search = new EditBox(this.font, this.gx + 1, 41, w - 2, 14, Component.literal("Search"));
      this.search.setMaxLength(40);
      if (com.astra.gui.lab.Lab.on()) {
         // the rounded field is drawn by Astra: no frame of its own, text in the middle of it
         this.search.setBordered(false);
         LabFields.mark(this.search);
         this.search.setX(this.gx + 5);
         this.search.setY(44);
      }

      this.search.setValue(this.query);
      this.search.setHint(Component.literal("Search any item or block... (e.g. golden apple)").withStyle(ChatFormatting.DARK_GRAY));
      this.search.setResponder(s -> {
         this.query = s;
         this.scroll = 0;
         this.glide.jump(0);
         this.filter();
      });
      this.addWidget(this.search);
      this.setFocused(this.search);
      this.gy = 62;
      this.cols = Math.max(1, (w - 6) / 22);
      this.rows = Math.max(1, (this.height - 40 - this.gy) / 22);
      this.filter();
   }

   private ItemTextures.Entry at(double mx, double my) {
      if (!(mx < this.gx) && !(my < this.gy)) {
         int c = (int)((mx - this.gx) / 22.0);
         int r = (int)((my - this.gy + this.drawn) / 22.0);
         if (c < this.cols && my < this.gy + this.rows * 22) {
            int i = r * this.cols + c;
            return i < this.list.size() ? this.list.get(i) : null;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   @Override
   protected boolean onClick(AstraBaseScreen.Ptr click, boolean doubled) {
      if (click.button() == 0) {
         ItemTextures.Entry e = this.at(click.x(), click.y());
         if (e != null) {
            this.onPick.accept(e);
            return true;
         }

         if (click.y() >= this.height - 30 && click.y() < this.height - 12 && Math.abs(click.x() - this.width / 2.0) < 45.0) {
            this.onClose();
            return true;
         }
      }

      return super.onClick(click, doubled);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double h, double v) {
      int total = (this.list.size() + this.cols - 1) / this.cols;
      this.scroll = Math.max(0, Math.min(this.scroll - (int)Math.signum(v) * 2, total - this.rows));
      return true;
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      // Smooth scrolling: the item rows glide; at() uses the same drawn place.
      this.drawn = this.glide.follow(this.scroll * 22);
      if (com.astra.gui.lab.Lab.on()) {
         this.renderLab(ctx, mx, my, delta);
         return;
      }

      double time = Util.getMillis() / 1000.0;
      AstraScreen.round(ctx, 6, 6, this.width - 12, this.height - 12, com.astra.MenuTheme.panel());
      AstraScreen.outline(ctx, 6, 6, this.width - 12, this.height - 12, com.astra.MenuTheme.edge());
      Component title = Component.literal(this.titleText.equals("pick the item to animate") ? "✦ New animation " : "✦ Items ")
         .setStyle(Style.EMPTY.withBold(true).withColor(AstraScreen.accent(time * 0.15) & 16777215))
         .append(Component.literal("— " + this.titleText).setStyle(Style.EMPTY.withBold(false).withColor(13222364)));
      ctx.drawCenteredString(this.font, title, this.width / 2, 18, -1);
      AstraScreen.round(ctx, this.gx, 40, this.search.getWidth() + 2, 16, 1342177280);
      AstraScreen.outline(ctx, this.gx, 40, this.search.getWidth() + 2, 16, AstraScreen.accent(time * 0.2));
      this.search.render(ctx, mx, my, delta);
      ItemTextures.Entry hov = this.at(mx, my);
      ctx.enableScissor(this.gx - 2, this.gy, this.gx + this.cols * 22 + 2, this.gy + this.rows * 22);

      for (int r = 0; r <= this.rows; r++) {
         for (int c = 0; c < this.cols; c++) {
            int i = (this.drawn / 22 + r) * this.cols + c;
            if (i >= this.list.size()) {
               break;
            }

            ItemTextures.Entry e = this.list.get(i);
            int sx = this.gx + c * 22;
            int sy = this.gy + (this.drawn / 22 + r) * 22 - this.drawn;
            AstraScreen.round(ctx, sx, sy, 20, 20, e == hov ? -14542033 : -15264993);
            AstraScreen.outline(ctx, sx, sy, 20, 20, e == hov ? -1 : -13884103);
            if (this.marked.test(e.item())) {
               AstraScreen.outline(ctx, sx, sy, 20, 20, 0xFF55FF55);
               AstraScreen.outline(ctx, sx + 1, sy + 1, 18, 18, 0xFF55FF55);
            }

            ctx.renderItem(new ItemStack(e.item()), sx + 2, sy + 2);
         }
      }

      ctx.disableScissor();
      boolean back = my >= this.height - 30 && my < this.height - 12 && Math.abs(mx - this.width / 2.0) < 45.0;
      AstraScreen.round(ctx, this.width / 2 - 45, this.height - 30, 90, 18, back ? -14542033 : -15264993);
      AstraScreen.outline(ctx, this.width / 2 - 45, this.height - 30, 90, 18, back ? -1 : -13884103);
      ctx.drawCenteredString(this.font, this.doneText, this.width / 2, this.height - 25, -1);
      if (hov != null) {
         ctx.setTooltipForNextFrame(this.font, new ItemStack(hov.item()).getHoverName(), mx, my);
      }
   }

   private final long openedAt = System.currentTimeMillis();

   /** Glass / Graphite: one window, a rounded search field, rounded item slots that light up under the mouse. */
   private void renderLab(GuiGraphics ctx, int mx, int my, float delta) {
      LabUi.frame();
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      float k = LabUi.ease((System.currentTimeMillis() - this.openedAt) / 300.0F);
      ItemTextures.Entry hov = this.at(mx, my);
      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.alpha(k);
      LabUi.window(6.0F, 6.0F, this.width - 12.0F, this.height - 12.0F);
      String head = this.titleText.equals("pick the item to animate") ? "New animation" : "Items";
      LabUi.heading(this.width / 2.0F, 20.0F, head, this.titleText.substring(0, 1).toUpperCase() + this.titleText.substring(1));
      LabUi.field(this.gx - 3.0F, 38.0F, this.search.getWidth() + 8.0F, 20.0F, this.search.isFocused());
      com.astra.gui.lab.Lab.clip(this.gx - 2, this.gy, this.cols * 22 + 4, this.rows * 22);
      for (int r = 0; r <= this.rows; r++) {
         for (int c = 0; c < this.cols; c++) {
            int i = (this.drawn / 22 + r) * this.cols + c;
            if (i >= this.list.size()) {
               break;
            }

            ItemTextures.Entry e = this.list.get(i);
            int sx = this.gx + c * 22;
            int sy = this.gy + (this.drawn / 22 + r) * 22 - this.drawn;
            boolean on = e == hov;
            boolean marked = this.marked.test(e.item());
            com.astra.gui.lab.Lab.rect(sx, sy, 20.0F, 20.0F, 6.0F, on ? d.cardHover : d.card, on ? d.cardHover : d.cardLow);
            com.astra.gui.lab.Lab.border(sx, sy, 20.0F, 20.0F, 6.0F, marked ? 1.5F : 1.0F, marked ? 0xFF55FF55 : on ? d.accent : d.cardLine, marked ? 0xB055FF55 : on ? com.astra.gui.lab.Lab.fade(d.accent, 0.5F) : d.cardLineLow);
         }
      }

      com.astra.gui.lab.Lab.unclip();
      LabUi.button("itempick-done", this.doneText, null, this.width / 2.0F - 45.0F, this.height - 31.0F, 90.0F, 18.0F, mx, my, false);
      com.astra.gui.lab.Lab.end();
      this.search.render(ctx, mx, my, delta);
      ctx.enableScissor(this.gx - 2, this.gy, this.gx + this.cols * 22 + 2, this.gy + this.rows * 22);
      for (int r = 0; r <= this.rows; r++) {
         for (int c = 0; c < this.cols; c++) {
            int i = (this.drawn / 22 + r) * this.cols + c;
            if (i >= this.list.size()) {
               break;
            }

            ctx.renderItem(new ItemStack(this.list.get(i).item()), this.gx + c * 22 + 2, this.gy + (this.drawn / 22 + r) * 22 - this.drawn + 2);
         }
      }

      ctx.disableScissor();

      if (hov != null) {
         ctx.setTooltipForNextFrame(this.font, new ItemStack(hov.item()).getHoverName(), mx, my);
      }
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
