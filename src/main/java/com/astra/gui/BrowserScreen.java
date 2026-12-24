package com.astra.gui;

import com.astra.Effects;
import com.astra.MenuTheme;
import com.astra.browser.BrowserHost;
import com.astra.compat.AstraBaseScreen;
import com.astra.compat.Gui;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** The Astra Browser: tabs, address bar, bookmarks and the page, drawn from a hidden Chrome. The game keeps running behind it. */
public class BrowserScreen extends AstraBaseScreen {
   private record Hit(int x, int y, int w, int h, Runnable action) {
   }

   private final Screen parent;
   private EditBox address;
   private String shownUrl = "";
   private BrowserHost.Tab shownTab;
   /** 0 none, 1 bookmarks, 2 menu. */
   private int menu;
   private int cx;
   private int cy;
   private int cw;
   private int ch;
   private final List<Hit> hits = new ArrayList<>();
   private int lastX;
   private int lastY;
   private boolean mouseDown;
   private int down = -1;

   public BrowserScreen(Screen parent) {
      super(Component.literal("Astra Browser"));
      this.parent = parent;
   }

   @Override
   protected void init() {
      this.cx = 6;
      this.cy = 48;
      this.cw = this.width - 12;
      this.ch = this.height - 54;
      int left = 88;
      int right = this.width - 6 - 60;
      this.address = new EditBox(this.font, left, 27, Math.max(60, right - left), 16, Component.literal("Address"));
      this.address.setMaxLength(2048);
      this.addRenderableWidget(this.address);
      double scale = this.minecraft.getWindow().getGuiScale();
      BrowserHost.viewport((int)(this.cw * scale), (int)(this.ch * scale));
      BrowserHost.ensureTab();
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   public void renderBackground(GuiGraphics ctx, int mx, int my, float delta) {
      ctx.fill(0, 0, this.width, this.height, 0xF0101216);
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }

   /** Game test: opens a menu (1 bookmarks, 2 settings). */
   public void menuForTest(int m) {
      this.menu = m;
   }

   private BrowserHost.Tab tab() {
      return BrowserHost.active();
   }

   private void btn(GuiGraphics ctx, int x, int y, int w, int h, String label, int mx, int my, boolean on, Runnable action) {
      boolean hover = action != null && mx >= x && mx < x + w && my >= y && my < y + h;
      AstraScreen.round(ctx, x, y, w, h, on ? AstraScreen.withAlpha(MenuTheme.accent(), 200) : hover ? 0x40FFFFFF : 0x22FFFFFF);
      int tw = this.font.width(label);
      ctx.drawString(this.font, label, x + (w - tw) / 2, y + (h - 8) / 2, action == null ? 0xFF707070 : 0xFFFFFFFF, false);
      if (action != null) {
         this.hits.add(new Hit(x, y, w, h, action));
      }
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      this.hits.clear();
      this.renderBackground(ctx, mx, my, delta);
      BrowserHost.Tab t = this.tab();
      // Tabs.
      List<BrowserHost.Tab> tabs = BrowserHost.tabs();
      int tw = Math.max(40, Math.min(120, (this.width - 40) / Math.max(1, tabs.size())));
      int x = 6;
      for (BrowserHost.Tab tb : tabs) {
         boolean act = tb == t;
         AstraScreen.round(ctx, x, 4, tw - 2, 18, act ? 0x44FFFFFF : 0x1CFFFFFF);
         String title = (tb.loading() ? "⟳ " : "") + tb.title();
         while (this.font.width(title) > tw - 22 && title.length() > 1) {
            title = title.substring(0, title.length() - 1);
         }

         ctx.drawString(this.font, title, x + 4, 9, act ? 0xFFFFFFFF : 0xFFB0B0B0, false);
         ctx.drawString(this.font, "×", x + tw - 12, 9, 0xFFC0C0C0, false);
         BrowserHost.Tab fin = tb;
         this.hits.add(new Hit(x + tw - 16, 4, 14, 18, () -> BrowserHost.close(fin)));
         this.hits.add(new Hit(x, 4, tw - 16, 18, () -> BrowserHost.setActive(fin)));
         x += tw;
      }

      this.btn(ctx, x, 4, 18, 18, "+", mx, my, false, () -> BrowserHost.open(Effects.browserHome));
      // Toolbar.
      this.btn(ctx, 6, 26, 18, 18, "◀", mx, my, false, t == null ? null : () -> BrowserHost.back(t));
      this.btn(ctx, 26, 26, 18, 18, "▶", mx, my, false, t == null ? null : () -> BrowserHost.forward(t));
      this.btn(ctx, 46, 26, 18, 18, t != null && t.loading() ? "✕" : "⟳", mx, my, false, t == null ? null : () -> BrowserHost.reload(t));
      this.btn(ctx, 66, 26, 18, 18, "⌂", mx, my, false, t == null ? null : () -> BrowserHost.navigate(t, Effects.browserHome));
      int r = this.width - 6;
      boolean marked = t != null && BrowserHost.bookmarked(t.url());
      this.btn(ctx, r - 56, 26, 18, 18, marked ? "★" : "☆", mx, my, marked, t == null ? null : () -> BrowserHost.toggleBookmark(t.title(), t.url()));
      this.btn(ctx, r - 38, 26, 18, 18, "☰", mx, my, this.menu == 1, () -> this.menu = this.menu == 1 ? 0 : 1);
      this.btn(ctx, r - 18, 26, 18, 18, "⋮", mx, my, this.menu == 2, () -> this.menu = this.menu == 2 ? 0 : 2);
      // The address shows the page's address unless you are typing.
      if (t != this.shownTab || !this.address.isFocused() && t != null && !t.url().equals(this.shownUrl)) {
         this.shownTab = t;
         this.shownUrl = t == null ? "" : t.url();
         this.address.setValue(this.shownUrl.equals("about:blank") ? "" : this.shownUrl);
         this.address.moveCursorToStart(false);
      }

      // The page.
      AstraScreen.round(ctx, this.cx - 1, this.cy - 1, this.cw + 2, this.ch + 2, 0xFF000000);
      Identifier tex = t == null ? null : BrowserHost.texture(t);
      if (tex != null) {
         Gui.texture(ctx, tex, this.cx, this.cy, this.cw, this.ch, BrowserHost.viewW(), BrowserHost.viewH(), -1);
      } else {
         String msg = BrowserHost.error() != null ? BrowserHost.error() : "Starting the browser…";
         ctx.drawCenteredString(this.font, msg, this.cx + this.cw / 2, this.cy + this.ch / 2 - 4, 0xFFC0C0C0);
      }

      super.render(ctx, mx, my, delta);
      // Menus on top.
      if (this.menu == 1) {
         this.bookmarksMenu(ctx, mx, my);
      } else if (this.menu == 2) {
         this.settingsMenu(ctx, mx, my);
      }
   }

   private void bookmarksMenu(GuiGraphics ctx, int mx, int my) {
      List<String[]> all = BrowserHost.bookmarks();
      int w = 220;
      int x = this.width - 6 - w;
      int y = 46;
      int h = Math.max(1, all.size()) * 18 + 6;
      AstraScreen.round(ctx, x, y, w, h, 0xF2181A20);
      if (all.isEmpty()) {
         ctx.drawString(this.font, "No bookmarks yet (☆ saves a page)", x + 8, y + 9, 0xFFA0A0A0, false);
      }

      int ry = y + 3;
      for (String[] b : all) {
         String label = b[0].isBlank() ? b[1] : b[0];
         while (this.font.width(label) > w - 36 && label.length() > 1) {
            label = label.substring(0, label.length() - 1);
         }

         boolean hover = mx >= x && mx < x + w - 20 && my >= ry && my < ry + 18;
         if (hover) {
            ctx.fill(x + 2, ry, x + w - 2, ry + 18, 0x30FFFFFF);
         }

         ctx.drawString(this.font, label, x + 8, ry + 5, 0xFFFFFFFF, false);
         ctx.drawString(this.font, "×", x + w - 14, ry + 5, 0xFFD08080, false);
         String url = b[1];
         this.hits.add(0, new Hit(x + w - 20, ry, 18, 18, () -> BrowserHost.toggleBookmark("", url)));
         this.hits.add(0, new Hit(x, ry, w - 20, 18, () -> {
            BrowserHost.Tab t = this.tab();
            if (t != null) {
               BrowserHost.navigate(t, url);
            }

            this.menu = 0;
         }));
         ry += 18;
      }
   }

   private void settingsMenu(GuiGraphics ctx, int mx, int my) {
      String[] rows = {
         "Set this page as home",
         "Sound: " + (Effects.browserAudio ? "on" : "off"),
         "Downloads: " + (Effects.browserDownloads ? "allowed" : "blocked"),
         "Small HUD window: " + (Effects.browserHud ? "on" : "off"),
         "Close the browser"
      };
      int w = 200;
      int x = this.width - 6 - w;
      int y = 46;
      AstraScreen.round(ctx, x, y, w, rows.length * 18 + 6, 0xF2181A20);
      for (int i = 0; i < rows.length; i++) {
         int ry = y + 3 + i * 18;
         if (mx >= x && mx < x + w && my >= ry && my < ry + 18) {
            ctx.fill(x + 2, ry, x + w - 2, ry + 18, 0x30FFFFFF);
         }

         ctx.drawString(this.font, rows[i], x + 8, ry + 5, 0xFFFFFFFF, false);
         int idx = i;
         this.hits.add(0, new Hit(x, ry, w, 18, () -> this.menuAction(idx)));
      }
   }

   private void menuAction(int i) {
      this.menu = 0;
      BrowserHost.Tab t = this.tab();
      switch (i) {
         case 0 -> {
            if (t != null && !t.url().isBlank() && !t.url().startsWith("about:")) {
               Effects.browserHome = t.url();
               Effects.save();
            }
         }
         case 1 -> {
            Effects.browserAudio = !Effects.browserAudio;
            Effects.save();
            BrowserHost.restart();
         }
         case 2 -> {
            Effects.browserDownloads = !Effects.browserDownloads;
            Effects.save();
            BrowserHost.downloadsChanged();
         }
         case 3 -> {
            Effects.browserHud = !Effects.browserHud;
            Effects.save();
         }
         default -> {
            BrowserHost.stop();
            this.onClose();
         }
      }
   }

   // --- mouse --------------------------------------------------------------------------------------

   private boolean inPage(double mx, double my) {
      return mx >= this.cx && mx < this.cx + this.cw && my >= this.cy && my < this.cy + this.ch;
   }

   private int px(double mx) {
      return (int)((mx - this.cx) * BrowserHost.viewW() / this.cw);
   }

   private int py(double my) {
      return (int)((my - this.cy) * BrowserHost.viewH() / this.ch);
   }

   @Override
   protected boolean onClick(AstraBaseScreen.Ptr click, boolean doubled) {
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Hit h = this.hits.get(i);
         if (click.x() >= h.x && click.x() < h.x + h.w && click.y() >= h.y && click.y() < h.y + h.h) {
            Gui.clickSound();
            h.action.run();
            return true;
         }
      }

      if (this.menu != 0) {
         this.menu = 0;
         return true;
      }

      if (this.inPage(click.x(), click.y())) {
         this.address.setFocused(false);
         this.setFocused(null);
         BrowserHost.Tab t = this.tab();
         if (t != null) {
            this.mouseDown = true;
            this.down = click.button();
            BrowserHost.mouse(t, "mousePressed", this.px(click.x()), this.py(click.y()), click.button(), doubled ? 2 : 1);
         }

         return true;
      }

      return super.onClick(click, doubled);
   }

