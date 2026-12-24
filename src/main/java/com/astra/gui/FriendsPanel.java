package com.astra.gui;

import com.astra.ImageColours;
import com.astra.MenuTheme;
import com.astra.PhotoFill;
import com.astra.Social;
import com.astra.compat.Gui;
import com.astra.compat.AstraBaseScreen;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.resources.Identifier;

/**
 * Friends: add by Minecraft name, accept requests, chat, send screenshots and pictures, invite
 * friends into your singleplayer world or join theirs.
 */
final class FriendsPanel extends PanelBase {
   private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
   private static UUID selected;
   private static String addText = "";
   private static String chatText = "";
   private static String message = "";
   private static boolean good;
   private EditBox addField;
   private EditBox chatField;
   private int chatScroll;
   private final Glide chatGlide = new Glide();

   private String bigPicture;
   private final Runnable listener = () -> {
   };

   FriendsPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   private int leftW() {
      return Math.max(120, Math.min(160, this.w * 36 / 100));
   }

   @Override
   protected void init() {
      Social.start();
      Social.refresh();
      int lw = this.leftW();
      this.addField = this.field(this.x, this.y, lw - 44, "Friend's name", addText, 16);
      this.addField.setResponder(s -> addText = s);
      int rx = this.x + lw + 10;
      int rw = this.w - lw - 10;
      this.chatField = this.field(rx, this.bottom - 16, rw - 112, "Message…", chatText, 500);
      this.chatField.setResponder(s -> chatText = s);
      this.chatField.visible = selected != null;
      if (selected != null) {
         Social.viewing = selected;
         Social.read(selected);
         Social.loadHistory(selected);
      }
   }

   private void say(String error, String done) {
      good = error == null;
      message = error == null ? done : error;
   }

   private void addFriend() {
      String name = addText.trim();
      if (name.isEmpty()) {
         return;
      }

      message = "Asking…";
      good = true;
      Social.add(name).thenAccept(err -> Minecraft.getInstance().execute(() -> {
         this.say(err, "✔ Request sent — " + name + " shows up as a friend once they accept it in their Friends tab");
         if (err == null) {
            addText = "";
            this.addField.setValue("");
         }
      }));
   }

   private void select(UUID id) {
      selected = id;
      Social.viewing = id;
      Social.read(id);
      Social.loadHistory(id);
      this.chatScroll = 0;
      this.chatGlide.jump(0);
      this.chatField.visible = true;
      message = "";
   }

   private void sendText() {
      String text = chatText.trim();
      if (selected == null || text.isEmpty()) {
         return;
      }

      chatText = "";
      this.chatField.setValue("");
      Social.send(selected, text).thenAccept(err -> Minecraft.getInstance().execute(() -> {
         if (err != null) {
            this.say(err, "");
         }
      }));
   }

