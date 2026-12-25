package com.astra.gui;

import com.astra.DropGuard;
import com.astra.Effects;
import com.astra.MenuTheme;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Drop Guard: pick the items that Q must not throw away. Search an item, or lock the one in your hand. */
final class DropGuardPanel extends PanelBase {
   private static final int TILE = 30;
   private EditBox search;
   private String query = "";
   private static int editIndex;
   private EditBox serverBox;
   private String serverText = "";
   private String message;
   private int messageColor;
   /** Waiting for the new lock key (after a click on the lock key button). */
   private boolean capturing;

   DropGuardPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   @Override
   protected void init() {
      this.search = this.field(this.x, this.y + 54, this.narrow() ? this.w : this.w - 116, "Search an item to lock...", this.query, 40);
      this.search.setResponder(s -> this.query = s.trim());
      this.serverBox = this.field(this.x, this.y + this.serverRowY(), this.w - 116, "Server address, e.g. hypixel.net", this.serverText, 60);
      this.serverBox.setResponder(s -> this.serverText = s.trim());
   }

   /** Where the "only on these servers" block starts (below the icon buttons). */
   private int serverRowY() {
      return this.narrow() ? 132 : 112;
   }

   private DropGuard.Profile edit() {
      var all = DropGuard.all();
      editIndex = Math.max(0, Math.min(editIndex, all.size() - 1));
      return all.get(editIndex);
   }

   private void newProfile() {
      String cur = DropGuard.currentServer();
      DropGuard.Profile p = new DropGuard.Profile(cur.isEmpty() ? "Profile " + (Effects.dropGuardProfiles.size() + 2) : cur);
      if (!cur.isEmpty()) {
         p.servers.add(cur);
      }

      Effects.dropGuardProfiles.add(p);
      Effects.save();
      editIndex = DropGuard.all().size() - 1;
      this.say("New config: " + p.name + " - add its servers and lock its items", 0xFF7CE38B);
   }

   private void deleteProfile() {
      if (editIndex <= 0) {
         this.say("The Default config can't be deleted", 0xFFFF6B6B);
         return;
      }

      DropGuard.Profile p = this.edit();
      Effects.dropGuardProfiles.remove(p);
      Effects.save();
      editIndex--;
      this.say("Deleted " + p.name, 0xFF7CE38B);
   }

   /** In a slim menu the button goes under the search box. */
   private boolean narrow() {
      return this.w < 240;
   }

   private static ItemStack stack(String id) {
      Item item = DropGuard.item(id);
      return item == null ? ItemStack.EMPTY : new ItemStack(item);
   }

