package com.astra.gui;

import com.astra.Category;
import com.astra.Group;
import com.astra.MenuTheme;
import com.astra.compat.AstraBaseScreen;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Module search (Ctrl+F or the ⌕ button): finds tabs, pieces and single settings and jumps there. */
final class ModuleSearch {
   record Entry(String label, String path, Group group, Category category) {
   }

   private int max = 10;
   private static final int ROW = 18;
   private static List<Entry> index;

   private final Font font;
   private EditBox field;
   private String query = "";
   private int selected;
   private boolean open;
   private List<Entry> results = List.of();
   private int bx;
   private int by;
   private int bw;
   // The ⌕ button in the tab row
   int buttonX = -1;
   int buttonY;

   ModuleSearch(Font font) {
      this.font = font;
   }

   boolean isOpen() {
      return this.open;
   }

   private static List<Entry> index(Font font) {
      if (index != null) {
         return index;
      }

      List<Entry> out = new ArrayList<>();
      Set<String> seen = new HashSet<>();
      for (Section s : Section.shown()) {
         for (Group g : s.groups) {
            String path = s.groups.size() > 1 ? s.label + " › " + g.displayName : s.label;
            if (seen.add(g.displayName + "|" + g)) {
               out.add(new Entry(g.displayName, s.label, g, null));
            }

            if (!g.isPanel()) {
               for (boolean diamond : new boolean[]{false, true}) {
                  for (Category c : g.categories(diamond)) {
                     if (!c.displayName.equalsIgnoreCase(g.displayName) && seen.add(c.displayName + "|" + g)) {
                        out.add(new Entry(c.displayName, path, g, c));
                     }
                  }
               }
            }

            if (g.isEffects()) {
               for (String label : EffectsPanel.rowLabels(font, g)) {
                  if (seen.add(label + "|" + g)) {
                     out.add(new Entry(label, path, g, null));
                  }
               }
            }
         }
      }

      index = out;
      return out;
   }

   void toggle(AstraScreen screen) {
      if (this.open) {
         this.close();
         screen.rebuild();
      } else {
         this.open = true;
         this.query = "";
         this.selected = 0;
         this.results = this.search("");
         screen.rebuild();
      }
   }

   void setQuery(String q) {
      if (this.field != null) {
         this.field.setValue(q);
      }
   }

   void close() {
      this.open = false;
      this.field = null;
   }

   /** Called from the screen's init: (re)creates the text field while open. */
   void init(AstraScreen screen, int width) {
      this.bw = Math.min(340, width - 40);
      this.bx = (width - this.bw) / 2;
      this.by = 34;
      this.max = Math.max(3, Math.min(10, (screen.height - this.by - 56) / ROW));
      if (!this.open) {
         this.field = null;
         return;
      }

      this.field = new EditBox(this.font, this.bx + 8, this.by + 22, this.bw - 16, 14, Component.literal("Search modules"));
      this.field.setMaxLength(40);
      this.field.setValue(this.query);
      this.field.setHint(Component.literal("Type: totem, sky, spotify, hitbox…").withStyle(ChatFormatting.DARK_GRAY));
      this.field.setResponder(s -> {
         this.query = s;
         this.selected = 0;
         this.results = this.search(s);
      });
      screen.addSearchField(this.field);
   }

   private List<Entry> search(String q) {
      List<Entry> all = index(this.font);
      String[] words = q.toLowerCase(Locale.ROOT).trim().split("\\s+");
      List<Entry> starts = new ArrayList<>();
      List<Entry> inLabel = new ArrayList<>();
      List<Entry> inPath = new ArrayList<>();
      for (Entry e : all) {
         String label = e.label().toLowerCase(Locale.ROOT);
         String both = label + " " + e.path().toLowerCase(Locale.ROOT);
         boolean ok = true;
         for (String w : words) {
            if (!w.isEmpty() && !both.contains(w)) {
               ok = false;
               break;
            }
         }

         if (!ok) {
            continue;
         }

         if (words[0].isEmpty()) {
            if (e.category() == null && e.group().displayName.equals(e.label())) {
               inLabel.add(e); // empty search: just the tabs
            }
         } else if (label.startsWith(words[0])) {
            starts.add(e);
         } else if (label.contains(words[0])) {
            inLabel.add(e);
         } else {
            inPath.add(e);
         }
      }

      List<Entry> out = new ArrayList<>(starts);
      out.addAll(inLabel);
      out.addAll(inPath);
      return out;
   }