   private void sendPicture(Path file) {
      if (selected == null || file == null) {
         this.say(file == null ? "No screenshot yet — press F2 in game first" : "Pick a friend first", "");
         return;
      }

      UUID to = selected;
      this.say(null, "Sending picture…");
      Social.sendPicture(to, file).thenAccept(err -> Minecraft.getInstance().execute(() -> this.say(err, "✔ Picture sent")));
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      int lw = this.leftW();
      this.button(ctx, this.x + lw - 40, this.y, 40, 16, "Add", mx, my, true, addText.isBlank() ? null : this::addFriend);
      int ly = this.y + 22;
      String problem = Social.problem();
      if (problem != null) {
         for (String line : this.wrap(problem, lw)) {
            this.text(ctx, line, this.x, ly, 0xFFFFB86B);
            ly += 10;
         }

         ly += 4;
      }

      List<Social.Request> reqs = Social.requests();
      if (!reqs.isEmpty()) {
         this.text(ctx, "Requests", this.x, ly, MenuTheme.subtext());
         ly += 12;
         for (Social.Request r : reqs) {
            this.text(ctx, this.fit(r.name(), lw - 46), this.x + 2, ly + 4, MenuTheme.text());
            this.button(ctx, this.x + lw - 42, ly, 20, 16, "✔", mx, my, true, () -> Social.accept(r.uuid(), true));
            this.button(ctx, this.x + lw - 20, ly, 20, 16, "✖", mx, my, false, () -> Social.accept(r.uuid(), false));
            ly += 19;
         }

         ly += 4;
      }

      List<Social.Friend> friends = Social.friends();
      this.text(ctx, "Friends (" + friends.stream().filter(Social.Friend::online).count() + "/" + friends.size() + " online)", this.x, ly, MenuTheme.subtext());
      ly += 12;
      for (Social.Friend f : friends) {
         if (ly + 24 > this.bottom) {
            break;
         }

         boolean sel = f.uuid().equals(selected);
         boolean hover = over(mx, my, this.x, ly, lw, 24);
         roundBox(ctx, this.x, ly, lw, 24, sel ? AstraScreen.withAlpha(MenuTheme.accent(), 90) : hover ? MenuTheme.cardHover() : MenuTheme.card());
         int dot = f.online() ? 0xFF4ADE80 : 0xFF6B7280;
         ctx.fill(this.x + 5, ly + 9, this.x + 10, ly + 14, dot);
         this.text(ctx, this.fit(f.name(), lw - 50), this.x + 14, ly + 3, MenuTheme.text());
         com.astra.PlayerRanks.Rank rank = com.astra.PlayerRanks.top(f.uuid());
         if (rank != null) {
            // The friend's highest rank icon right after the name.
            ctx.drawString(this.font, rank.icon(), this.x + 16 + this.font.width(this.fit(f.name(), lw - 50)), ly + 3, -1, false);
         }
         String sub = f.hosting() ? "🎮 world open — join!" : f.online() ? f.status() : "offline";
         this.text(ctx, this.fit(sub, lw - 20), this.x + 14, ly + 13, f.hosting() ? 0xFF7CE38B : MenuTheme.subtext());
         int unread = Social.unread(f.uuid());
         if (unread > 0) {
            String n = String.valueOf(unread);
            int bw = this.font.width(n) + 6;
            roundBox(ctx, this.x + lw - bw - 4, ly + 4, bw, 11, 0xFFE11D48);
            this.text(ctx, n, this.x + lw - bw - 1, ly + 6, 0xFFFFFFFF);
         }

         this.hit(this.x, ly, lw, 24, () -> this.select(f.uuid()));
         ly += 26;
      }

      // Requests you sent stay in the list until they're answered.
      for (Social.Request r : Social.sent()) {
         if (ly + 24 > this.bottom) {
            break;
         }

         roundBox(ctx, this.x, ly, lw, 24, 0x30000000);
         ctx.fill(this.x + 5, ly + 9, this.x + 10, ly + 14, 0xFFF5B942);
         this.text(ctx, this.fit(r.name(), lw - 40), this.x + 14, ly + 3, MenuTheme.subtext());
         this.text(ctx, this.fit("⏳ waiting for them to accept", lw - 40), this.x + 14, ly + 13, 0xFFF5B942);
         this.button(ctx, this.x + lw - 20, ly + 4, 16, 16, "✖", mx, my, false, () -> {
            Social.cancel(r.uuid());
            this.say(null, "Request to " + r.name() + " taken back");
         });
         ly += 26;
      }

      if (friends.isEmpty() && Social.sent().isEmpty() && problem == null) {
         for (String line : this.wrap("No friends yet. Type their Minecraft name above — they need Astra and must have started it once.", lw)) {
            this.text(ctx, line, this.x, ly, MenuTheme.subtext());
            ly += 10;
         }
      }

      this.drawChat(ctx, mx, my, lw);
      if (this.bigPicture != null) {
         this.drawBigPicture(ctx);
      }
   }

   /** The player's tags as small coloured pills (profile header); returns the width used. */
   static int tagPills(GuiGraphics ctx, net.minecraft.client.gui.Font font, int x, int y, List<String> tags) {
      int x0 = x;
      for (String t : tags) {
         int col = com.astra.Tags.colour(t);
         int w = font.width(t) + 8;
         roundBox(ctx, x, y, w, 11, 0x40000000 | col & 0xFFFFFF);
         ctx.drawString(font, t, x + 4, y + 2, 0xFF000000 | col, false);
         x += w + 3;
      }

      return x - x0;
   }

