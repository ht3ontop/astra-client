package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.WatchTogether;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;

/** Watch Together: start a session with a link, or join one with a code; the picture, the host's controls and the wall screen. */
final class WatchPanel extends PanelBase {
   private static String link = "";
   private static String joinCode = "";
   private String message = "";

   WatchPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   /** Small window (854 x 480 and the like): no label lines above the fields, hints only when they fit. */
   private boolean compact() {
      return this.bottom - this.y < 150;
   }

   /** A narrow drawer (Classic menu in a small window): rows wrap instead of running out of the panel. */
   private boolean narrow() {
      return this.w < 306;
   }

   /** Width of the link field; its Start / Load button takes the rest of the row. */
   private int fieldW() {
      return this.narrow() ? Math.max(60, this.w - 60) : Math.min(260, this.w - 110);
   }

   private int sideButtonW() {
      return this.narrow() ? Math.min(54, this.w - this.fieldW() - 6) : 90;
   }

   /** Y of the link field (and its Start / Load button). */
   private int linkY() {
      return this.y + (this.compact() ? 18 : 30);
   }

   /** Y of the code field (and its Join button). */
   private int codeY() {
      return this.y + (this.compact() ? 54 : 76);
   }

   /** A hint: the long text when it fits, else the short one, else nothing (no cut-off words). */
   private boolean hint(GuiGraphics ctx, String full, String brief, int x, int y, int room, int color) {
      if (this.font.width(full) <= room) {
         this.text(ctx, full, x, y, color);
         return true;
      } else if (brief != null && this.font.width(brief) <= room) {
         this.text(ctx, brief, x, y, color);
         return true;
      }

      return false;
   }

