package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.compat.AstraBaseScreen;
import com.astra.kits.ClientKits;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.world.item.ItemStack;

/**
 * Player › Client Kits: your kits with Load, Key, Copy and Delete, what's in the picked one, save your inventory
 * as a kit, paste a shared code; below the ender chest kits.
 */
public final class ClientKitsPanel extends PanelBase {
   private static String selectNext;
   private EditBox name;
   private String typed = "";
   private String selected;
   private String waitingKey;
   private String message;
   private int messageColor;
   private int scroll;
   private final Glide glide = new Glide();
   private String confirm;
   private long confirmAt;

   ClientKitsPanel(AstraScreen screen, Font font) {
      super(screen, font);
      if (selectNext != null) {
         this.selected = selectNext;
         selectNext = null;
      }
   }

   /** /ck config and /ck preview: Astra's menu on this page (with that kit picked). */
   public static void open(String kit) {
      selectNext = kit;
      AstraScreen menu = new AstraScreen(null);
      Minecraft.getInstance().setScreen(menu);
      menu.openGroup(com.astra.Group.CLIENT_KITS);
   }

   @Override
   protected void init() {
      this.name = this.field(this.x + 1, this.y + 30, Math.max(60, this.w - 166), "Kit name...", this.typed, 32);
      this.name.setResponder(s -> this.typed = s);
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      this.text(ctx, "Client Kits", this.x, this.y + 2, MenuTheme.text());
      this.text(ctx, this.fit("Your inventory as a kit - put it back with a key, /ck load or Load (creative, or switches for you)", this.w), this.x, this.y + 14, MenuTheme.subtext());
      int bx = this.x + this.w - 160;
      this.button(ctx, bx, this.y + 30, 84, 16, "Save inventory", mx, my, true, this::saveNew);
      this.button(ctx, bx + 86, this.y + 30, 74, 16, "Paste code", mx, my, false, this::paste);
      boolean auto = ClientKits.autoCreative();
      this.button(ctx, this.x, this.y + 50, 170, 14, (auto ? "✔ " : "✖ ") + "Switch to creative to load", mx, my, false, () -> ClientKits.setAutoCreative(!auto));
      if (this.message != null) {
         this.text(ctx, this.fit(this.message, this.w - 176), this.x + 176, this.y + 53, this.messageColor);
      }

      if (this.confirm != null && System.currentTimeMillis() - this.confirmAt > 3000L) {
         this.confirm = null;
      }

      int top = this.y + 70;
      List<String> kits = ClientKits.names(ClientKits.Kind.INVENTORY);
      if (this.selected == null || !kits.contains(this.selected)) {
         this.selected = kits.isEmpty() ? null : kits.get(0);
      }

      // the picked kit's items (inventory, then armour + offhand)
      int gridH = 4 * 18 + 22;
      boolean preview = this.selected != null && this.bottom - top > gridH + 60;
      int listBottom = preview ? this.bottom - gridH - 6 : this.bottom;
      int rowH = 18;
      int visible = Math.max(1, (listBottom - top) / rowH);
      List<String> rows = new java.util.ArrayList<>(kits);
      List<String> ender = ClientKits.names(ClientKits.Kind.ENDER);
      int total = rows.size() + (ender.isEmpty() ? 0 : ender.size() + 1);
      this.scroll = Math.max(0, Math.min(this.scroll, total - visible));
      if (kits.isEmpty()) {
         this.text(ctx, this.fit("No kits yet: put your items in place, name it and press Save inventory (or /ck save <name>).", this.w), this.x, top + 4, MenuTheme.subtext());
      }

      // Smooth scrolling: rows glide, cut off at the edges of the list.
      int drawn = this.beginList(ctx, this.glide, this.scroll, rowH, top, top + visible * rowH);
      for (int i = drawn / rowH; i < total && i <= drawn / rowH + visible; i++) {
         int ry = top + i * rowH - drawn;
         if (i < rows.size()) {
            this.kitRow(ctx, mx, my, rows.get(i), ry);
         } else if (i == rows.size()) {
            this.text(ctx, "Ender chest kits (open an ender chest: Load / Save above it)", this.x, ry + 5, MenuTheme.subtext());
         } else {
            this.enderRow(ctx, mx, my, ender.get(i - rows.size() - 1), ry);
         }
      }

      this.endList(ctx);

      if (preview) {
         this.preview(ctx, mx, my, this.selected, listBottom + 6);
      }
   }

