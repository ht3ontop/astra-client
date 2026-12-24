package com.astra.studio;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.online.Friends;
import com.astra.studio.online.OnlineList;
import com.astra.studio.ui.Backgrounds;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.FormattedCharSequence;

public class FriendsScreen extends ScaledScreen {
   private static final int HEADER = 28;
   private static final int LEFT = 128;
   private static final int ROW = 18;
   private static final int LINE = 10;
   private final Screen parent;
   private final List<FriendsScreen.Hot> hots = new ArrayList<>();
   private EditBox nameBox;
   private EditBox textBox;
   private String name = "";
   private String text = "";
   private String note = "";
   private boolean noteGood;
   private long noteAt;
   private long sureAt;
   private String sure = "";
   private UUID chat;
   private boolean showBlocked;
   private boolean sending;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int listScroll;
   private int chatScroll;
   private final com.astra.gui.Glide listGlide = new com.astra.gui.Glide();
   private final com.astra.gui.Glide chatGlide = new com.astra.gui.Glide();

   /** Cuts the click areas added since {@code from} to {@code top..bottom} (a scrolled list). */
   private void clipHots(int from, int top, int bottom) {
      for (int k = this.hots.size() - 1; k >= from; k--) {
         FriendsScreen.Hot h = this.hots.get(k);
         int a = Math.max(h.y1(), top);
         int b = Math.min(h.y2(), bottom);
         if (b <= a) {
            this.hots.remove(k);
         } else {
            this.hots.set(k, new FriendsScreen.Hot(h.x1(), a, h.x2(), b, h.action()));
         }
      }
   }

   private List<FriendsScreen.Line> lines = List.of();
   private String linesFor = "";

   public FriendsScreen(Screen parent) {
      super(Component.literal("Astra - Friends"));
      this.parent = parent;

      for (Friends.Person p : Friends.friends()) {
         if (this.chat == null && Friends.unread(p.id()) > 0) {
            this.chat = p.id();
         }
      }
   }

   public boolean shows(UUID id) {
      return id.equals(this.chat);
   }

   FriendsScreen openForTest(UUID id) {
      this.chat = id;
      return this;
   }

   @Override
   protected void initScaled() {
      this.pw = Math.min(this.vw - 10, 400);
      this.ph = Math.min(this.vh - 10, 250);
      this.px = (this.vw - this.pw) / 2;
      this.py = (this.vh - this.ph) / 2;
      this.nameBox = new EditBox(this.font, this.px + 14, this.py + 28 + 12, 98, 10, Component.literal("Name"));
      this.nameBox.setBordered(false);
      this.nameBox.setMaxLength(16);
      this.nameBox.setTextColor(-920842);
      this.nameBox.setHint(Component.literal(Lang.t("Add a name…", "Name hinzufügen…")).withColor(-10525067));
      this.nameBox.setValue(this.name);
      this.nameBox.setResponder(t -> this.name = t);
      this.addRenderableWidget(this.nameBox);
      int send = this.font.width(sendLabel()) + 14;
      this.textBox = new EditBox(
         this.font,
         this.px + 128 + 20,
         this.py + this.ph - 41,
         this.pw - 128 - 20 - 14 - send - 6,
         10,
         Component.literal(Lang.t("Message", "Nachricht"))
      );
      this.textBox.setBordered(false);
      this.textBox.setMaxLength(120);
      this.textBox.setTextColor(-920842);
      this.textBox.setHint(Component.literal(Lang.t("Write a message…", "Nachricht schreiben…")).withColor(-10525067));
      this.textBox.setValue(this.text);
      this.textBox.setResponder(t -> this.text = t);
      this.addRenderableWidget(this.textBox);
      this.textBox.visible = this.chat != null;
      this.focus(this.chat != null ? this.textBox : this.nameBox);
   }

   private void focus(EditBox box) {
      this.nameBox.setFocused(box == this.nameBox);
      this.textBox.setFocused(box == this.textBox);
      this.setFocused(box);
   }