   @Override
   protected void init() {
      if (!WatchTogether.available()) {
         return;
      }

      int fw = this.fieldW();
      if (!WatchTogether.active() || WatchTogether.host()) {
         EditBox f = this.field(this.x, this.linkY(), fw, this.font.width("YouTube or Twitch link") + 8 <= fw ? "YouTube or Twitch link" : "Video link", link, 300);
         f.setResponder(s -> link = s);
      }

      if (!WatchTogether.active()) {
         EditBox c = this.field(this.x, this.codeY(), 90, "Code", joinCode, 8);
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

      int fw = this.fieldW();
      String st = WatchTogether.status();
      if (!WatchTogether.active()) {
         this.text(ctx, this.fit(st.isEmpty() ? "Watch YouTube, Twitch or any page together with friends, in sync" : st, this.w), this.x, this.y + 4,
            st.startsWith("✖") ? 0xFFFF6B6B : MenuTheme.text());
         if (!this.compact()) {
            this.text(ctx, "Host a session:", this.x, this.y + 20, MenuTheme.subtext());
         }

         this.button(ctx, this.x + fw + 6, this.linkY() - 1, this.sideButtonW(), 16, "Start", mx, my, true, () -> {
            if (!link.isBlank()) {
               WatchTogether.start(link);
            }
         });
         this.hint(ctx, "Or join a friend's session with their code:", "Or join with a code:", this.x, this.codeY() - 12, this.w, MenuTheme.subtext());
         this.button(ctx, this.x + 96, this.codeY() - 1, 70, 16, "Join", mx, my, true, () -> {
            if (!joinCode.isBlank()) {
               WatchTogether.join(joinCode);
            }
         });
         int ty = this.codeY() + (this.compact() ? 22 : 28);
         for (String line : this.wrap("Netflix, Disney+, Prime Video and other paid streaming sites protect their videos: their picture stays black here. YouTube, Twitch and most other sites work.", this.w)) {
            if (ty + 9 > this.bottom) {
               break;
            }

            this.text(ctx, line, this.x, ty, MenuTheme.subtext());
            ty += 11;
         }

         return;
      }

      String head = (WatchTogether.host() ? "Your code: " + WatchTogether.code() + "  give it to your friends"
         : "Watching with " + (WatchTogether.hostName().isEmpty() ? "the host" : WatchTogether.hostName()) + "  (code " + WatchTogether.code() + ")");
      this.hint(ctx, head, WatchTogether.host() ? "Your code: " + WatchTogether.code() : "Code " + WatchTogether.code(), this.x, this.y + 4, this.w, 0xFFFFD25C);
      int y = this.y + 20;
      if (WatchTogether.host()) {
         if (!this.compact()) {
            this.text(ctx, "Change the video:", this.x, y, MenuTheme.subtext());
         }

         this.button(ctx, this.x + fw + 6, this.linkY() - 1, this.sideButtonW(), 16, "Load", mx, my, false, () -> {
            if (!link.isBlank()) {
               WatchTogether.changeUrl(link);
            }
         });
         y = this.linkY() + 20;
         int bx = this.x;
         boolean narrow = this.narrow();
         int pw0 = narrow ? (this.w - 8) * 2 / 5 : 70;
         int sw0 = narrow ? (this.w - 8 - pw0) / 2 : 50;
         this.button(ctx, bx, y, pw0, 16, WatchTogether.playing() ? "❚❚ Pause" : "▶ Play", mx, my, true, () -> WatchTogether.setPlaying(!WatchTogether.playing()));
         this.button(ctx, bx + pw0 + 4, y, sw0, 16, "-10 s", mx, my, false, () -> WatchTogether.seek(WatchTogether.now() - 10));
         this.button(ctx, bx + pw0 + sw0 + 8, y, sw0, 16, "+10 s", mx, my, false, () -> WatchTogether.seek(WatchTogether.now() + 10));
         if (narrow) {
            // the time and Leave get their own row
            y += 20;
         }

         this.text(ctx, String.format(java.util.Locale.ROOT, "%d:%02d", (int)WatchTogether.now() / 60, (int)WatchTogether.now() % 60), narrow ? bx : bx + 186, y + 4, MenuTheme.subtext());
         this.button(ctx, this.x + this.w - 60, y, 60, 16, "Leave", mx, my, false, () -> {
            WatchTogether.leave();
            this.screen.reinit();
         });
         y += 22;
      } else {
         this.hint(ctx, "The host controls the video; you stay in time with them.", "The host controls the video.", this.x, y + 4, this.w - 66, MenuTheme.subtext());
         this.button(ctx, this.x + this.w - 60, y, 60, 16, "Leave", mx, my, false, () -> {
            WatchTogether.leave();
            this.screen.reinit();
         });
         y += 22;
      }

      // The wall screen (projector), then the picture: below when there is room, else beside these rows.
      WatchTogether.Wall wall = WatchTogether.wall();
      // the HUD window button goes at the end of the screen row when that row has room for it
      boolean hudInRow = WatchTogether.host() && this.w >= 304 + 6 + 110;
      int rows = WatchTogether.host() ? (this.compact() ? 20 : 34) + (hudInRow ? 0 : 22) + (this.narrow() ? 20 : 0) : (wall != null ? 22 : 0) + 22;
      boolean below = this.bottom - (y + rows) - 4 >= 70;
      int sideW = below ? 0 : this.w - 306;
      int sideX = this.x + 306;
      int sideY = y;
      int tw = below || sideW < 60 ? this.w : this.w - sideW - 6;
      if (WatchTogether.host()) {
         Minecraft mc = Minecraft.getInstance();
         boolean world = mc.level != null;
         boolean narrow = this.narrow();
         this.button(ctx, this.x, y, narrow ? this.w - 64 : 112, 16, wall == null ? "Place screen here" : "Move screen here", mx, my, true,
            world ? () -> this.message = WatchTogether.placeOnWall() : null);
         if (narrow) {
            // Remove next to it, the sizes on a row of their own
            this.button(ctx, this.x + this.w - 60, y, 60, 16, "Remove", mx, my, false, wall == null ? null : () -> {
               WatchTogether.removeWall();
               this.message = "Screen removed";
            });
            y += 20;
         }

         int bx = narrow ? this.x : this.x + 116;
         this.text(ctx, "W", bx, y + 4, MenuTheme.subtext());
         this.button(ctx, bx + 9, y, 16, 16, "-", mx, my, false, () -> WatchTogether.resizeWall(WatchTogether.wallW - 1, WatchTogether.wallH));
         this.text(ctx, String.valueOf(WatchTogether.wallW), bx + 29, y + 4, MenuTheme.text());
         this.button(ctx, bx + 42, y, 16, 16, "+", mx, my, false, () -> WatchTogether.resizeWall(WatchTogether.wallW + 1, WatchTogether.wallH));
         bx += 64;
         this.text(ctx, "H", bx, y + 4, MenuTheme.subtext());
         this.button(ctx, bx + 9, y, 16, 16, "-", mx, my, false, () -> WatchTogether.resizeWall(WatchTogether.wallW, WatchTogether.wallH - 1));
         this.text(ctx, String.valueOf(WatchTogether.wallH), bx + 29, y + 4, MenuTheme.text());
         this.button(ctx, bx + 42, y, 16, 16, "+", mx, my, false, () -> WatchTogether.resizeWall(WatchTogether.wallW, WatchTogether.wallH + 1));
         bx += 64;
         if (!narrow) {
            this.button(ctx, bx, y, 60, 16, "Remove", mx, my, false, wall == null ? null : () -> {
               WatchTogether.removeWall();
               this.message = "Screen removed";
            });
         }
         if (hudInRow) {
            this.button(ctx, bx + 66, y, 110, 16, WatchTogether.shown ? "Hide HUD window" : "Show HUD window", mx, my, false, () -> WatchTogether.shown = !WatchTogether.shown);
         }

         y += 20;
         if (!this.message.isEmpty() || !this.compact()) {
            String info = !this.message.isEmpty() ? this.message
               : world ? "Look at a wall, open this menu and press Place screen here (size in blocks)." : "Join a world to put the video on a wall.";
            String brief = !this.message.isEmpty() ? null : world ? "Look at a wall, then press Place screen here." : "Join a world first.";
            if (this.hint(ctx, info, brief, this.x, y, tw, MenuTheme.subtext())) {
               y += 14;
            }
         }
      } else if (wall != null) {
         this.button(ctx, this.x, y, 140, 16, WatchTogether.wallHidden ? "Show the wall screen" : "Hide the wall screen", mx, my, false,
            () -> WatchTogether.wallHidden = !WatchTogether.wallHidden);
         this.hint(ctx, "The host put the video on a wall (" + wall.w() + " x " + wall.h() + " blocks).", "On a wall (" + wall.w() + " x " + wall.h() + ")", this.x + 146, y + 4, tw - 146, MenuTheme.subtext());
         y += 22;
      }

      if (!hudInRow) {
         this.button(ctx, this.x, y, 110, 16, WatchTogether.shown ? "Hide HUD window" : "Show HUD window", mx, my, false, () -> WatchTogether.shown = !WatchTogether.shown);
         this.hint(ctx, "HUD window: open the chat to move, resize or click it.", "Open the chat to move it.", this.x + 116, y + 4, tw - 116, MenuTheme.subtext());
         y += 22;
      }

      // The picture itself: clicks go to the page (its play button, sound...).
      int pw = below ? this.w : sideW;
      int ph = pw * 9 / 16;
      int room = below ? this.bottom - y - 4 : this.bottom - sideY - 2;
      if (ph > room) {
         ph = room;
         pw = ph * 16 / 9;
      }

      if (ph >= 30 && pw >= 60) {
         int px = below ? this.x + (this.w - pw) / 2 : sideX + (sideW - pw);
         int py = below ? y : sideY;
         boolean lab = com.astra.gui.lab.Lab.on() && !com.astra.gui.lab.Lab.drawing();
         if (lab) {
            // the live picture as a rounded card: a soft shadow and a dark base under it, a thin rounded frame on top
            com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
            com.astra.gui.lab.Lab.begin(ctx);
            com.astra.gui.lab.Lab.shadow(px, py + 2.0F, pw, ph, 8.0F, 10.0F, d.shadow, d.seeThrough);
            com.astra.gui.lab.Lab.rect(px - 2.0F, py - 2.0F, pw + 4.0F, ph + 4.0F, 8.0F, 0xFF000000);
            com.astra.gui.lab.Lab.end();
         }

         WatchTogether.picture(ctx, px, py, pw, ph);
         if (lab) {
            com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
            com.astra.gui.lab.Lab.begin(ctx);
            com.astra.gui.lab.Lab.border(px - 2.0F, py - 2.0F, pw + 4.0F, ph + 4.0F, 8.0F, 1.0F, d.cardLine, d.cardLineLow);
            com.astra.gui.lab.Lab.end();
         }

         final int fpw = pw;
         final int fph = ph;
         this.hit(px, py, pw, ph, () -> WatchTogether.clickPicture((this.clickX - px) / fpw, (this.clickY - py) / fph, 0));
      }
   }
}