   private void kitRow(GuiGraphics ctx, int mx, int my, String n, int ry) {
      ClientKits.Kit kit = ClientKits.get(ClientKits.Kind.INVENTORY, n);
      boolean picked = n.equals(this.selected);
      // buttons: Load, Key, Copy, Delete - narrower in a small menu so the name keeps room
      boolean narrow = this.w < 380;
      int lw = narrow ? 32 : 40;
      int kw = narrow ? 50 : 76;
      int cw = narrow ? 32 : 42;
      int dw = narrow ? 30 : 48;
      int buttons = lw + kw + cw + dw + 6;
      roundBox(ctx, this.x, ry, this.w, 16, picked ? AstraScreen.withAlpha(MenuTheme.accent(), 80) : MenuTheme.card());
      this.hit(this.x, ry, this.w - buttons, 16, () -> this.selected = n);
      String count = String.valueOf(kit == null ? 0 : kit.count());
      int nameW = this.w - buttons - this.font.width(count) - 14;
      this.text(ctx, this.fit(n, nameW), this.x + 5, ry + 4, MenuTheme.text());
      this.text(ctx, count, this.x + this.w - buttons - 4 - this.font.width(count), ry + 4, MenuTheme.subtext());
      int bx = this.x + this.w - buttons;
      this.button(ctx, bx, ry, lw, 16, "Load", mx, my, true, () -> {
         String err = ClientKits.loadKit(n);
         this.say(err == null ? "Loading '" + n + "'…" : err, err == null ? 0xFF7CE38B : 0xFFFF6B6B);
      });
      bx += lw + 2;
      String keyName = n.equals(this.waitingKey) ? "Press…" : kit == null || kit.key <= 0 ? (narrow ? "Key" : "Key: -") : (narrow ? "" : "Key: ") + com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(kit.key).getDisplayName().getString();
      this.button(ctx, bx, ry, kw, 16, keyName, mx, my, false, () -> this.waitingKey = n);
      bx += kw + 2;
      this.button(ctx, bx, ry, cw, 16, "Copy", mx, my, false, () -> {
         ClientKits.copy(ClientKits.Kind.INVENTORY, n);
         this.say("Copied '" + n + "' - paste it anywhere to share it", 0xFF7CE38B);
      });
      bx += cw + 2;
      boolean sure = ("kit:" + n).equals(this.confirm);
      this.button(ctx, bx, ry, dw, 16, sure ? "Sure?" : narrow ? "Del" : "Delete", mx, my, false, () -> this.delete(ClientKits.Kind.INVENTORY, n));
   }

   private void enderRow(GuiGraphics ctx, int mx, int my, String n, int ry) {
      ClientKits.Kit kit = ClientKits.get(ClientKits.Kind.ENDER, n);
      roundBox(ctx, this.x, ry, this.w, 16, MenuTheme.card());
      this.text(ctx, this.fit(n + "  ·  " + (kit == null ? 0 : kit.count()) + " items", this.w - 110), this.x + 5, ry + 4, MenuTheme.text());
      int bx = this.x + this.w - 92;
      this.button(ctx, bx, ry, 42, 16, "Copy", mx, my, false, () -> {
         ClientKits.copy(ClientKits.Kind.ENDER, n);
         this.say("Copied '" + n + "'", 0xFF7CE38B);
      });
      boolean sure = ("ender:" + n).equals(this.confirm);
      this.button(ctx, bx + 44, ry, 48, 16, sure ? "Sure?" : "Delete", mx, my, false, () -> this.delete(ClientKits.Kind.ENDER, n));
   }

