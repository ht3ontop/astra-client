package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.Social;
import com.astra.SocialGroups;
import com.astra.compat.AstraBaseScreen;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;

/**
 * Social › Groups: create a named group, invite friends (they have to accept), see who of the group is
 * online and chat together. The backend decides who is in a group (com.astra.SocialGroups).
 */
final class GroupsPanel extends PanelBase {
   private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
   private static final int GREEN = 0xFF7CE38B;
   private static final int AMBER = 0xFFF5B942;
   private static final int RED = 0xFFFF6B6B;
   /** Name colours for the other members in the chat, picked by their UUID. */
   private static final int[] NAME_COLOURS = {0xFF7CE38B, 0xFF6BC5FF, 0xFFF5B942, 0xFFFF8FB1, 0xFFB79BFF, 0xFF5EEAD4, 0xFFFFA36B};
   private static String selected;
   /** When the selection changed: a group just joined may take a moment to show up in the list. */
   private static long selectedAt;
   private int pickScroll;
   private final Glide pickGlide = new Glide();
   private final Glide chatGlide = new Glide();

   private static String createText = "";
   private static String chatText = "";
   private static String renameText = "";
   private static String message = "";
   private static boolean good;
   private static boolean picking;
   private static boolean renaming;
   private EditBox createField;
   private EditBox chatField;
   private EditBox renameField;
   private int chatScroll;
   private long leaveArmed;
   private long lastRefresh;

   GroupsPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   private int leftW() {
      return Math.max(120, Math.min(160, this.w * 36 / 100));
   }

   /** Width of the members column on the right of the chat (0 = too narrow, shown in the header instead). */
   private int membersW() {
      int rw = this.w - this.leftW() - 10;
      return rw >= 300 ? 112 : 0;
   }

   @Override
   protected void init() {
      Social.start();
      SocialGroups.refresh();
      this.lastRefresh = System.currentTimeMillis();
      int lw = this.leftW();
      this.createField = this.field(this.x, this.y, lw - 50, "New group name", createText, 24);
      this.createField.setResponder(s -> createText = s);
      int rx = this.x + lw + 10;
      int rw = this.w - lw - 10;
      int mw = this.membersW();
      int cw = rw - (mw > 0 ? mw + 6 : 0);
      this.chatField = this.field(rx, this.bottom - 16, cw - 40, "Message the group…", chatText, 500);
      this.chatField.setResponder(s -> chatText = s);
      this.renameField = this.field(rx + 6, this.y + 4, Math.max(60, Math.min(140, rw - 120)), "Group name", renameText, 24);
      this.renameField.setResponder(s -> renameText = s);
      this.chatField.visible = selected != null && !picking;
      this.renameField.visible = selected != null && renaming;
      if (selected != null) {
         this.open(selected);
      }
   }

   private void say(String error, String done) {
      good = error == null;
      message = error == null ? done : error;
   }

   /** Runs a backend action and shows its answer (on the game thread). */
   private void after(CompletableFuture<String> call, String done, Runnable onSuccess) {
      call.thenAccept(err -> Minecraft.getInstance().execute(() -> {
         this.say(err, done);
         if (err == null && onSuccess != null) {
            onSuccess.run();
         }
      }));
   }

   private void open(String id) {
      SocialGroups.viewing = id;
      SocialGroups.read(id);
      SocialGroups.loadHistory(id);
   }

   private void select(String id) {
      if (!id.equals(selected)) {
         picking = false;
         renaming = false;
         this.chatScroll = 0;
         this.pickScroll = 0;
         this.chatGlide.jump(0);
         this.pickGlide.jump(0);
         message = "";
      }

      selected = id;
      selectedAt = System.currentTimeMillis();
      this.open(id);
   }

   private void create() {
      String name = createText.trim();
      if (name.isEmpty()) {
         return;
      }

      this.say(null, "Creating…");
      SocialGroups.create(name).whenComplete((id, e) -> Minecraft.getInstance().execute(() -> {
         if (e != null) {
            Throwable t = e instanceof java.util.concurrent.CompletionException && e.getCause() != null ? e.getCause() : e;
            this.say(t.getMessage(), "");
            return;
         }

         this.say(null, "✔ \"" + name + "\" created — now invite your friends");
         createText = "";
         this.createField.setValue("");
         // The new group opens with the friend picker.
         this.select(id);
         picking = true;
      }));
   }

   private void sendText() {
      String text = chatText.trim();
      if (selected == null || text.isEmpty()) {
         return;
      }

      chatText = "";
      this.chatField.setValue("");
      this.chatScroll = 0;
      SocialGroups.send(selected, text).thenAccept(err -> Minecraft.getInstance().execute(() -> {
         if (err != null) {
            this.say(err, "");
         }
      }));
   }

