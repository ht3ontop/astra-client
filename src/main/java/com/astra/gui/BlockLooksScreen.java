package com.astra.gui;

import com.astra.BlockDrawings;
import com.astra.ItemTextures;
import com.astra.AstraClient;
import com.astra.Variant;
import com.astra.compat.AstraBaseScreen;
import com.mojang.blaze3d.platform.NativeImage;
import com.astra.compat.Gui;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

public class BlockLooksScreen extends AstraBaseScreen {
   private static final int CARD_W = 64;
   private static final int CARD_H = 76;
   private static final int GAP = 6;
   private final AstraScreen parent;
   private final ItemTextures.Entry block;
   private final List<BlockLooksScreen.Card> cards = new ArrayList<>();
   private final List<BlockLooksScreen.Btn> buttons = new ArrayList<>();
   private String picked;
   private boolean confirmDelete;
   private int gridX;
   private int gridY;
   private int cols;
   private int rows;
   private int scroll;
   private Component status = Component.empty();

   public BlockLooksScreen(AstraScreen parent, ItemTextures.Entry block) {
      super(Component.literal("Blocks"));
      this.parent = parent;
      this.block = block;
      this.loadCards();
   }

   private void loadCards() {
      this.cards.clear();
      this.picked = BlockDrawings.picked(this.block.id());
      String topKey = this.topFace();

      try {
         NativeImage main = ItemTextures.loadVanilla(this.block);
         NativeImage top = null;

         for (ItemTextures.Face f : ItemTextures.faces(this.block)) {
            if (f.key().equals(topKey) && f.texture() != null) {
               byte[] b = Variant.readVanillaAsset("textures/" + f.texture());
               if (b != null) {
                  top = NativeImage.read(b);
               }
            }
         }

         this.cards.add(card(null, main, top));
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't load {} for its page", this.block.id(), e);
         this.cards.add(new BlockLooksScreen.Card(null, new int[0], 0, 0, null, 0, 0));
      }

      for (String n : BlockDrawings.list(this.block.id())) {
         try {
            this.cards.add(card(n, BlockDrawings.load(this.block.id(), n), topKey == null ? null : BlockDrawings.loadFace(this.block.id(), n, topKey)));
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't load block drawing {}", n, e);
         }
      }
   }

   private String topFace() {
      for (ItemTextures.Face f : ItemTextures.faces(this.block)) {
         if (f.key().equals("top")) {
            return "top";
         }
      }

      return null;
   }

   private static BlockLooksScreen.Card card(String name, NativeImage main, NativeImage top) {
      int[] m = null;
      int[] t = null;
      int mw = 0;
      int mh = 0;
      int tw = 0;
      int th = 0;
      if (main != null) {
         mw = main.getWidth();
         mh = Math.min(mw, main.getHeight());
         m = new int[mw * mh];

         for (int y = 0; y < mh; y++) {
            for (int x = 0; x < mw; x++) {
               m[y * mw + x] = Gui.px(main, x, y);
            }
         }

         main.close();
      }

      if (top != null) {
         tw = top.getWidth();
         th = Math.min(tw, top.getHeight());
         t = new int[tw * th];

         for (int y = 0; y < th; y++) {
            for (int x = 0; x < tw; x++) {
               t[y * tw + x] = Gui.px(top, x, y);
            }
         }

         top.close();
      }

      return new BlockLooksScreen.Card(name, m == null ? new int[0] : m, mw, mh, t, tw, th);
   }

   @Override
   protected void init() {
      this.buttons.clear();
      this.gridX = 18;
      this.gridY = 46;
      this.cols = Math.max(1, (this.width - 36 + 6) / 70);
      this.rows = Math.max(1, (this.height - 46 - 40) / 82);
      this.scroll = Math.max(0, Math.min(this.scroll, (this.cards.size() + this.cols - 1) / this.cols - this.rows));
      int by = this.height - 30;
      int bw = 90;
      int x = 18;
      this.buttons.add(new BlockLooksScreen.Btn(x, by, bw, 18, "✎ Draw new", this::drawNew, true));
      x += bw + 4;
      this.buttons.add(new BlockLooksScreen.Btn(x, by, bw, 18, "Edit", this::edit, this.picked != null));
      x += bw + 4;
      this.buttons.add(new BlockLooksScreen.Btn(x, by, bw + 20, 18, this.confirmDelete ? "Click to delete!" : "Delete", this::delete, this.picked != null));
      this.buttons.add(new BlockLooksScreen.Btn(this.width - 18 - bw, by, bw, 18, "✔ Done", this::onClose, true));
   }