   private static String sendLabel() {
      return Lang.t("Send", "Senden");
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      this.hots.clear();
      Friends.Person friend = this.chat == null ? null : Friends.friend(this.chat);
      if (this.chat != null && friend == null && Friends.loaded()) {
         this.chat = null;
         this.chatScroll = 0;
      }

      this.textBox.visible = friend != null;
      if (friend == null && this.textBox.isFocused()) {
         this.focus(this.nameBox);
      }

      Theme.windowShadow(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Backgrounds.drawInPanel(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Theme.window(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph, 28);
      Theme.gradientText(ctx, this.font, Lang.t("Friends", "Freunde"), this.px + 16, this.py + 11, Theme.ACCENT_SOFT, Theme.ACCENT_B);
      String key = Lang.t("Key: ", "Taste: ") + Friends.keyName();
      Theme.smallText(
         ctx, this.font, key, this.px + this.pw - 16 - Math.round(this.font.width(key) * 0.75F), this.py + 12, -6511697, 0.75F, false
      );
      this.left(ctx, mx, my);
      this.right(ctx, friend, mx, my);
      int fy = this.py + this.ph - 20;
      String back = Lang.t("Back", "Zurück");
      int bw = this.font.width(back) + 16;
      this.button(ctx, this.px + this.pw - 8 - bw, fy, bw, 15, back, mx, my, this::onClose);
      boolean fresh = !this.note.isEmpty() && Util.getMillis() - this.noteAt < 5000L;
      String shown = fresh ? this.note : Friends.problem();
      if (!shown.isEmpty()) {
         int from = this.px + 128 + 14;
         Theme.smallText(
            ctx,
            this.font,
            Theme.ellipsize(this.font, shown, Math.round((this.px + this.pw - 14 - bw - from) / 0.75F)),
            from,
            fy + 5,
            fresh && this.noteGood ? -10493830 : -680437,
            0.75F,
            false
         );
      }

      this.renderWidgets(ctx, mx, my, delta);
   }

   private void left(GuiGraphics ctx, int mx, int my) {
      int x1 = this.px + 8;
      int x2 = x1 + 128;
      int y = this.py + 28 + 7;
      Theme.round(ctx, x1, y, x2 - 18, y + 16, Theme.withAlpha(-16118766, 0.6F));
      this.button(ctx, x2 - 16, y, 16, 16, "+", mx, my, this::addName);
      boolean more = this.showBlocked || !Friends.blocked().isEmpty();
      int top = y + 20;
      int bottom = this.py + this.ph - (more ? 24 : 8);
      Theme.round(ctx, x1, top, x2, bottom, Theme.withAlpha(-16118766, 0.5F));
      List<Friends.Person> people = new ArrayList<>();
      List<Integer> kinds = new ArrayList<>();
      if (this.showBlocked) {
         collect(people, kinds, Friends.blocked(), 3);
      } else {
         collect(people, kinds, Friends.asking(), 1);
         collect(people, kinds, Friends.friends(), 0);
         collect(people, kinds, Friends.asked(), 2);
      }

      int fit = Math.max(1, (bottom - top - 4) / 18);
      this.listScroll = Math.max(0, Math.min(this.listScroll, people.size() - fit));

      // Smooth scrolling: the rows glide; their click areas are cut to what can be seen.
      int listDrawn = this.listGlide.follow(this.listScroll * 18);
      int hotsBefore = this.hots.size();
      ctx.enableScissor(x1, top + 2, x2, top + 2 + fit * 18);
      for (int i = listDrawn / 18; i < people.size() && i <= listDrawn / 18 + fit; i++) {
         this.row(ctx, people.get(i), x1 + 2, top + 2 + i * 18 - listDrawn, x2 - 2, mx, my, kinds.get(i));
      }

      ctx.disableScissor();
      this.clipHots(hotsBefore, top + 2, top + 2 + fit * 18);
      if (people.size() > fit) {
         int h = bottom - top - 4;
         int bar = Math.max(10, h * fit / people.size());
         int by = top + 2 + (h - bar) * listDrawn / ((people.size() - fit) * 18);
         ctx.fill(x2 - 2, by, x2 - 1, by + bar, Theme.withAlpha(-1, 0.35F));
      }

      if (people.isEmpty()) {
         String none = this.showBlocked
            ? Lang.t("Nobody is blocked.", "Niemand ist blockiert.")
            : (Friends.loaded() ? Lang.t("No friends yet.", "Noch keine Freunde.") : "...");
         Theme.smallText(ctx, this.font, none, x1 + (128 - Math.round(this.font.width(none) * 0.75F)) / 2, top + 12, -6511697, 0.75F, false);
      }

      if (more) {
         String s = this.showBlocked ? Lang.t("< Friends", "< Freunde") : Lang.t("Blocked: ", "Blockiert: ") + Friends.blocked().size();
         this.button(ctx, x1, bottom + 4, 128, 15, s, mx, my, () -> {
            this.showBlocked = !this.showBlocked;
            this.listScroll = 0;
         });
      }
   }

   private static void collect(List<Friends.Person> people, List<Integer> kinds, List<Friends.Person> from, int kind) {
      for (Friends.Person p : from) {
         people.add(p);
         kinds.add(kind);
      }
   }

   private void row(GuiGraphics ctx, Friends.Person p, int x1, int y, int x2, int mx, int my, int kind) {
      boolean hover = mx >= x1 && mx < x2 && my >= y && my < y + 18 - 1;
      boolean active = kind == 0 && p.id().equals(this.chat);
      ctx.fill(x1, y, x2, y + 18 - 1, active ? Theme.ITEM_SELECTED : Theme.withAlpha(-1, hover && kind == 0 ? 0.14F : (kind == 1 ? 0.12F : 0.05F)));
      Identifier skin = OnlineList.person(p.id()).skin().body().texturePath();
      ctx.blit(RenderPipelines.GUI_TEXTURED, skin, x1 + 3, y + 4, 8.0F, 8.0F, 9, 9, 8, 8, 64, 64, -1);
      ctx.blit(RenderPipelines.GUI_TEXTURED, skin, x1 + 3, y + 4, 40.0F, 8.0F, 9, 9, 8, 8, 64, 64, -1);
      int end = x2 - 4;
      if (kind == 1) {
         end -= 30;
         this.button(
            ctx,
            x2 - 32,
            y + 2,
            14,
            13,
            "+",
            mx,
            my,
            () -> Friends.act("accept", p.id(), e -> this.said(e, Lang.t("You are friends now: ", "Ihr seid jetzt Freunde: ") + p.name()))
         );
         this.button(
            ctx, x2 - 16, y + 2, 14, 13, "x", mx, my, () -> Friends.act("remove", p.id(), e -> this.said(e, Lang.t("Request declined.", "Anfrage abgelehnt.")))
         );
      } else if (kind != 0) {
         end -= 15;
         this.button(
            ctx,
            x2 - 16,
            y + 2,
            14,
            13,
            "x",
            mx,
            my,
            () -> Friends.act(
               kind == 2 ? "remove" : "unblock",
               p.id(),
               e -> this.said(
                  e,
                  kind == 2 ? Lang.t("Request taken back.", "Anfrage zurückgenommen.") : Lang.t("Not blocked anymore: ", "Nicht mehr blockiert: ") + p.name()
               )
            )
         );
      } else {
         int n = Friends.unread(p.id());
         if (n > 0) {
            String s = n > 99 ? "99" : String.valueOf(n);
            int w = this.font.width(s) + 6;
            Theme.round(ctx, x2 - 4 - w, y + 3, x2 - 4, y + 14, -1750963);
            ctx.drawString(this.font, s, x2 - 4 - w + 3, y + 5, -1, false);
            end -= w + 4;
         }

         this.hots.add(new FriendsScreen.Hot(x1, y, x2, y + 18 - 1, () -> this.open(p.id())));
      }

      int tx = x1 + 16;
      if (kind != 1 && kind != 2) {
         String shown = Theme.ellipsize(this.font, p.name(), end - tx - 8);
         ctx.drawString(this.font, shown, tx, y + 5, p.online() ? -920842 : -6511697, false);
         if (p.online()) {
            int dx = tx + this.font.width(shown) + 4;
            ctx.fill(dx, y + 7, dx + 4, y + 11, -10493830);
         }
      } else {
         ctx.drawString(this.font, Theme.ellipsize(this.font, p.name(), end - tx), tx, y + 1, -920842, false);
         Theme.smallText(
            ctx,
            this.font,
            kind == 1 ? Lang.t("asks you", "fragt dich") : Lang.t("not answered yet", "noch keine Antwort"),
            tx,
            y + 10,
            -6511697,
            0.6F,
            false
         );
      }
   }

   private void right(GuiGraphics ctx, Friends.Person p, int mx, int my) {
      int x1 = this.px + 128 + 14;
      int x2 = this.px + this.pw - 8;
      int y1 = this.py + 28 + 7;
      int y2 = this.py + this.ph - 48;
      if (p == null) {
         int y3 = this.py + this.ph - 25;
         Theme.round(ctx, x1, y1, x2, y3, Theme.withAlpha(-16118766, 0.5F));
         String[] info = Friends.friends().isEmpty()
            ? new String[]{
               Lang.t("Type a Minecraft name on the left and press +.", "Gib links einen Minecraft-Namen ein und drück auf +."),
               Lang.t("When the person accepts, you can write each other.", "Nimmt die Person an, könnt ihr euch schreiben."),
               Lang.t("Both need this mod.", "Beide brauchen diese Mod.")
            }
            : new String[]{Lang.t("Click a friend to write.", "Klick einen Freund an, um zu schreiben.")};
         int y = (y1 + y3) / 2 - info.length * 6;

         for (String s : info) {
            Theme.smallText(ctx, this.font, s, x1 + (x2 - x1 - Math.round(this.font.width(s) * 0.8F)) / 2, y, -6511697, 0.8F, false);
            y += 12;
         }
      } else {
         int bx = x2;

         for (String what : new String[]{"block", "remove"}) {
            boolean again = this.sure.equals(what) && Util.getMillis() - this.sureAt < 3000L;
            String label = what.equals("block") ? Lang.t("Block", "Blockieren") : Lang.t("Remove", "Entfernen");
            int w = this.font.width(label) + 10;
            bx -= w;
            this.button(
               ctx,
               bx,
               y1,
               w,
               14,
               again ? Lang.t("Sure?", "Sicher?") : label,
               mx,
               my,
               () -> {
                  if (!again) {
                     this.sure = what;
                     this.sureAt = Util.getMillis();
                  } else {
                     this.sure = "";
                     Friends.act(
                        what,
                        p.id(),
                        e -> this.said(e, (what.equals("block") ? Lang.t("Blocked: ", "Blockiert: ") : Lang.t("Removed: ", "Entfernt: ")) + p.name())
                     );
                  }
               }
            );
            bx -= 4;
         }

         ctx.drawString(this.font, Theme.ellipsize(this.font, p.name(), bx - x1 - 4), x1 + 2, y1 + 3, -920842, false);
         y1 += 18;
         Theme.round(ctx, x1, y1, x2, y2, Theme.withAlpha(-16118766, 0.62F));
         this.build(p.id(), x2 - x1 - 16);
         int fit = Math.max(1, (y2 - y1 - 6) / 10);
         this.chatScroll = Math.max(0, Math.min(this.chatScroll, this.lines.size() - fit));
         // Smooth scrolling: the messages glide, cut off at the chat's edges.
         int chatDrawn = this.chatGlide.follow(this.chatScroll * 10);
         int to = Math.min(this.lines.size(), this.lines.size() - chatDrawn / 10 + 1);
         int from = Math.max(0, to - fit - 2);
         int y = y2 - 3 - (this.lines.size() - from) * 10 + chatDrawn;
         ctx.enableScissor(x1, y2 - 3 - fit * 10 - 1, x2, y2 - 3);


         for (int i = from; i < to; y += 10) {
            FriendsScreen.Line l = this.lines.get(i);
            if (l.text() != null) {
               int lx = l.mine() ? x2 - 8 - l.width() : x1 + 8;
               ctx.fill(lx - 3, y - 1, lx + l.width() + 3, y + 10 - 1, l.mine() ? -1339073584 : -1338820022);
               ctx.drawString(this.font, l.text(), lx, y, -1, false);
               if (l.time() != null) {
                  int w = Math.round(this.font.width(l.time()) * 0.6F);
                  Theme.smallText(ctx, this.font, l.time(), l.mine() ? lx - 7 - w : lx + l.width() + 7, y + 2, -6511697, 0.6F, false);
               }
            }

            i++;
         }

         ctx.disableScissor();
         if (this.lines.isEmpty()) {
            String s = Lang.t("Say hello! Messages are deleted after 3 days.", "Sag hallo! Nachrichten werden nach 3 Tagen gelöscht.");
            Theme.smallText(
               ctx, this.font, s, x1 + (x2 - x1 - Math.round(this.font.width(s) * 0.75F)) / 2, (y1 + y2) / 2 - 3, -6511697, 0.75F, false
            );
         }

         if (this.chatScroll == 0) {
            Friends.seen(p.id());
         }

         int send = this.font.width(sendLabel()) + 14;
         int iy = this.py + this.ph - 45;
         Theme.round(ctx, x1, iy, x2 - send - 4, iy + 17, Theme.withAlpha(-16118766, 0.62F));
         this.button(ctx, x2 - send, iy, send, 17, sendLabel(), mx, my, this::send);
      }
   }

   private void build(UUID id, int width) {
      String what = id + "|" + Friends.changes() + "|" + width;
      if (!what.equals(this.linesFor)) {
         this.linesFor = what;
         List<FriendsScreen.Line> out = new ArrayList<>();
         ZoneId zone = ZoneId.systemDefault();
         LocalDate today = LocalDate.now(zone);

         for (Friends.Msg m : Friends.chat(id)) {
            ZonedDateTime at = Instant.ofEpochSecond(m.at()).atZone(zone);
            String time = at.format(DateTimeFormatter.ofPattern(at.toLocalDate().equals(today) ? "HH:mm" : "dd.MM. HH:mm"));
            List<FormattedCharSequence> parts = this.font.split(Component.literal(m.text()), width * 3 / 4);
            if (!out.isEmpty()) {
               out.add(new FriendsScreen.Line(null, false, null, 0));
            }

            int w = 0;

            for (FormattedCharSequence s : parts) {
               w = Math.max(w, this.font.width(s));
            }

            for (int i = 0; i < parts.size(); i++) {
               out.add(new FriendsScreen.Line(parts.get(i), m.mine(), i == parts.size() - 1 ? time : null, w));
            }
         }

         this.lines = out;
      }
   }

   private void open(UUID id) {
      this.chat = id;
      this.chatScroll = 0;
      this.chatGlide.jump(0);
      this.sure = "";
      this.textBox.visible = true;
      this.focus(this.textBox);
   }

   private void said(String err, String good) {
      this.note = err.isEmpty() ? good : err;
      this.noteGood = err.isEmpty();
      this.noteAt = Util.getMillis();
   }

   private void addName() {
      String n = this.name.trim();
      if (!n.isEmpty()) {
         if (!n.matches("[A-Za-z0-9_]{1,16}")) {
            this.said(Friends.text("name"), "");
         } else {
            Friends.add(n, e -> {
               this.said(e, Lang.t("Request sent to ", "Anfrage geschickt an ") + n);
               if (e.isEmpty() && this.name.trim().equals(n)) {
                  this.nameBox.setValue("");
               }
            });
         }
      }
   }

   private void send() {
      String t = this.text.trim();
      if (!t.isEmpty() && this.chat != null && !this.sending) {
         this.sending = true;
         Friends.send(this.chat, t, e -> {
            this.sending = false;
            if (!e.isEmpty()) {
               this.said(e, "");
            } else {
               this.chatScroll = 0;
               if (this.text.trim().equals(t)) {
                  this.textBox.setValue("");
               }
            }
         });
      }
   }

   private void button(GuiGraphics ctx, int x, int y, int w, int h, String label, int mx, int my, Runnable action) {
      boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
      Theme.round(ctx, x, y, x + w, y + h, hover ? Theme.CARD_HOVER : Theme.CARD);
      ctx.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + (h - 8) / 2, hover ? -920842 : -6511697, false);
      this.hots.add(new FriendsScreen.Hot(x, y, x + w, y + h, action));
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      if (click.button() == 0) {
         for (FriendsScreen.Hot h : this.hots) {
            if (click.x() >= h.x1() && click.x() < h.x2() && click.y() >= h.y1() && click.y() < h.y2()) {
               if (ModConfig.get().sounds) {
                  Compat.playClick();
               }

               h.action().run();
               return true;
            }
         }
      }

      return super.mouseClickedScaled(click, doubled);
   }

   @Override
   protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (mouseX < this.px + 128 + 10) {
         this.listScroll = this.listScroll - (int)Math.signum(vertical);
      } else {
         this.chatScroll = this.chatScroll + (int)Math.signum(vertical) * 3;
      }

      return true;
   }

   public boolean keyPressed(KeyEvent input) {
      if (input.key() != 257 && input.key() != 335) {
         return super.keyPressed(input);
      } else {
         if (this.nameBox.isFocused()) {
            this.addName();
         } else {
            this.send();
         }

         return true;
      }
   }

   public void onClose() {
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }

   private record Line(FormattedCharSequence text, boolean mine, String time, int width) {
   }
}