   private void rename(SocialGroups.GroupInfo g) {
      String name = renameText.trim();
      if (name.isEmpty() || name.equals(g.name())) {
         renaming = false;
         return;
      }

      this.after(SocialGroups.rename(g.id(), name), "✔ Renamed to \"" + name + "\"", () -> renaming = false);
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      long now = System.currentTimeMillis();
      if (now - this.lastRefresh > 30000L) {
         // Online dots of members who aren't your friends don't come as events: look again now and then.
         this.lastRefresh = now;
         SocialGroups.refresh();
      }

      int lw = this.leftW();
      this.button(ctx, this.x + lw - 46, this.y, 46, 16, "Create", mx, my, true, createText.isBlank() ? null : this::create);
      int ly = this.y + 22;
      String problem = Social.problem() != null ? Social.problem() : SocialGroups.problem();
      if (problem != null) {
         for (String line : this.wrap(problem, lw)) {
            this.text(ctx, line, this.x, ly, 0xFFFFB86B);
            ly += 10;
         }

         ly += 4;
      }

      List<SocialGroups.Invite> invites = SocialGroups.invites();
      if (!invites.isEmpty()) {
         this.text(ctx, "Invites", this.x, ly, MenuTheme.subtext());
         ly += 12;
         for (SocialGroups.Invite inv : invites) {
            if (ly + 24 > this.bottom) {
               break;
            }

            roundBox(ctx, this.x, ly, lw, 24, AstraScreen.withAlpha(AMBER, 0x22));
            this.text(ctx, this.fit(inv.name(), lw - 50), this.x + 6, ly + 3, MenuTheme.text());
            String from = (inv.fromName().isEmpty() ? "" : "from " + inv.fromName() + " · ") + inv.members() + (inv.members() == 1 ? " member" : " members");
            this.text(ctx, this.fit(from, lw - 50), this.x + 6, ly + 13, AMBER);
            String id = inv.id();
            String name = inv.name();
            this.button(ctx, this.x + lw - 42, ly + 4, 18, 16, "✔", mx, my, true, () -> this.after(SocialGroups.answer(id, true), "✔ You joined \"" + name + "\"", () -> this.select(id)));
            this.button(ctx, this.x + lw - 22, ly + 4, 18, 16, "✖", mx, my, false, () -> this.after(SocialGroups.answer(id, false), "Invite to \"" + name + "\" declined", null));
            ly += 26;
         }

         ly += 4;
      }

      List<SocialGroups.GroupInfo> groups = SocialGroups.groups();
      if (selected != null && SocialGroups.loaded() && SocialGroups.find(selected) == null && now - selectedAt > 5000L) {
         // Left, or the group is gone.
         selected = null;
         SocialGroups.viewing = null;
         picking = false;
         renaming = false;
      }

      this.text(ctx, "Groups (" + groups.size() + ")", this.x, ly, MenuTheme.subtext());
      ly += 12;
      for (SocialGroups.GroupInfo g : groups) {
         if (ly + 24 > this.bottom) {
            break;
         }

         boolean sel = g.id().equals(selected);
         boolean hover = over(mx, my, this.x, ly, lw, 24);
         roundBox(ctx, this.x, ly, lw, 24, sel ? AstraScreen.withAlpha(MenuTheme.accent(), 90) : hover ? MenuTheme.cardHover() : MenuTheme.card());
         long on = g.onlineCount();
         ctx.fill(this.x + 5, ly + 9, this.x + 10, ly + 14, on > 1 ? 0xFF4ADE80 : 0xFF6B7280);
         this.text(ctx, this.fit(g.name(), lw - 40), this.x + 14, ly + 3, MenuTheme.text());
         this.text(ctx, this.fit(on + "/" + g.members().size() + " online", lw - 40), this.x + 14, ly + 13, on > 1 ? GREEN : MenuTheme.subtext());
         int unread = SocialGroups.unread(g.id());
         if (unread > 0) {
            String n = String.valueOf(unread);
            int bw = this.font.width(n) + 6;
            roundBox(ctx, this.x + lw - bw - 4, ly + 4, bw, 11, 0xFFE11D48);
            this.text(ctx, n, this.x + lw - bw - 1, ly + 6, 0xFFFFFFFF);
         }

         String id = g.id();
         this.hit(this.x, ly, lw, 24, () -> this.select(id));
         ly += 26;
      }

      if (groups.isEmpty() && problem == null) {
         String hint = SocialGroups.loaded() ? "No groups yet. Name one above and press Create — then invite your friends into it." : "Loading your groups…";
         for (String line : this.wrap(hint, lw)) {
            this.text(ctx, line, this.x, ly, MenuTheme.subtext());
            ly += 10;
         }
      }

      this.drawRight(ctx, mx, my, lw);
   }