   private void drawNew() {
      NativeImage start = null;

      try {
         start = ItemTextures.loadVanilla(this.block);
         if (start != null) {
            start = PreviewImages.firstFrame(start);
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't load {} to draw on", this.block.id(), e);
      }

      this.minecraft.setScreen(DrawScreen.forBlock(this, this.parent, this.block, start, null));
   }

   private void edit() {
      if (this.picked != null) {
         NativeImage start = null;

         try {
            start = BlockDrawings.load(this.block.id(), this.picked);
            if (start != null && BlockDrawings.frameTime(this.block.id(), this.picked) <= 0) {
               start = PreviewImages.firstFrame(start);
            }
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't load {} to edit", this.picked, e);
         }

         this.minecraft.setScreen(DrawScreen.forBlock(this, this.parent, this.block, start, this.picked));
      }
   }

   private void delete() {
      if (this.picked != null) {
         if (!this.confirmDelete) {
            this.confirmDelete = true;
         } else {
            this.confirmDelete = false;

            try {
               BlockDrawings.delete(this.block.id(), this.picked);
               this.status = Component.literal("Deleted '" + this.picked + "'").withStyle(ChatFormatting.GRAY);
            } catch (Exception e) {
               this.status = Component.literal("Couldn't delete: " + e.getMessage()).withStyle(ChatFormatting.RED);
            }

            this.loadCards();
            this.parent.onBlockChanged(this.block);
         }
      }
   }

   void onSaved(String name) {
      BlockDrawings.pick(this.block.id(), name);
      this.loadCards();
      this.status = Component.literal("✔ Saved '" + name + "' — press Apply to equip").setStyle(Style.EMPTY.withColor(7332768));
      this.parent.onBlockChanged(this.block);
   }

   void onDeleted(String name) {
      this.loadCards();
      this.status = Component.literal("Deleted '" + name + "'").withStyle(ChatFormatting.GRAY);
      this.parent.onBlockChanged(this.block);
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }

   private int cardAt(double mx, double my) {
      if (!(mx < this.gridX) && !(my < this.gridY)) {
         int c = (int)((mx - this.gridX) / 70.0);
         int r = (int)((my - this.gridY) / 82.0);
         if (c < this.cols && r < this.rows) {
            if (!((mx - this.gridX) % 70.0 >= 64.0) && !((my - this.gridY) % 82.0 >= 76.0)) {
               int i = (this.scroll + r) * this.cols + c;
               return i < this.cards.size() ? i : -1;
            } else {
               return -1;
            }
         } else {
            return -1;
         }
      } else {
         return -1;
      }
   }

   @Override
   protected boolean onClick(AstraBaseScreen.Ptr click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      if (click.button() == 0) {
         for (BlockLooksScreen.Btn b : this.buttons) {
            if (b.contains(mx, my)) {
               if (b.enabled()) {
                  if (!b.label().startsWith("Click to delete") && !b.label().equals("Delete")) {
                     this.confirmDelete = false;
                  }

                  b.action().run();
                  if (this.minecraft.screen == this) {
                     this.rebuildWidgets();
                  }
               }

               return true;
            }
         }

         int i = this.cardAt(mx, my);
         if (i >= 0) {
            String n = this.cards.get(i).name();
            BlockDrawings.pick(this.block.id(), n);
            this.picked = n;
            this.confirmDelete = false;
            this.parent.onBlockChanged(this.block);
            this.status = Component.literal(n == null ? "Default picked — press Apply" : "'" + n + "' picked — press Apply")
               .withStyle(ChatFormatting.GRAY);
            if (doubled && n != null) {
               this.edit();
            } else {
               this.rebuildWidgets();
            }

            return true;
         }
      }

      return super.onClick(click, doubled);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double h, double v) {
      int total = (this.cards.size() + this.cols - 1) / this.cols;
      this.scroll = Math.max(0, Math.min(this.scroll - (int)Math.signum(v), total - this.rows));
      return true;
   }

   @Override
   public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
      super.render(ctx, mouseX, mouseY, delta);
      double time = Util.getMillis() / 1000.0;
      AstraScreen.round(ctx, 6, 6, this.width - 12, this.height - 12, com.astra.MenuTheme.panel());
      AstraScreen.outline(ctx, 6, 6, this.width - 12, this.height - 12, com.astra.MenuTheme.edge());
      ctx.renderItem(new ItemStack(this.block.item()), 16, 14);
      Component title = Component.literal("Blocks › ")
         .setStyle(Style.EMPTY.withBold(true).withColor(AstraScreen.accent(time * 0.15) & 16777215))
         .append(
            Component.literal(new ItemStack(this.block.item()).getHoverName().getString()).setStyle(Style.EMPTY.withColor(16777215))
         );
      ctx.drawString(this.font, title, 38, 14, -1, true);
      Component sub = this.status.getString().isEmpty()
         ? Component.literal("Pick a look, then press Apply · double-click a drawing to edit it").withStyle(ChatFormatting.DARK_GRAY)
         : this.status;
      ctx.drawString(this.font, Language.getInstance().getVisualOrder(this.font.substrByWidth(sub, this.width - 60)), 38, 26, -1, false);
      int hovered = this.cardAt(mouseX, mouseY);

      for (int r = 0; r < this.rows; r++) {
         for (int c = 0; c < this.cols; c++) {
            int i = (this.scroll + r) * this.cols + c;
            if (i >= this.cards.size()) {
               break;
            }

            BlockLooksScreen.Card card = this.cards.get(i);
            int x = this.gridX + c * 70;
            int y = this.gridY + r * 82;
            boolean sel = card.name() == null ? this.picked == null : card.name().equals(this.picked);
            AstraScreen.round(ctx, x, y, 64, 76, sel ? -12964779 : (i == hovered ? -14542033 : -15264993));
            AstraScreen.outline(ctx, x, y, 64, 76, sel ? AstraScreen.accent(time * 0.2) : (i == hovered ? -1 : -13884103));
            drawPixels(ctx, card.main(), card.mw(), card.mh(), x + 8, y + 6, 48);
            if (card.top() != null) {
               AstraScreen.outline(ctx, x + 64 - 23, y + 3, 20, 20, -1);
               drawPixels(ctx, card.top(), card.tw(), card.th(), x + 64 - 22, y + 4, 18);
            }

            String label = card.name() == null ? "Default" : card.name();
            ctx.drawCenteredString(this.font, this.font.plainSubstrByWidth(label, 58), x + 32, y + 58, sel ? -1 : com.astra.MenuTheme.subtext());
            if (sel) {
               ctx.drawString(this.font, "✔", x + 4, y + 3, -9444448, true);
            }
         }
      }

      for (BlockLooksScreen.Btn b : this.buttons) {
         boolean hov = b.enabled() && b.contains(mouseX, mouseY);
         boolean main = b.label().startsWith("✔");
         if (main) {
            ctx.fillGradient(b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), AstraScreen.accent(time * 0.15), AstraScreen.accent(time * 0.15 + 0.33));
         } else {
            AstraScreen.round(ctx, b.x(), b.y(), b.w(), b.h(), hov ? -14542033 : -15264993);
         }

         AstraScreen.outline(ctx, b.x(), b.y(), b.w(), b.h(), hov ? -1 : -13884103);
         ctx.drawCenteredString(
            this.font,
            b.label(),
            b.x() + b.w() / 2,
            b.y() + (b.h() - 8) / 2,
            !b.enabled() ? -10857368 : (b.label().startsWith("Click to delete") ? -38037 : -1)
         );
      }
   }

   private static void drawPixels(GuiGraphics ctx, int[] px, int w, int h, int x0, int y0, int size) {
      if (w != 0 && h != 0) {
         for (int sy = 0; sy < h; sy++) {
            for (int sx = 0; sx < w; sx++) {
               int c = px[sy * w + sx];
               if (c >>> 24 != 0) {
                  ctx.fill(x0 + sx * size / w, y0 + sy * size / h, x0 + (sx + 1) * size / w, y0 + (sy + 1) * size / h, c);
               }
            }
         }
      }
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   private record Btn(int x, int y, int w, int h, String label, Runnable action, boolean enabled) {
      boolean contains(double mx, double my) {
         return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
      }
   }

   private record Card(String name, int[] main, int mw, int mh, int[] top, int tw, int th) {
   }
}