   /** Ranks first (icon + name in the rank colour), then the other tags; returns the width used. */
   static int profilePills(GuiGraphics ctx, net.minecraft.client.gui.Font font, int x, int y, UUID who) {
      int x0 = x;
      for (com.astra.PlayerRanks.Rank r : com.astra.PlayerRanks.of(who)) {
         net.minecraft.network.chat.Component t = r.named();
         int w = font.width(t) + 8;
         roundBox(ctx, x, y, w, 11, 0x40000000 | r.colour & 0xFFFFFF);
         outlineBox(ctx, x, y, w, 11, 0x90000000 | r.colour & 0xFFFFFF);
         ctx.drawString(font, t, x + 4, y + 2, -1, false);
         x += w + 3;
      }

      return x - x0 + tagPills(ctx, font, x, y, otherTags(who));
   }

   /** Width of {@link #profilePills} without drawing. */
   static int profilePillsWidth(net.minecraft.client.gui.Font font, UUID who) {
      int w = 0;
      for (com.astra.PlayerRanks.Rank r : com.astra.PlayerRanks.of(who)) {
         w += font.width(r.named()) + 11;
      }

      for (String t : otherTags(who)) {
         w += font.width(t) + 11;
      }

      return Math.max(0, w - 3);
   }

   /** Tags without the ones already shown as a rank (Bug Hunter). */
   private static List<String> otherTags(UUID who) {
      return com.astra.Tags.of(who).stream().filter(t -> !t.equals("Bug Hunter")).toList();
   }

   /** Social › You: your tags and numbers at the top of the empty chat side; returns the y below it. */
   private int drawMe(GuiGraphics ctx, int rx, int rw) {
      Minecraft mc = Minecraft.getInstance();
      UUID me = mc.getUser().getProfileId();
      int x = rx + 8;
      int y = this.y + 8;
      this.text(ctx, "You — " + mc.getUser().getName(), x, y, MenuTheme.text());
      profilePills(ctx, this.font, x + this.font.width("You — " + mc.getUser().getName()) + 6, y - 1, me);
      y += 16;
      Social.Me s = Social.me();
      if (s == null) {
         this.text(ctx, "Loading your stats…", x, y, MenuTheme.subtext());
         return y + 10;
      }

      DateTimeFormatter day = DateTimeFormatter.ofPattern("dd.MM.yyyy");
      String[][] stats = {
         {"Playtime", playtime(s.played())},
         {"Astra since", s.first() > 0 ? day.format(Instant.ofEpochSecond(s.first()).atZone(ZoneId.systemDefault())) : "—"},
         {"Friends", String.valueOf(s.friends())},
         {"Tokens", String.valueOf(s.tokens())},
         {"Astra+", !s.vip() ? "no" : s.vipUntil() == 0 ? "forever" : "until " + day.format(Instant.ofEpochSecond(s.vipUntil()).atZone(ZoneId.systemDefault()))},
         {"Friends invited", String.valueOf(s.invites())},
         {"Tags", com.astra.Tags.of(me).isEmpty() ? "none yet" : String.join(", ", com.astra.Tags.of(me))}
      };
      int cols = rw >= 260 ? 2 : 1;
      int cw = (rw - 16 - (cols - 1) * 6) / cols;
      for (int i = 0; i < stats.length; i++) {
         int cx = x + i % cols * (cw + 6);
         int cy = y + i / cols * 24;
         roundBox(ctx, cx, cy, cw, 21, MenuTheme.card());
         this.text(ctx, stats[i][0], cx + 5, cy + 2, MenuTheme.subtext());
         this.text(ctx, this.fit(stats[i][1], cw - 10), cx + 5, cy + 11, MenuTheme.text());
      }

      return y + (stats.length + cols - 1) / cols * 24;
   }