   private void drawRight(GuiGraphics ctx, int mx, int my, int lw) {
      int rx = this.x + lw + 10;
      int rw = this.w - lw - 10;
      roundBox(ctx, rx, this.y, rw, this.bottom - this.y, 0x30000000);
      SocialGroups.GroupInfo g = SocialGroups.find(selected);
      if (g == null) {
         this.chatField.visible = false;
         this.renameField.visible = false;
         List<String> lines = this.wrap("Pick a group on the left, or create one. Invite friends, see who's online and chat together.", rw - 20);
         int ty = (this.y + this.bottom) / 2 - lines.size() * 5;
         for (String line : lines) {
            this.textCentered(ctx, line, rx + (rw - this.font.width(line)) / 2, rx + (rw) / 2.0F, ty, MenuTheme.subtext());
            ty += 10;
         }

         this.drawMessage(ctx, rx, rw);
         return;
      }

      UUID me = Minecraft.getInstance().getUser().getProfileId();
      boolean owner = g.owner().equals(me);
      // Header: name (or the rename field), members online, and the buttons.
      int bx = rx + rw - 4;
      boolean armed = System.currentTimeMillis() - this.leaveArmed < 3000L;
      String leave = armed ? "Sure? Leave" : "Leave";
      bx -= this.buttonWidth(leave);
      String gid = g.id();
      String gname = g.name();
      this.button(ctx, bx, this.y + 4, this.buttonWidth(leave), 16, leave, mx, my, false, () -> {
         if (System.currentTimeMillis() - this.leaveArmed < 3000L) {
            this.leaveArmed = 0L;
            selected = null;
            SocialGroups.viewing = null;
            picking = false;
            renaming = false;
            this.after(SocialGroups.leave(gid), "You left \"" + gname + "\"", null);
         } else {
            this.leaveArmed = System.currentTimeMillis();
         }
      });
      if (armed) {
         outlineBox(ctx, bx, this.y + 4, this.buttonWidth(leave), 16, AstraScreen.withAlpha(RED, 0xC0));
      }

      String inv = picking ? "Done" : "+ Invite";
      bx -= this.buttonWidth(inv) + 4;
      this.button(ctx, bx, this.y + 4, this.buttonWidth(inv), 16, inv, mx, my, true, () -> {
         picking = !picking;
         this.chatScroll = 0;
         this.pickScroll = 0;
         this.chatGlide.jump(0);
         this.pickGlide.jump(0);

      });
      if (owner && !renaming) {
         String rn = "Rename";
         bx -= this.buttonWidth(rn) + 4;
         this.button(ctx, bx, this.y + 4, this.buttonWidth(rn), 16, rn, mx, my, false, () -> {
            renaming = true;
            renameText = g.name();
            this.renameField.setValue(g.name());
            this.renameField.visible = true;
         });
      }

      this.renameField.visible = renaming && owner;
      if (this.renameField.visible) {
         int fx = this.renameField.getX() + this.renameField.getWidth() + 4;
         this.button(ctx, fx, this.y + 4, 34, 16, "Save", mx, my, true, renameText.isBlank() ? null : () -> this.rename(g));
         this.button(ctx, fx + 36, this.y + 4, 16, 16, "✖", mx, my, false, () -> renaming = false);
      } else {
         this.text(ctx, this.fit(g.name(), Math.max(20, bx - rx - 12)), rx + 6, this.y + 5, MenuTheme.text());
      }

      int mw = this.membersW();
      long on = g.onlineCount();
      String about = g.members().size() + (g.members().size() == 1 ? " member" : " members") + " · " + on + " online" + (owner ? " · you own it" : "");
      if (mw == 0) {
         // No room for the members column: who's online goes into the header.
         List<String> names = g.members().stream().filter(SocialGroups.Member::online).map(m -> m.uuid().equals(me) ? "You" : m.name()).toList();
         about = on + "/" + g.members().size() + " online" + (names.isEmpty() ? "" : ": " + String.join(", ", names));
      }

      this.text(ctx, this.fit(about, Math.max(20, (mw > 0 ? rw - mw - 6 : rw) - 12)), rx + 6, this.y + 15, MenuTheme.subtext());
      int cw = rw - (mw > 0 ? mw + 6 : 0);
      if (mw > 0) {
         this.drawMembers(ctx, mx, my, g, rx + rw - mw - 4, mw, me);
      }

      if (picking) {
         this.chatField.visible = false;
         this.drawPicker(ctx, mx, my, g, rx, cw);
      } else {
         this.chatField.visible = true;
         this.drawChat(ctx, mx, my, g, rx, cw, me);
      }

      this.drawMessage(ctx, rx, rw);
   }

