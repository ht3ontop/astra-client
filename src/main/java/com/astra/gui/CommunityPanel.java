package com.astra.gui;

import com.astra.Community;
import com.astra.MenuTheme;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.resources.Identifier;

/**
 * Profiles › Community: everyone's published setups as cards (name, who made it, description,
 * likes and how often it was used). Sort by Popular / New / Most used, search, like, and "Use"
 * puts the whole setup on (look + module settings). Your own (and, for admins, any) can be removed.
 */
final class CommunityPanel extends PanelBase {
   private final String kind;
   private int sort;
   private String query = "";
   private List<Community.Entry> entries;
   private String error;
   private boolean loading;
   private long loadedAt;
   private String loadedFor = "";
   private EditBox search;
   private int scroll;
   private final Glide glide = new Glide();
   private String message = "";

   CommunityPanel(AstraScreen screen, Font font) {
      this(screen, font, Community.PROFILE);
   }

   CommunityPanel(AstraScreen screen, Font font, String kind) {
      super(screen, font);
      this.kind = kind;
   }

   private boolean combos() {
      return Community.COMBO.equals(this.kind);
   }

   @Override
   protected void init() {
      int sw = Math.min(150, this.w / 3);
      this.search = this.field(this.x + this.w - sw, this.y + 20, sw, "Search…", query, 32);
      this.search.setResponder(s -> {
         this.query = s;
         this.reload(false);
      });
      this.reload(false);
   }

   private void reload(boolean force) {
      String key = sort + "|" + query;
      if (!force && key.equals(loadedFor) && System.currentTimeMillis() - loadedAt < 30000L) {
         return;
      }
      loadedFor = key;
      loadedAt = System.currentTimeMillis();
      loading = true;
      Community.list(this.kind, Community.SORTS[sort], query).whenComplete((list, err) -> Minecraft.getInstance().execute(() -> {
         if (!key.equals(loadedFor)) {
            return;
         }
         loading = false;
         if (err != null) {
            Throwable t = err.getCause() != null ? err.getCause() : err;
            error = t.getMessage();
         } else {
            error = null;
            entries = list;
         }
      }));
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      int top = this.y + 20;
      for (int i = 0; i < Community.SORTS.length; i++) {
         int s = i;
         int bw = this.buttonWidth(Community.SORT_NAMES[i]);
         int bx = this.x + sortX(i);
         this.button(ctx, bx, top, bw, 16, Community.SORT_NAMES[i], mx, my, i == sort, () -> {
            sort = s;
            this.scroll = 0;
            this.glide.jump(0);
            this.reload(true);
         });
      }
      if (!this.message.isEmpty()) {
         this.text(ctx, this.fit(this.message, this.w), this.x, this.bottom - 9, this.message.startsWith("✔") ? 0xFF7CE38B : 0xFFFF6B6B);
      }

      int gy = top + 22;
      List<Community.Entry> list = entries;
      if (list == null || list.isEmpty()) {
         String t = error != null ? "✖ " + error : loading ? "Loading…" : query.isEmpty()
            ? (this.combos() ? "No shared combos yet. Under My combos, press Share next to one of yours."
               : "Nothing public yet. Under My profiles, press Publish next to one of your setups.")
            : (this.combos() ? "No combo" : "No profile") + " matches \"" + query + "\".";
         this.text(ctx, this.fit(t, this.w), this.x, gy + 4, MenuTheme.subtext());
         return;
      }

      int cw = 150;
      int ch = 66;
      int cols = Math.max(1, (this.w + 6) / (cw + 6));
      cw = (this.w + 6) / cols - 6;
      int rows = (list.size() + cols - 1) / cols;
      int visible = Math.max(1, (this.bottom - 12 - gy) / (ch + 6));
      this.scroll = Math.max(0, Math.min(this.scroll, rows - visible));
      boolean admin = com.astra.Vip.admin();
      // Smooth scrolling: card rows glide, cut off at the edges of the grid.
      int drawn = this.beginList(ctx, this.glide, this.scroll, ch + 6, gy, gy + visible * (ch + 6));
      for (int i = drawn / (ch + 6) * cols; i < list.size(); i++) {
         Community.Entry e = list.get(i);
         int cx = this.x + i % cols * (cw + 6);
         int cy = gy + i / cols * (ch + 6) - drawn;
         if (cy >= gy + visible * (ch + 6)) {
            break;
         }
         this.card(ctx, e, cx, cy, cw, ch, mx, my, admin);
      }
      this.endList(ctx);
      if (rows > visible) {
         String more = (this.scroll + 1) + "/" + (rows - visible + 1) + "  (scroll)";
         this.text(ctx, more, this.x + this.w - this.font.width(more), this.bottom - 9, MenuTheme.subtext());
      }
   }

