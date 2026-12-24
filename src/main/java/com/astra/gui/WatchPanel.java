package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.WatchTogether;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.util.Util;

/** Watch Together: start a session with a link, or join one with a code; the host's controls. */
final class WatchPanel extends PanelBase {
   private static String link = "";
   private static String joinCode = "";
   private String message = "";

   WatchPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   @Override
   protected void init() {
      if (!WatchTogether.available()) {
         return;
      }

      int fw = Math.min(260, this.w - 110);
      if (!WatchTogether.active() || WatchTogether.host()) {
         EditBox f = this.field(this.x, this.y + 30, fw, "YouTube or Twitch link", link, 300);
         f.setResponder(s -> link = s);
      }

      if (!WatchTogether.active()) {
         EditBox c = this.field(this.x, this.y + 76, 90, "Code", joinCode, 8);
         c.setResponder(s -> joinCode = s);
      }
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      if (!WatchTogether.available()) {
         int ty = this.y + 4;
         for (String line : this.wrap("Watch Together plays in Astra's own browser, which uses the Chrome or Edge on your PC. That works on Windows only.", this.w)) {
            this.text(ctx, line, this.x, ty, MenuTheme.text());
            ty += 12;
         }

         return;
      }

      int fw = Math.min(260, this.w - 110);
      String st = WatchTogether.status();
      this.text(ctx, this.fit(st.isEmpty() ? "Watch YouTube, Twitch or any page together with friends, in sync" : st, this.w), this.x, this.y + 4,
         st.startsWith("✖") ? 0xFFFF6B6B : MenuTheme.text());
      if (!WatchTogether.active()) {
         this.text(ctx, "Host a session:", this.x, this.y + 20, MenuTheme.subtext());
         this.button(ctx, this.x + fw + 6, this.y + 29, 90, 16, "Start", mx, my, true, () -> {
            if (!link.isBlank()) {
               WatchTogether.start(link);
            }
         });
         this.text(ctx, "Or join a friend's session with their code:", this.x, this.y + 64, MenuTheme.subtext());
         this.button(ctx, this.x + 96, this.y + 75, 70, 16, "Join", mx, my, true, () -> {
            if (!joinCode.isBlank()) {
               WatchTogether.join(joinCode);
            }
         });
         return;
      }

      int y = this.y + 20;
      if (WatchTogether.host()) {
         this.text(ctx, "Change the video:", this.x, y, MenuTheme.subtext());
         this.button(ctx, this.x + fw + 6, this.y + 29, 90, 16, "Load", mx, my, false, () -> {
            if (!link.isBlank()) {
               WatchTogether.changeUrl(link);
            }
         });
         y = this.y + 52;
         int bx = this.x;
         this.button(ctx, bx, y, 70, 16, WatchTogether.playing() ? "❚❚ Pause" : "▶ Play", mx, my, true, () -> WatchTogether.setPlaying(!WatchTogether.playing()));
         this.button(ctx, bx + 74, y, 50, 16, "-10 s", mx, my, false, () -> WatchTogether.seek(WatchTogether.now() - 10));
         this.button(ctx, bx + 128, y, 50, 16, "+10 s", mx, my, false, () -> WatchTogether.seek(WatchTogether.now() + 10));
         this.text(ctx, String.format(java.util.Locale.ROOT, "%d:%02d", (int)WatchTogether.now() / 60, (int)WatchTogether.now() % 60), bx + 186, y + 4, MenuTheme.subtext());
         y += 22;
      } else {
         this.text(ctx, "The host controls play and pause; you stay in time with them.", this.x, y, MenuTheme.subtext());
         y += 16;
      }

      this.text(ctx, "Code: " + WatchTogether.code() + "   (click the video once if there's no sound)", this.x, y + 4, 0xFFFFD25C);
      y += 20;
      this.button(ctx, this.x, y, 120, 16, WatchTogether.inWorld() ? "Back to the window" : "Put on the wall", mx, my, false,
         () -> this.message = WatchTogether.placeOnWall());
      this.button(ctx, this.x + 124, y, 90, 16, WatchTogether.shown ? "Hide window" : "Show window", mx, my, false, () -> WatchTogether.shown = !WatchTogether.shown);
      this.button(ctx, this.x + 218, y, 60, 16, "Leave", mx, my, false, () -> {
         WatchTogether.leave();
         this.screen.reinit();
      });
      y += 22;
      this.text(ctx, this.fit("Window: open the chat, drag its top bar to move it and its corner to resize it.", this.w), this.x, y, MenuTheme.subtext());
      if (WatchTogether.inWorld()) {
         this.button(ctx, this.x, y + 14, 60, 16, "Smaller", mx, my, false, () -> WatchTogether.wallWidth = Math.max(1.0F, WatchTogether.wallWidth - 1.0F));
         this.button(ctx, this.x + 64, y + 14, 60, 16, "Bigger", mx, my, false, () -> WatchTogether.wallWidth = Math.min(16.0F, WatchTogether.wallWidth + 1.0F));
      }

      if (!this.message.isEmpty()) {
         this.text(ctx, this.message, this.x, y + 36, MenuTheme.subtext());
      }
   }
}
