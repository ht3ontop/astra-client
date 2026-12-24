package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.StyleCombos;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;

/**
 * Looks › Style Combos: save the looks you have on now (every style, the switches, shield colours and
 * cobweb see-through) under a name, and put a combo back on with one click.
 */
final class StyleCombosPanel extends PanelBase {
   private EditBox name;
   private String typed = "";
   private int scroll;
   private String confirmDelete;
   private long confirmAt;
   private String message;
   private int messageColor;

   /** Looks › Style Combos: your own combos, or the Community tab with everyone's shared ones. */
   static boolean communityTab;
   private CommunityPanel community;

   StyleCombosPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   @Override
   protected void init() {
      if (communityTab) {
         if (this.community == null) {
            this.community = new CommunityPanel(this.screen, this.font, com.astra.Community.COMBO);
         }

         this.community.layout(this.x, this.y + 16, this.w, this.bottom);
         return;
      }

      this.name = this.field(this.x + 9, this.y + 50, this.w - 90, "Name this combo...", this.typed, 32);
      this.name.setResponder(s -> this.typed = s);
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      ctx.drawString(this.font, net.minecraft.network.chat.Component.literal("Style Combos").withStyle(net.minecraft.ChatFormatting.BOLD), this.x, this.y + 2, MenuTheme.text(), false);
      // tabs: My combos | Community
      int tw1 = this.buttonWidth("My combos");
      int tw2 = this.buttonWidth("Community");
      int tx = this.x + this.w - tw1 - tw2 - 4;
      this.button(ctx, tx, this.y - 1, tw1, 14, "My combos", mx, my, !communityTab, () -> this.tab(false));
      this.button(ctx, tx + tw1 + 4, this.y - 1, tw2, 14, "Community", mx, my, communityTab, () -> this.tab(true));
      if (communityTab && this.community != null) {
         this.text(ctx, this.fit("Combos other players shared - Use puts one on and saves it", tx - this.x - 6), this.x, this.y + 15, MenuTheme.subtext());
         this.community.render(ctx, mx, my);
         return;
      }

      this.text(ctx, this.fit("Your looks with colours and sizes, on with one click", this.w), this.x, this.y + 15, MenuTheme.subtext());
      // The save card: what is on now goes under a name.
      AstraScreen.round(ctx, this.x, this.y + 32, this.w, 44, MenuTheme.card());
      this.text(ctx, "SAVE WHAT YOU HAVE ON NOW", this.x + 9, this.y + 38, MenuTheme.subtext());
      this.button(ctx, this.x + this.w - 73, this.y + 50, 64, 18, "Save", mx, my, true, this::saveNew);
      if (this.message != null) {
         this.text(ctx, this.fit(this.message, this.w), this.x + 2, this.y + 82, this.messageColor);
      }

      List<String> names = StyleCombos.names();
      this.text(ctx, "YOUR COMBOS" + (names.isEmpty() ? "" : "  ·  " + names.size()), this.x + 2, this.y + 98, MenuTheme.subtext());
      int top = this.y + 112;
      // narrow menu: name on top, buttons on a second line
      boolean compact = this.w < 300;
      int rowH = compact ? 48 : 36;
      int boxH = rowH - 4;
      if (names.isEmpty()) {
         // Nothing saved yet: show how it works instead of an empty page.
         String[][] steps = {{"1", "Pick your looks", "Styles, colours, shield and cobweb settings"}, {"2", "Name it", "Type a name in the box above"}, {"3", "Press Save", "Then switch whole setups with one click"}};
         for (String[] st : steps) {
            AstraScreen.round(ctx, this.x, top, this.w, 30, MenuTheme.card());
            AstraScreen.round(ctx, this.x + 6, top + 5, 20, 20, AstraScreen.withAlpha(MenuTheme.accent(), 0x40));
            ctx.drawString(this.font, net.minecraft.network.chat.Component.literal(st[0]).withStyle(net.minecraft.ChatFormatting.BOLD), this.x + 14, top + 11, MenuTheme.accent() | 0xFF000000, false);
            ctx.drawString(this.font, net.minecraft.network.chat.Component.literal(st[1]).withStyle(net.minecraft.ChatFormatting.BOLD), this.x + 34, top + 6, MenuTheme.text(), false);
            this.text(ctx, this.fit(st[2], this.w - 40), this.x + 34, top + 17, MenuTheme.subtext());
            top += 34;
         }

         return;
      }

      if (this.confirmDelete != null && System.currentTimeMillis() - this.confirmAt > 3000L) {
         this.confirmDelete = null;
      }

      int visible = Math.max(1, (this.bottom - top) / rowH);
      this.scroll = Math.max(0, Math.min(this.scroll, names.size() - visible));
      for (int i = this.scroll; i < names.size() && i < this.scroll + visible; i++) {
         String n = names.get(i);
         int ry = top + (i - this.scroll) * rowH;
         boolean hover = over(mx, my, this.x, ry, this.w, boxH);
         if (hover) {
            HoverSound.hover("combo:" + n);
         }

         AstraScreen.round(ctx, this.x, ry, this.w, boxH, hover ? MenuTheme.cardHover() : MenuTheme.card());
         int looks = StyleCombos.looks(n);
         String count = looks + (looks == 1 ? " look" : " looks");
         int rgb = 0xFF000000 | java.awt.Color.HSBtoRGB(Math.floorMod(n.hashCode(), 360) / 360.0F, 0.5F, 0.95F);
         AstraScreen.round(ctx, this.x + 6, ry + 6, 20, 20, AstraScreen.withAlpha(rgb, 0x30));
         String initial = n.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
         ctx.drawString(this.font, net.minecraft.network.chat.Component.literal(initial).withStyle(net.minecraft.ChatFormatting.BOLD), this.x + 16 - this.font.width(initial) / 2, ry + 12, rgb, false);
         int by = ry + 6;
         int nameW = (compact ? this.w : this.w - 170) - 40;
         ctx.drawString(this.font, net.minecraft.network.chat.Component.literal(this.fit(n, nameW)).withStyle(net.minecraft.ChatFormatting.BOLD), this.x + 34, ry + 7, MenuTheme.text(), false);
         this.text(ctx, count, this.x + 34, ry + 18, MenuTheme.subtext());
         if (compact) {
            by = ry + 28;
         }

         int bx = this.x + this.w - 4 - 48;
         boolean sure = n.equals(this.confirmDelete);
         this.button(ctx, bx, by, 48, 16, sure ? "Sure?" : "Delete", mx, my, false, () -> this.delete(n));
         bx -= 52;
         this.button(ctx, bx, by, 50, 16, "Update", mx, my, false, () -> {
            StyleCombos.save(n, this.screen.comboSetup());
            this.say("✔ Updated '" + n + "' with your looks now", 0xFF7CE38B);
         });
         bx -= 44;
         this.button(ctx, bx, by, 42, 16, "Use", mx, my, true, () -> this.use(n));
         if (!compact) {
            bx -= 48;
            this.button(ctx, bx, by, 46, 16, "Share", mx, my, false, () -> this.share(n));
         } else {
            this.button(ctx, this.x + 34, by, 46, 16, "Share", mx, my, false, () -> this.share(n));
         }
      }

      if (names.size() > visible) {
         int barH = Math.max(10, (this.bottom - top) * visible / names.size());
         int barY = top + (this.bottom - top - barH) * this.scroll / Math.max(1, names.size() - visible);
         ctx.fill(this.x + this.w + 2, barY, this.x + this.w + 4, barY + barH, 0x80FFFFFF);
      }
   }

