package com.astra.gui;

import com.astra.Group;
import com.astra.MenuTheme;
import com.astra.studio.cosmetic.Cosmetics;
import com.astra.studio.cosmetic.MediaCosmetics;
import com.astra.studio.preview.CardPreview;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Util;

/**
 * Wardrobe › More Cosmetics: the studio cosmetics of one slot (hats, capes and wings, tails, companions, auras)
 * as cards with a turning 3D preview. A click puts it on, a second click takes it off. The locked ones need Astra+.
 */
final class StudioCosmeticsPanel extends PanelBase {
   private static final int CW = 74;
   private static final int CH = 86;
   private final Cosmetics.Slot slot;
   private int scroll;
   private final Glide glide = new Glide();

   private long lockedAt;

   StudioCosmeticsPanel(AstraScreen screen, Font font, Group group) {
      super(screen, font);
      this.slot = slotOf(group);
   }

   static Cosmetics.Slot slotOf(Group g) {
      return switch (g) {
         case STUDIO_HEAD -> Cosmetics.Slot.HEAD;
         case STUDIO_FACE -> Cosmetics.Slot.FACE;
         case STUDIO_TAIL -> Cosmetics.Slot.TAIL;
         case STUDIO_PET -> Cosmetics.Slot.PET;
         case STUDIO_AURA -> Cosmetics.Slot.AURA;
         default -> Cosmetics.Slot.BACK;
      };
   }

   /** The name of what is worn in this slot, "None" when nothing. */
   static String worn(Group g) {
      try {
         Cosmetics.Def d = Cosmetics.byId(Cosmetics.selectedId(slotOf(g)));
         return d == null ? "None" : d.en();
      } catch (RuntimeException e) {
         return "None";
      }
   }

   private List<Cosmetics.Def> list() {
      return Cosmetics.of(this.slot);
   }

   private int cols() {
      return Math.max(1, (this.w + 6) / (CW + 6));
   }

   private int rowsShown() {
      return Math.max(1, (this.bottom - (this.y + 30)) / (CH + 6));
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      List<Cosmetics.Def> all = this.list();
      int cols = this.cols();
      int rows = (all.size() + 1 + cols - 1) / cols;
      this.scroll = Math.max(0, Math.min(this.scroll, rows - this.rowsShown()));
      String head = all.size() + " to pick · click to wear, click again to take off" + (rows > this.rowsShown() ? " · scroll for more" : "");
      boolean lockNote = Util.getMillis() - this.lockedAt < 2500L;
      this.text(ctx, this.fit(lockNote ? "This one comes with Astra+" : head, this.w), this.x, this.y + 2, lockNote ? 0xFFFFD25C : MenuTheme.subtext());
      String picked = Cosmetics.selectedId(this.slot);
      float time = Util.getMillis() / 1000.0F;
      int top = this.y + 18;
      // Smooth scrolling: card rows glide; drawing and clicks are cut at the grid's edges.
      int drawn = this.beginList(ctx, this.glide, this.scroll, CH + 6, top - 2, this.bottom);
      int first = drawn / (CH + 6);
      for (int r = 0; r < this.rowsShown() + 2; r++) {
         for (int c = 0; c < cols; c++) {
            int i = (first + r) * cols + c;
            if (i > all.size()) {
               break;
            }

            int x = this.x + c * (CW + 6);
            int y = top + (first + r) * (CH + 6) - drawn;
            if (y > this.bottom) {
               break;
            }

            Cosmetics.Def def = i == 0 ? null : all.get(i - 1);
            boolean sel = def == null ? picked == null || picked.isEmpty() : def.id().equals(picked);
            boolean hov = over(mx, my, x, y, CW, CH) && this.inList(my);

            roundBox(ctx, x, y, CW, CH, hov ? MenuTheme.cardHover() : MenuTheme.card());
            // the card preview stage every style and cosmetic card shares (docs/previews.md)
            CardPreview.stage(ctx, x + 3, y + 3, CW - 6, CH - 19, hov ? 1.0F : 0.0F, sel, MenuTheme.accent(), true);
            if (def == null) {
               ctx.drawCenteredString(this.font, "✕", x + CW / 2, y + 30, MenuTheme.subtext());
               if (com.astra.gui.lab.Lab.on()) {
               this.textCentered(ctx, "None", x + CW / 2 - this.font.width("None") / 2, x + CW / 2.0F, y + CH - 13, MenuTheme.text());
            } else {
               ctx.drawCenteredString(this.font, "None", x + CW / 2, y + CH - 13, MenuTheme.text());
            }
            } else {
               int bx1 = Math.max(x + 3, this.x);
               int by1 = Math.max(y + 3, top);
               int bx2 = x + CW - 3;
               int by2 = Math.min(y + CH - 16, this.bottom);
               if (by2 > by1 + 4) {
                  ctx.enableScissor(bx1, by1, bx2, by2);
                  try {
                     // only the cosmetic, from the camera every cosmetic card shares
                     CardPreview.cosmetic(ctx, def, x + 3, y + 3, CW - 6, CH - 19, time, i);
                  } catch (RuntimeException e) {
                     // a preview that can't draw still leaves its card
                  }
                  ctx.disableScissor();
               }

               String name = this.fit(def.en(), CW - 6);
               if (com.astra.gui.lab.Lab.on()) {
               this.textCentered(ctx, name, x + CW / 2 - this.font.width(name) / 2, x + CW / 2.0F, y + CH - 13, sel ? 0xFFFFFFFF : MenuTheme.text());
            } else {
               ctx.drawCenteredString(this.font, name, x + CW / 2, y + CH - 13, sel ? 0xFFFFFFFF : MenuTheme.text());
            }
               if (MediaCosmetics.locked(def)) {
                  roundBox(ctx, x + 3, y + 3, 34, 11, 0xC0101014);
                  this.text(ctx, "Astra+", x + 5, y + 5, 0xFFFFD25C);
               }
            }

            outlineBox(ctx, x, y, CW, CH, sel ? MenuTheme.accent() | 0xFF000000 : (hov ? 0x50FFFFFF : 0x20FFFFFF));
            if (my < this.bottom && y + CH > top) {
               Cosmetics.Def d = def;
               this.hit(x, Math.max(y, top), CW, Math.min(y + CH, this.bottom) - Math.max(y, top), () -> this.pick(d));
            }
         }
      }

      this.endList(ctx);
   }

   private void pick(Cosmetics.Def def) {
      if (def == null) {
         String id = Cosmetics.selectedId(this.slot);
         Cosmetics.Def on = Cosmetics.byId(id);
         if (on != null) {
            Cosmetics.toggle(on);
         }
      } else if (MediaCosmetics.locked(def)) {
         this.lockedAt = Util.getMillis();
      } else {
         Cosmetics.toggle(def);
      }
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      this.scroll = Math.max(0, this.scroll - (int)Math.signum(amount));
      return true;
   }

   static boolean backCovers() {
      return com.astra.Cosmetics.studioBackCovers();
   }
}