   @Override
   protected boolean onRelease(AstraBaseScreen.Ptr click) {
      BrowserHost.Tab t = this.tab();
      if (this.mouseDown && t != null) {
         this.mouseDown = false;
         BrowserHost.mouse(t, "mouseReleased", this.px(click.x()), this.py(click.y()), this.down, 1);
         return true;
      }

      return super.onRelease(click);
   }

   @Override
   protected boolean onDrag(AstraBaseScreen.Ptr click, double dx, double dy) {
      BrowserHost.Tab t = this.tab();
      if (this.mouseDown && t != null) {
         BrowserHost.mouse(t, "mouseMoved", this.px(click.x()), this.py(click.y()), this.down, 1);
         return true;
      }

      return super.onDrag(click, dx, dy);
   }

   @Override
   public void mouseMoved(double mx, double my) {
      BrowserHost.Tab t = this.tab();
      if (t != null && this.inPage(mx, my) && this.menu == 0 && !this.mouseDown) {
         int x = this.px(mx);
         int y = this.py(my);
         if (x != this.lastX || y != this.lastY) {
            this.lastX = x;
            this.lastY = y;
            BrowserHost.mouse(t, "mouseMoved", x, y, -1, 0);
         }
      }

      super.mouseMoved(mx, my);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
      BrowserHost.Tab t = this.tab();
      if (t != null && this.inPage(mx, my) && this.menu == 0) {
         BrowserHost.wheel(t, this.px(mx), this.py(my), -horizontal * 100.0, -vertical * 100.0);
         return true;
      }

      return super.mouseScrolled(mx, my, horizontal, vertical);
   }

