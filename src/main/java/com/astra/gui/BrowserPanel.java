package com.astra.gui;

import com.astra.Effects;
import com.astra.MenuTheme;
import com.astra.browser.BrowserHost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Browser: opens the Astra Browser and sets the small HUD window, sound, downloads and the start page. */
final class BrowserPanel extends PanelBase {
   private static final String[][] HOMES = {
      {"DuckDuckGo", "https://duckduckgo.com"}, {"Google", "https://www.google.com"}, {"Bing", "https://www.bing.com"},
      {"YouTube", "https://www.youtube.com"}, {"Wikipedia", "https://www.wikipedia.org"}, {"Minecraft Wiki", "https://minecraft.wiki"}
   };

   BrowserPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   private void toggle(GuiGraphics ctx, int y, int mx, int my, String label, boolean on, Runnable flip) {
      this.text(ctx, label, this.x, y + 5, MenuTheme.text());
      this.button(ctx, this.x + this.w - 50, y, 50, 18, on ? "ON" : "OFF", mx, my, on, flip);
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      if (!BrowserHost.supported()) {
         this.text(ctx, "The Astra Browser works on Windows only.", this.x, this.y, MenuTheme.subtext());
         return;
      }

      this.text(ctx, this.fit("A real browser in the game: your Chrome / Edge runs hidden, Astra shows it", this.w), this.x, this.y, MenuTheme.subtext());
      String state = BrowserHost.error() != null ? BrowserHost.error() : BrowserHost.running() ? BrowserHost.tabs().size() + " tab(s) open" : BrowserHost.starting() ? "Starting…" : "Not running";
      AstraScreen.round(ctx, this.x, this.y + 12, this.w, 22, MenuTheme.card());
      this.text(ctx, this.fit(state, this.w - 16), this.x + 8, this.y + 19, MenuTheme.text());
      int bw = (this.w - 6) / 2;
      int by = this.y + 40;
      this.button(ctx, this.x, by, bw, 18, "Open the browser", mx, my, true, () -> Minecraft.getInstance().setScreen(new BrowserScreen(this.screen)));
      this.button(ctx, this.x + bw + 6, by, bw, 18, "Close the browser", mx, my, false, BrowserHost.running() || BrowserHost.starting() ? BrowserHost::stop : null);
      int y = by + 26;
      this.toggle(ctx, y, mx, my, "Small HUD window", Effects.browserHud, () -> {
         Effects.browserHud = !Effects.browserHud;
         Effects.save();
      });
      y += 22;
      this.toggle(ctx, y, mx, my, "Sound", Effects.browserAudio, () -> {
         Effects.browserAudio = !Effects.browserAudio;
         Effects.save();
         BrowserHost.restart();
      });
      y += 22;
      this.toggle(ctx, y, mx, my, "Allow downloads", Effects.browserDownloads, () -> {
         Effects.browserDownloads = !Effects.browserDownloads;
         Effects.save();
         BrowserHost.downloadsChanged();
      });
      y += 22;
      this.text(ctx, "HUD window size", this.x, y + 5, MenuTheme.text());
      this.button(ctx, this.x + this.w - 90, y, 18, 18, "-", mx, my, false, () -> {
         Effects.browserHudWidth = Math.max(120, Effects.browserHudWidth - 20);
         Effects.save();
      });
      this.text(ctx, Effects.browserHudWidth + "", this.x + this.w - 68, y + 5, MenuTheme.subtext());
      this.button(ctx, this.x + this.w - 22, y, 18, 18, "+", mx, my, false, () -> {
         Effects.browserHudWidth = Math.min(480, Effects.browserHudWidth + 20);
         Effects.save();
      });
      y += 24;
      String home = Effects.browserHome;
      String name = home;
      for (String[] h : HOMES) {
         if (h[1].equals(home)) {
            name = h[0];
         }
      }

      this.text(ctx, "Start page", this.x, y + 5, MenuTheme.text());
      String nm = name;
      this.button(ctx, this.x + this.w - 150, y, 150, 18, this.fit(nm, 140), mx, my, false, () -> {
         int i = -1;
         for (int k = 0; k < HOMES.length; k++) {
            if (HOMES[k][1].equals(Effects.browserHome)) {
               i = k;
            }
         }

         Effects.browserHome = HOMES[(i + 1) % HOMES.length][1];
         Effects.save();
      });
   }
}