   private void drawMessage(GuiGraphics ctx, int rx, int rw) {
      if (!message.isEmpty()) {
         this.text(ctx, this.fit(message, rw), rx, this.bottom + 4, good ? GREEN : RED);
      }
   }

   /** The members column: online first with a green dot, the owner with a star, open invites in amber. */
   private void drawMembers(GuiGraphics ctx, int mx, int my, SocialGroups.GroupInfo g, int cx, int cw, UUID me) {
      int top = this.y + 28;
      roundBox(ctx, cx, top, cw, this.bottom - 4 - top, 0x22000000);
      int y = top + 5;
      this.text(ctx, "Members", cx + 6, y, MenuTheme.subtext());
      y += 13;
      for (SocialGroups.Member m : g.members()) {
         if (y + 18 > this.bottom - 6) {
            break;
         }

         ctx.fill(cx + 6, y + 3, cx + 10, y + 7, m.online() ? 0xFF4ADE80 : 0xFF6B7280);
         String name = (m.uuid().equals(me) ? "You" : m.name()) + (m.uuid().equals(g.owner()) ? " ★" : "");
         this.text(ctx, this.fit(name, cw - 18), cx + 14, y, m.online() ? MenuTheme.text() : MenuTheme.subtext());
         if (m.online() && !m.status().isEmpty()) {
            this.text(ctx, this.fit(m.status(), cw - 18), cx + 14, y + 9, MenuTheme.subtext());
            y += 20;
         } else {
            y += 12;
         }
      }

      if (!g.invited().isEmpty() && y + 24 < this.bottom - 6) {
         y += 4;
         this.text(ctx, "Invited", cx + 6, y, MenuTheme.subtext());
         y += 13;
         for (SocialGroups.Invited i : g.invited()) {
            if (y + 12 > this.bottom - 6) {
               break;
            }

            ctx.fill(cx + 6, y + 3, cx + 10, y + 7, AMBER);
            this.text(ctx, this.fit(i.name(), cw - 32), cx + 14, y, AMBER);
            String gid = g.id();
            UUID who = i.uuid();
            String name = i.name();
            this.button(ctx, cx + cw - 18, y - 2, 16, 12, "✖", mx, my, false, () -> this.after(SocialGroups.uninvite(gid, who), "Invite to " + name + " taken back", null));
            y += 14;
         }
      }
   }

   /** Invite: your friends who aren't in the group yet. */
   private void drawPicker(GuiGraphics ctx, int mx, int my, SocialGroups.GroupInfo g, int rx, int cw) {
      int top = this.y + 28;
      int x = rx + 6;
      int w = cw - 12;
      this.text(ctx, this.fit("Invite friends to \"" + g.name() + "\" — they have to accept", w), x, top + 2, MenuTheme.subtext());
      List<Social.Friend> friends = Social.friends();
      List<Social.Friend> outside = friends.stream().filter(f -> g.members().stream().noneMatch(m -> m.uuid().equals(f.uuid()))).toList();
      int shown = outside.size();
      // Smooth scrolling: the friend list glides, cut off at its top and bottom.
      this.pickScroll = Math.min(this.pickScroll, Math.max(0, shown * 26 - (this.bottom - 4 - top - 16)));
      int drawn = this.beginListPx(ctx, this.pickGlide, this.pickScroll, top + 14, this.bottom - 4);
      int y = top + 16 - drawn;
      for (Social.Friend f : outside) {
         boolean invited = g.invited().stream().anyMatch(i -> i.uuid().equals(f.uuid()));
         if (y + 24 <= top + 14) {
            y += 26;
            continue;
         }

         if (y >= this.bottom - 4) {
            break;
         }

         boolean hover = over(mx, my, x, y, w, 24) && this.inList(my);
         roundBox(ctx, x, y, w, 24, hover ? MenuTheme.cardHover() : MenuTheme.card());
         ctx.fill(x + 5, y + 9, x + 10, y + 14, f.online() ? 0xFF4ADE80 : 0xFF6B7280);
         this.text(ctx, this.fit(f.name(), w - 90), x + 14, y + 3, MenuTheme.text());
         this.text(ctx, this.fit(f.online() ? f.status() : "offline", w - 90), x + 14, y + 13, MenuTheme.subtext());
         String gid = g.id();
         UUID who = f.uuid();
         String name = f.name();
         if (invited) {
            this.text(ctx, "⏳ invited", x + w - 4 - this.font.width("⏳ invited"), y + 8, AMBER);
         } else {
            this.button(ctx, x + w - 54, y + 4, 50, 16, "Invite", mx, my, true, () -> this.after(SocialGroups.invite(gid, who), "✔ Invited " + name + " — they show up once they accept", null));
         }

         y += 26;
      }

      this.endList(ctx);
      if (shown == 0) {
         String hint = friends.isEmpty() ? "You have no friends to invite yet — add them in the Friends tab first." : "All your friends are in this group already.";
         int ty = top + 18;
         for (String line : this.wrap(hint, w)) {
            this.text(ctx, line, x, ty, MenuTheme.subtext());
            ty += 10;
         }
      }
   }