   void renderButton(GuiGraphics ctx, int mx, int my) {
      if (this.buttonX < 0) {
         return;
      }

      boolean hover = mx >= this.buttonX && mx < this.buttonX + 18 && my >= this.buttonY && my < this.buttonY + 20;
      ctx.fill(this.buttonX, this.buttonY, this.buttonX + 18, this.buttonY + 20, this.open || hover ? MenuTheme.cardHover() : MenuTheme.card());
      ctx.renderItem(new ItemStack(net.minecraft.world.item.Items.SPYGLASS), this.buttonX + 1, this.buttonY + 2);
      if (hover && !this.open) {
         ctx.setTooltipForNextFrame(this.font, Component.literal("Search modules (Ctrl+F)"), mx, my);
      }
   }

   boolean overButton(double mx, double my) {
      return this.buttonX >= 0 && mx >= this.buttonX && mx < this.buttonX + 18 && my >= this.buttonY && my < this.buttonY + 20;
   }

   void render(GuiGraphics ctx, int mx, int my, int width, int height) {
      if (!this.open) {
         return;
      }

      ctx.fill(0, 0, width, height, 0x90000000);
      int shown = Math.min(this.max, this.results.size());
      int h = 44 + Math.max(1, shown) * ROW + 6;
      ctx.fill(this.bx, this.by, this.bx + this.bw, this.by + h, MenuTheme.panel() | 0xFF000000);
      ctx.fill(this.bx, this.by, this.bx + this.bw, this.by + 1, MenuTheme.accent());
      ctx.drawString(this.font, Component.literal("Search modules").withStyle(ChatFormatting.BOLD), this.bx + 8, this.by + 8, MenuTheme.text(), false);
      String hint = "↑↓ Enter · Esc";
      ctx.drawString(this.font, hint, this.bx + this.bw - 8 - this.font.width(hint), this.by + 8, MenuTheme.subtext(), false);
      if (this.field != null) {
         ctx.fill(this.bx + 6, this.by + 20, this.bx + this.bw - 6, this.by + 38, MenuTheme.card());
         this.field.render(ctx, mx, my, 0.0F);
      }

      int y = this.by + 44;
      if (shown == 0) {
         ctx.drawString(this.font, "Nothing found", this.bx + 10, y + 5, MenuTheme.subtext(), false);
      }

      for (int i = 0; i < shown; i++) {
         Entry e = this.results.get(i);
         boolean hover = mx >= this.bx && mx < this.bx + this.bw && my >= y && my < y + ROW;
         if (i == this.selected || hover) {
            ctx.fill(this.bx + 4, y, this.bx + this.bw - 4, y + ROW - 1, i == this.selected ? MenuTheme.cardHover() : MenuTheme.card());
         }

         ctx.renderItem(new ItemStack(e.group().icon()), this.bx + 8, y + 1);
         ctx.drawString(this.font, this.font.plainSubstrByWidth(e.label(), this.bw / 2), this.bx + 28, y + 5, -1, false);
         String path = this.font.plainSubstrByWidth(e.path(), this.bw / 2 - 40);
         ctx.drawString(this.font, path, this.bx + this.bw - 10 - this.font.width(path), y + 5, MenuTheme.subtext(), false);
         y += ROW;
      }
   }

   /** A click while open: the chosen entry, or null (click consumed either way). */
   Entry click(double mx, double my) {
      int y = this.by + 44;
      int shown = Math.min(this.max, this.results.size());
      if (mx >= this.bx && mx < this.bx + this.bw && my >= y && my < y + shown * ROW) {
         return this.results.get((int)((my - y) / ROW));
      }

      if (mx < this.bx || mx >= this.bx + this.bw || my < this.by || my >= y + Math.max(1, shown) * ROW + 6) {
         this.close();
      }

      return null;
   }

   /** Keys while open: arrows, Enter (returns the entry) and Esc. Typing goes to the field. */
   Entry key(AstraBaseScreen.Key input, boolean[] handled) {
      handled[0] = true;
      int n = Math.min(this.max, this.results.size());
      switch (input.key()) {
         case 256 -> this.close();
         case 264 -> this.selected = n == 0 ? 0 : (this.selected + 1) % n;
         case 265 -> this.selected = n == 0 ? 0 : (this.selected - 1 + n) % n;
         case 257, 335 -> {
            return n == 0 ? null : this.results.get(Math.min(this.selected, n - 1));
         }
         default -> handled[0] = false;
      }

      return null;
   }
}