   private List<Item> matches() {
      String q = this.query.toLowerCase(Locale.ROOT);
      List<Item> out = new ArrayList<>();
      for (Item item : BuiltInRegistries.ITEM) {
         if (item == Items.AIR) {
            continue;
         }

         String name = new ItemStack(item).getHoverName().getString().toLowerCase(Locale.ROOT);
         if (name.contains(q) || DropGuard.id(item).contains(q)) {
            out.add(item);
            if (out.size() >= 40) {
               break;
            }
         }
      }

      return out;
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      this.bold(ctx, "Drop Guard", this.x, this.y + 2, MenuTheme.text());
      this.text(ctx, this.fit("Q can't throw the items you lock. A config for a server is used automatically.", this.w), this.x, this.y + 15, MenuTheme.subtext());
      int py = this.y + 28;
      int count = DropGuard.all().size();
      this.button(ctx, this.x, py, 16, 18, "<", mx, my, count > 1, () -> editIndex = Math.floorMod(editIndex - 1, count));
      this.button(ctx, this.x + 20, py, 16, 18, ">", mx, my, count > 1, () -> editIndex = Math.floorMod(editIndex + 1, count));
      DropGuard.Profile pe = this.edit();
      boolean live = DropGuard.current() == pe;
      this.text(ctx, this.fit(pe.name + (live ? "  (active here)" : ""), this.w - 150), this.x + 42, py + 5, live ? 0xFF7CE38B : MenuTheme.text());
      this.button(ctx, this.x + this.w - 104, py, 50, 18, "New", mx, my, true, this::newProfile);
      this.button(ctx, this.x + this.w - 50, py, 50, 18, "Delete", mx, my, editIndex > 0, this::deleteProfile);
      int top;
      if (this.narrow()) {
         this.button(ctx, this.x, this.y + 74, this.w, 18, "Lock held item", mx, my, true, this::lockHeld);
         top = this.y + 98;
      } else {
         this.button(ctx, this.x + this.w - 108, this.y + 53, 108, 18, "Lock held item", mx, my, true, this::lockHeld);
         top = this.y + 78;
      }

      int third = (this.w - 12) / 3;
      this.button(ctx, this.x, top, third, 16, "Icon: " + (Effects.dropGuardIcon ? "On" : "Off"), mx, my, Effects.dropGuardIcon, () -> {
         Effects.dropGuardIcon = !Effects.dropGuardIcon;
         Effects.save();
      });
      this.button(ctx, this.x + third + 6, top, third, 16, "Hotbar: " + (Effects.dropGuardIconHotbar ? "On" : "Off"), mx, my, Effects.dropGuardIcon && Effects.dropGuardIconHotbar, () -> {
         Effects.dropGuardIconHotbar = !Effects.dropGuardIconHotbar;
         Effects.save();
      });
      // The key you hold while clicking an item in your inventory to lock it (Alt unless changed).
      String clash = this.capturing ? null : com.astra.HoldKeys.clash(com.astra.HoldKeys.dropGuardLock);
      String keyLabel = this.capturing ? "Press a key..." : this.fit("Lock key: " + com.astra.HoldKeys.name(com.astra.HoldKeys.dropGuardLock) + (clash != null ? " (!)" : ""), third - 8);
      this.button(ctx, this.x + 2 * (third + 6), top, third, 16, keyLabel, mx, my, this.capturing || clash != null, () -> {
         this.capturing = !this.capturing;
         if (this.capturing) {
            this.search.setFocused(false);
            this.serverBox.setFocused(false);
            this.say("Press the key to hold while you click an item (Esc = none)", MenuTheme.subtext());
         }
      });
      if (clash != null && !this.capturing && over(mx, my, this.x + 2 * (third + 6), top, third, 16)) {
         this.say("This key is also used by: " + clash, 0xFFFFC857);
      }
      top += 22;
      this.text(ctx, this.fit("ONLY ON THESE SERVERS" + (this.edit().servers.isEmpty() ? "  ·  empty = every server" : ""), this.w), this.x + 2, top, MenuTheme.subtext());
      top += 12;
      this.button(ctx, this.x + this.w - 108, top - 1, 52, 18, "Add", mx, my, true, () -> this.addServer(this.serverText));
      this.button(ctx, this.x + this.w - 54, top - 1, 54, 18, "This one", mx, my, !DropGuard.currentServer().isEmpty(), () -> this.addServer(DropGuard.currentServer()));
      top += 22;
      for (String sv : new ArrayList<>(this.edit().servers)) {
         this.button(ctx, this.x, top, this.w, 16, sv + "   ✕ remove", mx, my, true, () -> {
            DropGuard.toggleServerIn(this.edit(), sv);
            this.say("Removed " + sv, 0xFF7CE38B);
         });
         top += 20;
      }

      if (!Effects.dropGuard) {
         this.text(ctx, this.fit("Drop Guard is off - switch it on in the module list.", this.w), this.x + 2, top, 0xFFFFC857);
         top += 12;
      }

      if (this.message != null) {
         this.text(ctx, this.fit(this.message, this.w), this.x + 2, top, this.messageColor);
         top += 12;
      }

      top += 6;
      if (!this.query.isEmpty()) {
         this.results(ctx, mx, my, top);
      } else {
         this.locked(ctx, mx, my, top);
      }
   }

   private void results(GuiGraphics ctx, int mx, int my, int top) {
      this.text(ctx, "RESULTS", this.x + 2, top, MenuTheme.subtext());
      top += 13;
      List<Item> list = this.matches();
      if (list.isEmpty()) {
         this.text(ctx, "No item with that name", this.x + 2, top + 4, MenuTheme.subtext());
         return;
      }

      int rows = Math.max(1, (this.bottom - top) / 24);
      for (int i = 0; i < Math.min(rows, list.size()); i++) {
         Item item = list.get(i);
         String id = DropGuard.id(item);
         int ry = top + i * 24;
         boolean hover = over(mx, my, this.x, ry, this.w, 22);
         roundBox(ctx, this.x, ry, this.w, 22, hover ? MenuTheme.cardHover() : MenuTheme.card());
         ctx.renderItem(new ItemStack(item), this.x + 6, ry + 3);
         if (DropGuard.isLockedIn(this.edit(), id)) {
            DropGuard.drawLock(ctx, this.x + 17, ry + 0);
         }
         String name = new ItemStack(item).getHoverName().getString();
         this.text(ctx, this.fit(name, this.w - 100), this.x + 28, ry + 7, MenuTheme.text());
         boolean on = DropGuard.isLockedIn(this.edit(), id);
         this.button(ctx, this.x + this.w - 66, ry + 3, 60, 16, on ? "Unlock" : "Lock", mx, my, !on, () -> {
            DropGuard.toggleIn(this.edit(), id);
            this.say((DropGuard.isLockedIn(this.edit(), id) ? "Locked " : "Unlocked ") + name, 0xFF7CE38B);
         });
      }
   }