   private int nameColour(UUID who) {
      return NAME_COLOURS[Math.floorMod(who.hashCode(), NAME_COLOURS.length)];
   }

   private String nameIn(SocialGroups.GroupInfo g, UUID who, UUID me) {
      if (who.equals(me)) {
         return "You";
      }

      return g.members().stream().filter(m -> m.uuid().equals(who)).map(SocialGroups.Member::name).findFirst().orElseGet(() -> Social.nameOf(who));
   }

   /** Messages, newest at the bottom, and the input row. */
   private void drawChat(GuiGraphics ctx, int mx, int my, SocialGroups.GroupInfo g, int rx, int cw, UUID me) {
      int top = this.y + 28;
      int bottomY = this.bottom - 22;
      List<Social.Msg> msgs = SocialGroups.chat(g.id());
      List<Line> lines = new ArrayList<>();
      for (Social.Msg m : msgs) {
         boolean mine = m.from().equals(me);
         String head = this.nameIn(g, m.from(), me) + "  " + TIME.format(Instant.ofEpochSecond(m.at()).atZone(ZoneId.systemDefault()));
         lines.add(new Line(head, mine ? MenuTheme.accent() | 0xFF000000 : this.nameColour(m.from())));
         for (String t : this.wrap(m.text(), cw - 16)) {
            lines.add(new Line(t, MenuTheme.text()));
         }
      }

      int maxScroll = Math.max(0, lines.size() * 10 - (bottomY - top));
      this.chatScroll = Math.min(this.chatScroll, maxScroll);
      // Smooth scrolling: the chat glides, cut off at its top and bottom.
      int drawn = this.beginListPx(ctx, this.chatGlide, this.chatScroll, top, bottomY);
      int y = bottomY + drawn;
      for (int i = lines.size() - 1; i >= 0 && y > top; i--) {
         Line l = lines.get(i);
         y -= 10;
         if (y + 10 <= top || y >= bottomY) {
            continue;
         }

         this.text(ctx, l.text, rx + 8, y, l.color);
      }

      this.endList(ctx);

      if (msgs.isEmpty()) {
         this.text(ctx, this.fit("No messages yet — say hi to the group!", cw - 16), rx + 8, bottomY - 12, MenuTheme.subtext());
      }

      int iy = this.bottom - 16;
      this.button(ctx, rx + cw - 38, iy, 38, 16, "Send", mx, my, true, chatText.isBlank() ? null : this::sendText);
   }

   private record Line(String text, int color) {
   }

   @Override
   boolean key(AstraBaseScreen.Key key) {
      if (key.key() == com.astra.compat.Keys.of(257) || key.key() == com.astra.compat.Keys.of(335)) {
         if (this.chatField != null && this.chatField.isFocused() && this.chatField.visible) {
            this.sendText();
            return true;
         }

         if (this.renameField != null && this.renameField.isFocused() && this.renameField.visible) {
            SocialGroups.GroupInfo g = SocialGroups.find(selected);
            if (g != null) {
               this.rename(g);
            }

            return true;
         }

         if (this.createField != null && this.createField.isFocused()) {
            this.create();
            return true;
         }
      }

      return false;
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      if (picking) {
         // The friend list scrolls like a list (wheel down = further down).
         this.pickScroll = Math.max(0, this.pickScroll - (int)Math.signum(amount) * 26);
      } else {
         // The chat scrolls back in time (wheel up = older messages).
         this.chatScroll = Math.max(0, this.chatScroll + (int)Math.signum(amount) * 20);
      }

      return true;
   }

   @Override
   void closed() {
      SocialGroups.viewing = null;
   }
}