   // --- keys ---------------------------------------------------------------------------------------

   private static int vk(int key) {
      return switch (key) {
         case 259 -> 8;
         case 258 -> 9;
         case 257, 335 -> 13;
         case 261 -> 46;
         case 262 -> 39;
         case 263 -> 37;
         case 264 -> 40;
         case 265 -> 38;
         case 266 -> 33;
         case 267 -> 34;
         case 268 -> 36;
         case 269 -> 35;
         default -> key >= 65 && key <= 90 ? key : key >= 48 && key <= 57 ? key : -1;
      };
   }

   private static String codeOf(int key) {
      return switch (key) {
         case 259 -> "Backspace";
         case 258 -> "Tab";
         case 257, 335 -> "Enter";
         case 261 -> "Delete";
         case 262 -> "ArrowRight";
         case 263 -> "ArrowLeft";
         case 264 -> "ArrowDown";
         case 265 -> "ArrowUp";
         case 266 -> "PageUp";
         case 267 -> "PageDown";
         case 268 -> "Home";
         case 269 -> "End";
         default -> key >= 65 && key <= 90 ? "Key" + (char)key : "Digit" + (char)key;
      };
   }

   @Override
   protected boolean onKey(AstraBaseScreen.Key key) {
      BrowserHost.Tab t = this.tab();
      boolean ctrl = key.hasCtrl();
      if (this.address.isFocused()) {
         if (key.key() == 257 || key.key() == 335) {
            if (t != null) {
               BrowserHost.navigate(t, this.address.getValue());
            }

            this.address.setFocused(false);
            this.setFocused(null);
            return true;
         }

         if (key.isEscape()) {
            this.address.setFocused(false);
            this.setFocused(null);
            this.shownUrl = "";
            return true;
         }

         return super.onKey(key);
      }

      if (key.isEscape()) {
         if (this.menu != 0) {
            this.menu = 0;
            return true;
         }

         this.onClose();
         return true;
      }

      if (ctrl && key.key() == 76) {
         this.address.setFocused(true);
         this.setFocused(this.address);
         this.address.setHighlightPos(0);
         this.address.moveCursorToEnd(true);
         return true;
      }

      if (ctrl && key.key() == 84) {
         BrowserHost.open(Effects.browserHome);
         return true;
      }

      if (ctrl && key.key() == 87 && t != null) {
         BrowserHost.close(t);
         return true;
      }

      if (ctrl && key.key() == 82 && t != null) {
         BrowserHost.reload(t);
         return true;
      }

      if (t == null) {
         return super.onKey(key);
      }

      if (ctrl && key.key() == 86) {
         String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
         if (clip != null && !clip.isEmpty()) {
            BrowserHost.paste(t, clip);
         }

         return true;
      }

      int vk = vk(key.key());
      if (vk < 0) {
         return true;
      }

      int mods = (key.modifiers() & 1) != 0 ? 8 : 0;
      mods |= ctrl ? 2 : 0;
      mods |= (key.modifiers() & 4) != 0 ? 1 : 0;
      String command = ctrl ? switch (key.key()) {
         case 65 -> "selectAll";
         case 67 -> "copy";
         case 88 -> "cut";
         case 90 -> "undo";
         default -> null;
      } : null;
      String text = !ctrl && (key.key() == 257 || key.key() == 335) ? "\r" : !ctrl && key.key() == 258 ? "\t" : null;
      if (ctrl && command == null) {
         return true;
      }

      BrowserHost.key(t, true, vk, codeOf(key.key()), text, mods, command);
      return true;
   }

   @Override
   public boolean keyReleased(KeyEvent input) {
      BrowserHost.Tab t = this.tab();
      int vk = vk(input.key());
      if (t != null && vk >= 0 && !this.address.isFocused()) {
         BrowserHost.key(t, false, vk, codeOf(input.key()), null, 0, null);
         return true;
      }

      return super.keyReleased(input);
   }

   @Override
   public boolean charTyped(CharacterEvent event) {
      BrowserHost.Tab t = this.tab();
      if (this.address.isFocused() || t == null) {
         return super.charTyped(event);
      }

      BrowserHost.typed(t, event.codepointAsString());
      return true;
   }
}