   private void preview(GuiGraphics ctx, int mx, int my, String n, int top) {
      ClientKits.Kit kit = ClientKits.get(ClientKits.Kind.INVENTORY, n);
      if (kit == null) {
         return;
      }

      this.text(ctx, this.fit("In '" + n + "':", this.w), this.x, top, MenuTheme.subtext());
      int gx = this.x;
      int gy = top + 11;
      ItemStack hover = null;
      // rows: main inventory 9-35 (3 rows), then the hotbar 0-8, then armour and offhand
      int[][] order = new int[5][];
      for (int r = 0; r < 3; r++) {
         order[r] = new int[9];
         for (int c = 0; c < 9; c++) {
            order[r][c] = 9 + r * 9 + c;
         }
      }

      order[3] = new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8};
      for (int r = 0; r < 4; r++) {
         for (int c = 0; c < 9; c++) {
            int sx = gx + c * 18;
            int sy = gy + r * 18 + (r == 3 ? 3 : 0);
            hover = this.slot(ctx, mx, my, ClientKits.stackAt(kit, order[r][c]), sx, sy, hover);
         }
      }

      int ax = gx + 9 * 18 + 10;
      int[] gear = {39, 38, 37, 36};
      for (int i = 0; i < 4; i++) {
         hover = this.slot(ctx, mx, my, ClientKits.stackAt(kit, gear[i]), ax, gy + i * 18, hover);
      }

      hover = this.slot(ctx, mx, my, ClientKits.stackAt(kit, 40), ax + 22, gy + 3 * 18 + 3, hover);
      if (hover != null && !hover.isEmpty()) {
         ctx.setTooltipForNextFrame(this.font, hover, mx, my);
      }
   }

   private ItemStack slot(GuiGraphics ctx, int mx, int my, ItemStack s, int x, int y, ItemStack hover) {
      ctx.fill(x, y, x + 17, y + 17, 0x60000000);
      if (!s.isEmpty()) {
         ctx.renderItem(s, x, y);
         ctx.renderItemDecorations(this.font, s, x, y);
      }

      return over(mx, my, x, y, 17, 17) ? s : hover;
   }

   private void delete(ClientKits.Kind kind, String n) {
      String key = (kind == ClientKits.Kind.INVENTORY ? "kit:" : "ender:") + n;
      if (key.equals(this.confirm)) {
         ClientKits.delete(kind, n);
         this.confirm = null;
         this.say("Deleted '" + n + "'", MenuTheme.subtext());
      } else {
         this.confirm = key;
         this.confirmAt = System.currentTimeMillis();
      }
   }

   private void saveNew() {
      String n = this.typed.trim().isEmpty() ? ClientKits.freeName(ClientKits.Kind.INVENTORY, "Kit") : this.typed.trim().replaceAll("\\s+", "_");
      boolean existed = ClientKits.get(ClientKits.Kind.INVENTORY, n) != null;
      String err = ClientKits.saveInventory(n);
      if (err != null) {
         this.say(err, 0xFFFF6B6B);
         return;
      }

      this.selected = n;
      this.typed = "";
      if (this.name != null) {
         this.name.setValue("");
      }

      this.say("✔ " + (existed ? "Updated" : "Saved") + " '" + n + "'", 0xFF7CE38B);
   }

   private void paste() {
      String r = ClientKits.paste();
      if (r.startsWith("!")) {
         this.say(r.substring(1), 0xFFFF6B6B);
      } else {
         this.selected = r;
         this.say("✔ Imported '" + r + "'", 0xFF7CE38B);
      }
   }

   private void say(String s, int color) {
      this.message = s;
      this.messageColor = color;
   }

   @Override
   boolean key(AstraBaseScreen.Key key) {
      if (this.waitingKey == null) {
         return false;
      }

      ClientKits.setKey(this.waitingKey, key.isEscape() ? -1 : key.key());
      this.waitingKey = null;
      return true;
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      this.scroll = Math.max(0, this.scroll - (int)Math.signum(amount));
      return true;
   }
}