   private void tab(boolean community) {
      if (communityTab != community) {
         communityTab = community;
         this.screen.rebuild();
      }
   }

   /** Share: puts the combo in the Community tab (the same name again replaces your old one). */
   private void share(String n) {
      String code = StyleCombos.shareCode(n);
      if (code == null) {
         return;
      }

      int looks = StyleCombos.looks(n);
      this.say("Sharing '" + n + "'…", MenuTheme.subtext());
      com.astra.Community.publish(com.astra.Community.COMBO, n, looks + (looks == 1 ? " look" : " looks"), code)
         .whenComplete((id, err) -> net.minecraft.client.Minecraft.getInstance().execute(() -> {
            if (err != null) {
               this.say("✖ " + (err.getCause() != null ? err.getCause().getMessage() : err.getMessage()), 0xFFFF6B6B);
            } else {
               this.say("✔ '" + n + "' is shared now - see Community", 0xFF7CE38B);
            }
         }));
   }

   @Override
   boolean click(double mx, double my) {
      if (super.click(mx, my)) {
         return true;
      }

      return communityTab && this.community != null && this.community.click(mx, my);
   }

   private void say(String s, int color) {
      this.message = s;
      this.messageColor = color;
   }

   private void saveNew() {
      String n = this.typed.trim();
      if (n.isEmpty()) {
         this.say("Type a name for the combo first", 0xFFFF6B6B);
         return;
      }

      boolean existed = StyleCombos.names().contains(n);
      StyleCombos.save(n, this.screen.comboSetup());
      this.typed = "";
      if (this.name != null) {
         this.name.setValue("");
      }

      this.say("✔ " + (existed ? "Updated" : "Saved") + " '" + n + "'", 0xFF7CE38B);
   }

   private void use(String n) {
      com.astra.Profiles.Setup s = StyleCombos.get(n);
      if (s == null) {
         return;
      }

      int missing = this.screen.applyCombo(s);
      StyleCombos.applyCrosshairLook(n);
      if (missing < 0) {
         this.say("Couldn't put '" + n + "' on", 0xFFFF6B6B);
      } else if (missing > 0) {
         this.say("✔ '" + n + "' on (" + missing + (missing == 1 ? " look needs a pack" : " looks need packs") + " you don't have)", 0xFFFFC857);
      } else {
         this.say("✔ '" + n + "' on", 0xFF7CE38B);
      }
   }

   private void delete(String n) {
      if (n.equals(this.confirmDelete)) {
         StyleCombos.delete(n);
         this.confirmDelete = null;
         this.say("Deleted '" + n + "'", MenuTheme.subtext());
      } else {
         this.confirmDelete = n;
         this.confirmAt = System.currentTimeMillis();
      }
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      if (communityTab && this.community != null) {
         return this.community.scroll(mx, my, amount);
      }

      this.scroll = Math.max(0, this.scroll - (int)Math.signum(amount));
      return true;
   }
}