   /** Seconds played as "12 h 30 min". */
   static String playtime(long seconds) {
      long h = seconds / 3600;
      long m = seconds % 3600 / 60;
      return h > 0 ? h + " h " + m + " min" : m + " min";
   }

   private Social.Friend friend() {
      return selected == null ? null : Social.friends().stream().filter(f -> f.uuid().equals(selected)).findFirst().orElse(null);
   }

   private void drawChat(GuiGraphics ctx, int mx, int my, int lw) {
      int rx = this.x + lw + 10;
      int rw = this.w - lw - 10;
      roundBox(ctx, rx, this.y, rw, this.bottom - this.y, 0x30000000);
      Social.Friend f = this.friend();
      if (f == null) {
         this.chatField.visible = false;
         int sy = this.drawMe(ctx, rx, rw);
         List<String> lines = this.wrap("Pick a friend on the left to chat, send screenshots or play together.", rw - 20);
         int ty = Math.max(sy + 12, (sy + this.bottom) / 2 - lines.size() * 5);
         for (String line : lines) {
            this.textCentered(ctx, line, rx + (rw - this.font.width(line)) / 2, rx + (rw) / 2.0F, ty, MenuTheme.subtext());
            ty += 10;
         }

         return;
      }

      this.chatField.visible = true;
      this.text(ctx, f.name(), rx + 6, this.y + 5, MenuTheme.text());
      profilePills(ctx, this.font, rx + 12 + this.font.width(f.name()), this.y + 4, f.uuid());
      String about = (f.online() ? f.status() : "offline") + (f.played() >= 0 ? "  ·  " + playtime(f.played()) + " played" : "");
      this.text(ctx, this.fit(about, rw / 2), rx + 6, this.y + 15, MenuTheme.subtext());
      // Play together.
      int bx = rx + rw - 4;
      String rm = "Remove";
      bx -= this.buttonWidth(rm);
      this.button(ctx, bx, this.y + 4, this.buttonWidth(rm), 16, rm, mx, my, false, () -> {
         Social.remove(f.uuid());
         selected = null;
         Social.viewing = null;
      });
      if (f.hosting()) {
         String join = "▶ Join their world";
         bx -= this.buttonWidth(join) + 4;
         this.button(ctx, bx, this.y + 4, this.buttonWidth(join), 16, join, mx, my, true, () -> this.say(Social.join(f), "Joining " + f.name() + "'s world…"));
      }

      if (Minecraft.getInstance().getSingleplayerServer() != null) {
         String inv = Social.isHosting() ? "Invite again" : "🎮 Invite to my world";
         bx -= this.buttonWidth(inv) + 4;
         this.button(ctx, bx, this.y + 4, this.buttonWidth(inv), 16, inv, mx, my, !f.hosting(), () -> Social.invite(f.uuid())
            .thenAccept(err -> Minecraft.getInstance().execute(() -> this.say(err, "✔ Invited " + f.name() + " — your world is open to your friends"))));
      }

      // Messages, newest at the bottom.
      int top = this.y + 28;
      int bottomY = this.bottom - 22;
      List<Social.Msg> msgs = Social.chat(f.uuid());
      List<Line> lines = new ArrayList<>();
      UUID me = Minecraft.getInstance().getUser().getProfileId();
      for (Social.Msg m : msgs) {
         boolean mine = m.from().equals(me);
         String head = (mine ? "You" : f.name()) + "  " + TIME.format(Instant.ofEpochSecond(m.at()).atZone(ZoneId.systemDefault()));
         lines.add(new Line(head, mine ? MenuTheme.accent() | 0xFF000000 : 0xFF7CE38B, null));
         if (m.image() != null) {
            lines.add(new Line(null, 0, m.image()));
         }

         if (!m.text().isEmpty()) {
            for (String t : this.wrap(m.text(), rw - 16)) {
               lines.add(new Line(t, MenuTheme.text(), null));
            }
         }
      }

      // Smooth scrolling: the chat glides, cut off at its top and bottom.
      int contentH = 0;
      for (Line l : lines) {
         contentH += l.picture != null ? 64 : 10;
      }

      this.chatScroll = Math.max(0, Math.min(this.chatScroll, contentH - (bottomY - top)));
      int drawn = this.beginListPx(ctx, this.chatGlide, this.chatScroll, top, bottomY);
      int y = bottomY + drawn;
      for (int i = lines.size() - 1; i >= 0 && y > top; i--) {
         Line l = lines.get(i);
         int h = l.picture != null ? 64 : 10;
         y -= h;
         if (y + h <= top || y >= bottomY) {
            continue;
         }

         if (l.picture != null) {
            Identifier tex = Social.picture(l.picture);
            int[] size = Social.pictureSize(l.picture);
            if (tex != null && size != null) {
               int dh = 60;
               int dw = Math.min(rw - 16, dh * size[0] / Math.max(1, size[1]));
               Gui.texture(ctx, tex, rx + 8, y + 2, dw, dh, size[0], size[1], -1);
               String pic = l.picture;
               this.hit(rx + 8, y + 2, dw, dh, () -> this.bigPicture = pic);
            } else {
               this.text(ctx, "📷 loading picture…", rx + 8, y + 2, MenuTheme.subtext());
            }
         } else {
            this.text(ctx, l.text, rx + 8, y, l.color);
         }
      }

      this.endList(ctx);
      if (msgs.isEmpty()) {
         this.text(ctx, "No messages yet — say hi!", rx + 8, bottomY - 12, MenuTheme.subtext());
      }

      // Input row.
      int iy = this.bottom - 16;
      int sx = rx + rw - 110;
      this.button(ctx, sx, iy, 34, 16, "Send", mx, my, true, chatText.isBlank() ? null : this::sendText);
      this.button(ctx, sx + 36, iy, 36, 16, "📷 F2", mx, my, false, () -> this.sendPicture(Social.latestScreenshot()));
      this.button(ctx, sx + 74, iy, 36, 16, "🖼 …", mx, my, false, () -> PhotoFill.choose("Send a picture", this::sendPicture));
      if (!message.isEmpty()) {
         this.text(ctx, this.fit(message, rw), rx, this.bottom + 4, good ? 0xFF7CE38B : 0xFFFF6B6B);
      }
   }