   private int sortX(int i) {
      int x = 0;
      for (int k = 0; k < i; k++) {
         x += this.buttonWidth(Community.SORT_NAMES[k]) + 4;
      }
      return x;
   }

   private void card(GuiGraphics ctx, Community.Entry e, int x, int y, int w, int h, int mx, int my, boolean admin) {
      boolean hover = over(mx, my, x, y, w, h);
      roundBox(ctx, x, y, w, h, hover ? MenuTheme.cardHover() : MenuTheme.card());
      outlineBox(ctx, x, y, w, h, e.mine() ? MenuTheme.accent() | 0xFF000000 : MenuTheme.edgeSoft());
      if (com.astra.gui.lab.Lab.on()) {
         this.text(ctx, this.fit(e.name(), w - 10), x + 5, y + 5, 0xFFFFFFFF);
      } else {
         ctx.drawString(this.font, this.fit(e.name(), w - 10), x + 5, y + 5, 0xFFFFFFFF, true);
      }
      // Who made it: their head and name.
      Identifier skin = com.astra.MiniMeFeature.skinTexture(e.author());
      if (skin != null) {
         com.astra.compat.Gui.region(ctx, skin, x + 5, y + 16, 8, 8, 8, 8, 8, 8, 64, 64);
         com.astra.compat.Gui.region(ctx, skin, x + 5, y + 16, 8, 8, 40, 8, 8, 8, 64, 64);
      }
      this.text(ctx, this.fit("by " + e.author(), w - 22), x + 16, y + 16, MenuTheme.subtext());
      List<String> lines = this.wrap(e.desc().isEmpty() ? "—" : e.desc(), w - 10);
      for (int k = 0; k < Math.min(2, lines.size()); k++) {
         this.text(ctx, lines.get(k), x + 5, y + 27 + k * 9, 0xFFC8CCD8);
      }

      int by = y + h - 17;
      String heart = "♥ " + e.likes();
      int hw = this.buttonWidth(heart);
      this.button(ctx, x + 4, by, hw, 14, heart, mx, my, e.liked(), () -> this.like(e));
      this.text(ctx, "↓ " + e.downloads(), x + 8 + hw, by + 3, MenuTheme.subtext());
      int uw = 36;
      this.button(ctx, x + w - uw - 4, by, uw, 14, "Use", mx, my, true, () -> this.use(e));
      if (e.mine() || admin) {
         this.button(ctx, x + w - uw - 4 - 18, by, 16, 14, "✖", mx, my, false, () -> this.remove(e));
      }
   }

   private void use(Community.Entry e) {
      this.message = "Getting '" + e.name() + "'…";
      Community.code(e.id()).whenComplete((code, err) -> Minecraft.getInstance().execute(() -> {
         if (err != null) {
            this.message = "✖ " + (err.getCause() != null ? err.getCause().getMessage() : err.getMessage());
         } else {
            if (this.combos()) {
               String saved = com.astra.StyleCombos.importCode(e.name(), code);
               com.astra.Profiles.Setup setup = saved == null ? null : com.astra.StyleCombos.get(saved);
               if (setup == null) {
                  this.message = "✖ That combo couldn't be read";
                  return;
               }

               int missing = this.screen.applyCombo(setup);
               com.astra.StyleCombos.applyCrosshairLook(saved);
               com.astra.StyleCombos.applyGuiTweaks(saved);
               this.message = missing > 0
                  ? "✔ '" + saved + "' on and saved (" + missing + (missing == 1 ? " look needs a pack" : " looks need packs") + " you don't have)"
                  : "✔ Using '" + saved + "' by " + e.author() + " - saved to your combos";
            } else {
               this.message = "✔ Using '" + e.name() + "' by " + e.author();
               this.screen.useCommunityCode(code, e.name());
            }

            this.loadedAt = 0L;
         }
      }));
   }

   private void like(Community.Entry e) {
      Community.like(e.id()).whenComplete((liked, err) -> Minecraft.getInstance().execute(() -> {
         if (err != null) {
            this.message = "✖ " + (err.getCause() != null ? err.getCause().getMessage() : err.getMessage());
         } else {
            this.reload(true);
         }
      }));
   }

   private String confirm;

   private void remove(Community.Entry e) {
      if (!e.id().equals(confirm)) {
         confirm = e.id();
         this.message = "Click ✖ again to remove '" + e.name() + "' from Community";
         return;
      }
      confirm = null;
      Community.delete(e.id()).whenComplete((v, err) -> Minecraft.getInstance().execute(() -> {
         this.message = err != null ? "✖ " + (err.getCause() != null ? err.getCause().getMessage() : err.getMessage()) : "✔ Removed '" + e.name() + "'";
         this.reload(true);
      }));
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      this.scroll = Math.max(0, this.scroll - (int)Math.signum(amount));
      return true;
   }
}