   private void locked(GuiGraphics ctx, int mx, int my, int top) {
      List<String> ids = new ArrayList<>(this.edit().items);
      this.text(ctx, "LOCKED ITEMS" + (ids.isEmpty() ? "" : "  ·  " + ids.size()), this.x + 2, top, MenuTheme.subtext());
      top += 14;
      if (ids.isEmpty()) {
         roundBox(ctx, this.x, top, this.w, 44, MenuTheme.card());
         this.text(ctx, this.fit("Nothing locked yet.", this.w - 16), this.x + 10, top + 9, MenuTheme.text());
         this.text(ctx, this.fit("Search an item above, or hold it and press Lock held item.", this.w - 16), this.x + 10, top + 23, MenuTheme.subtext());
         return;
      }

      int per = Math.max(1, (this.w + 6) / (TILE + 6));
      String hoverName = null;
      for (int i = 0; i < ids.size(); i++) {
         int tx = this.x + i % per * (TILE + 6);
         int ty = top + i / per * (TILE + 6);
         if (ty + TILE > this.bottom) {
            break;
         }

         String id = ids.get(i);
         ItemStack st = stack(id);
         boolean hover = over(mx, my, tx, ty, TILE, TILE);
         roundBox(ctx, tx, ty, TILE, TILE, hover ? AstraScreen.withAlpha(0xFFFF6B6B, 0x40) : MenuTheme.card());
         if (!st.isEmpty()) {
            ctx.renderItem(st, tx + (TILE - 16) / 2, ty + (TILE - 16) / 2);
         }

         DropGuard.drawLock(ctx, tx + TILE - 8, ty + 3);

         if (hover) {
            hoverName = (st.isEmpty() ? id : st.getHoverName().getString()) + "  -  click to unlock";
         }

         this.hit(tx, ty, TILE, TILE, () -> {
            DropGuard.toggleIn(this.edit(), id);
            this.say("Unlocked " + (st.isEmpty() ? id : st.getHoverName().getString()), 0xFF7CE38B);
         });
      }

      if (hoverName != null) {
         this.text(ctx, this.fit(hoverName, this.w), this.x + 2, this.bottom - 10, MenuTheme.text());
      }
   }

   private void lockHeld() {
      var player = Minecraft.getInstance().player;
      ItemStack held = player == null ? ItemStack.EMPTY : player.getMainHandItem();
      if (held.isEmpty()) {
         this.say("Hold the item you want to lock first", 0xFFFF6B6B);
         return;
      }

      String id = DropGuard.id(held.getItem());
      if (!DropGuard.isLockedIn(this.edit(), id)) {
         DropGuard.toggleIn(this.edit(), id);
      }

      this.say("Locked " + held.getHoverName().getString(), 0xFF7CE38B);
   }

   private void addServer(String ip) {
      String v = ip.trim().toLowerCase(Locale.ROOT);
      if (v.isEmpty()) {
         this.say("Type a server address first (or join the server and press This one)", 0xFFFF6B6B);
         return;
      }

      if (!this.edit().servers.contains(v)) {
         DropGuard.toggleServerIn(this.edit(), v);
      }

      this.say("Drop Guard now works on " + v, 0xFF7CE38B);
   }

   @Override
   boolean key(com.astra.compat.AstraBaseScreen.Key key) {
      if (!this.capturing) {
         return false;
      }

      this.capturing = false;
      net.minecraft.client.KeyMapping k = com.astra.HoldKeys.dropGuardLock;
      if (k != null) {
         k.setKey(key.isEscape() ? com.mojang.blaze3d.platform.InputConstants.UNKNOWN : key.toInputKey());
         net.minecraft.client.KeyMapping.resetMapping();
         Minecraft.getInstance().options.save();
         String clash = com.astra.HoldKeys.clash(k);
         this.say(k.isUnbound() ? "Lock key cleared - Drop Guard locks only from this page now"
            : "Lock key: " + com.astra.HoldKeys.name(k) + (clash != null ? " - also used by " + clash : ""), clash != null ? 0xFFFFC857 : 0xFF7CE38B);
      }

      return true;
   }

   private void say(String s, int color) {
      this.message = s;
      this.messageColor = color;
   }
}