   private record Line(String text, int color, String picture) {
   }

   private void drawBigPicture(GuiGraphics ctx) {
      Identifier tex = Social.picture(this.bigPicture);
      int[] size = Social.pictureSize(this.bigPicture);
      int sw = this.screen.width;
      int sh = this.screen.height;
      ctx.fill(0, 0, sw, sh, 0xE0000000);
      if (tex != null && size != null) {
         double k = Math.min((sw - 40.0) / size[0], (sh - 50.0) / size[1]);
         int dw = (int)(size[0] * k);
         int dh = (int)(size[1] * k);
         Gui.texture(ctx, tex, (sw - dw) / 2, (sh - dh) / 2, dw, dh, size[0], size[1], -1);
      }

      String hint = "Click anywhere to close";
      this.text(ctx, hint, (sw - this.font.width(hint)) / 2, sh - 16, 0xFFBBBBBB);
      this.hit(0, 0, sw, sh, () -> this.bigPicture = null);
   }

   @Override
   boolean key(AstraBaseScreen.Key key) {
      if (this.bigPicture != null && key.isEscape()) {
         this.bigPicture = null;
         return true;
      }

      if (key.key() == com.astra.compat.Keys.of(257) || key.key() == com.astra.compat.Keys.of(335)) {
         if (this.chatField != null && this.chatField.isFocused()) {
            this.sendText();
            return true;
         }

         if (this.addField != null && this.addField.isFocused()) {
            this.addFriend();
            return true;
         }
      }

      return false;
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      this.chatScroll = Math.max(0, this.chatScroll + (int)Math.signum(amount) * 20);
      return true;
   }

   @Override
   boolean files(List<Path> paths) {
      Path pic = paths.stream().filter(ImageColours::isImage).findFirst().orElse(null);
      if (pic == null) {
         return false;
      }

      this.sendPicture(pic);
      return true;
   }

   @Override
   void closed() {
      Social.viewing = null;
   }
}
