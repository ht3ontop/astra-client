package com.astra.gui;

import com.astra.Group;
import com.astra.MenuTheme;
import com.astra.studio.cosmetic.MediaCosmetics;
import com.astra.studio.preview.StylePreviews;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * The Wardrobe page: you on the left, on the right the slots as tabs, a search and a filter, and every
 * cosmetic of that slot as a card (Astra's own and the studio ones together). A click puts it on.
 */
final class WardrobePage {
   private static final int CW = 70;
   private static final int CH = 74;
   private static final int GAP_X = 75;
   private static final int GAP_Y = 79;
   private static final float TAB_SCALE = 0.75F;

   /** One tab: Astra cosmetic kinds plus the studio cosmetics that belong there. */
   private record Tab(String name, List<String> kinds, Predicate<com.astra.studio.cosmetic.Cosmetics.Def> studio) {
   }

   /** Studio cosmetics taken out of the Wardrobe (2.0.95). */
   static final java.util.Set<String> REMOVED_STUDIO = java.util.Set.of("cape_astra", "cape_astra_neon", "cape_flame", "cape_ocean", "bandana_mask");

   private static boolean capeId(com.astra.studio.cosmetic.Cosmetics.Def d) {
      return d.id().contains("cape");
   }

   private static final List<Tab> TABS = List.of(
      new Tab("Capes", List.of("cape"), d -> d.slot() == com.astra.studio.cosmetic.Cosmetics.Slot.BACK && capeId(d) && !d.wings()),
      new Tab("Wings", List.of("wings"), d -> d.slot() == com.astra.studio.cosmetic.Cosmetics.Slot.BACK && d.wings()),
      new Tab("Head", List.of("hat"), d -> d.slot() == com.astra.studio.cosmetic.Cosmetics.Slot.HEAD),
      new Tab("Face", List.of("face"), d -> d.slot() == com.astra.studio.cosmetic.Cosmetics.Slot.FACE),
      new Tab("Back", List.of("back"), d -> d.slot() == com.astra.studio.cosmetic.Cosmetics.Slot.BACK && !capeId(d) && !d.wings()),
      new Tab("Tail", List.of(), d -> d.slot() == com.astra.studio.cosmetic.Cosmetics.Slot.TAIL),
      new Tab("Companion", List.of("pet"), d -> d.slot() == com.astra.studio.cosmetic.Cosmetics.Slot.PET),
      new Tab("Pocket Player", List.of("mini"), d -> false),
      new Tab("Aura", List.of("aura"), d -> d.slot() == com.astra.studio.cosmetic.Cosmetics.Slot.AURA),
      new Tab("Nametag", List.of("nametag"), d -> false),
      new Tab("Emotes", List.of(), d -> false)
   );

   private boolean emoteTab() {
      return this.tab().name().equals("Emotes");
   }

   /** The emote card under the mouse (last frame): the figure on the left does it. */
   private static com.astra.Emotes.Emote hoverEmote;
   private static com.astra.Emotes.Emote shownEmote;
   private static long emoteSince;
   private String emoteMsg;
   private long emoteMsgAt;

   /** One card: an Astra cosmetic, a studio cosmetic, or None (both null). */
   private record Entry(String kind, com.astra.Cosmetics.Cosmetic astra, com.astra.studio.cosmetic.Cosmetics.Def studio, com.astra.Emotes.Emote emote) {
      Entry(String kind, com.astra.Cosmetics.Cosmetic astra, com.astra.studio.cosmetic.Cosmetics.Def studio) {
         this(kind, astra, studio, null);
      }

      String name() {
         return this.emote != null ? this.emote.name() : this.astra != null ? this.astra.name() : this.studio != null ? this.studio.en() : "None";
      }

      boolean owned() {
         if (this.emote != null) {
            return com.astra.Shop.owns("emote", this.emote.id());
         }

         if (this.astra != null) {
            return com.astra.Shop.owns(this.kind, this.astra.id());
         }

         return this.studio == null || !MediaCosmetics.locked(this.studio);
      }
   }

   static int tab;
   static String query = "";
   /** 0 all, 1 owned, 2 not owned. */
   static int filter;
   private static int scroll;
   private static final Glide GLIDE = new Glide();
   /** The grid's scroll as drawn last frame, in pixels (clicks hit what is shown). */
   private static int drawnPx;


   private final MenuShell shell;
   private final AstraScreen screen;
   private EditBox search;
   private int x0;
   private int y0;
   private int x1;
   private int y1;
   private int split;
   private int gridX;
   private int gridY;
   private int cols;
   private int rows;
   private List<Entry> list = List.of();
   private final List<int[]> tabRects = new ArrayList<>();
   private int filterX;
   private int filterW;
   private final List<Object[]> buttons = new ArrayList<>();
   private long lockedAt;

   WardrobePage(MenuShell shell, AstraScreen screen) {
      this.shell = shell;
      this.screen = screen;
   }

   private Tab tab() {
      return TABS.get(Math.floorMod(tab, TABS.size()));
   }

   void init(int x0, int y0, int x1, int y1) {
      Font font = Minecraft.getInstance().font;
      last = this;
      this.x0 = x0;
      this.y0 = y0;
      this.x1 = x1;
      this.y1 = y1;
      this.split = x0 + Math.max(96, (x1 - x0) * 26 / 100);
      int rx = this.split + 10;
      // the tabs, wrapping onto more rows when they don't fit
      this.tabRects.clear();
      int tx = rx;
      int ty = y0;
      for (int i = 0; i < TABS.size(); i++) {
         int w = Math.round(font.width(TABS.get(i).name()) * TAB_SCALE) + 8;
         if (tx + w > x1 && tx > rx) {
            tx = rx;
            ty += 14;
         }

         this.tabRects.add(new int[]{tx, ty, w, 12});
         tx += w + 3;
      }

      int sy = ty + 17;
      String f = filterLabel();
      this.filterW = font.width(f) + 10;
      this.filterX = x1 - this.filterW;
      this.search = new EditBox(font, rx + 18, sy + 3, this.filterX - rx - 26, 10, Component.literal("Search"));
      this.search.setBordered(false);
      LabFields.mark(this.search);
      this.search.setMaxLength(40);
      this.search.setValue(query);
      this.search.setHint(Component.literal("Search cosmetics…").withStyle(ChatFormatting.DARK_GRAY));
      this.search.setResponder(t -> {
         query = t;
         scroll = 0;
         GLIDE.jump(0);
         this.rebuildList();
      });
      this.screen.addPanelWidget(this.search);
      this.gridX = rx;
      this.gridY = sy + 30;
      this.cols = Math.max(1, (x1 - rx + 5) / GAP_X);
      this.rows = Math.max(1, (y1 - this.gridY + 5) / GAP_Y);
      this.rebuildList();
   }

   private static String filterLabel() {
      return new String[]{"▼ All", "✔ Owned", "🔒 Not owned"}[filter];
   }

   private void rebuildList() {
      Tab t = this.tab();
      String q = query.trim().toLowerCase(Locale.ROOT);
      List<Entry> owned = new ArrayList<>();
      List<Entry> rest = new ArrayList<>();
      if (this.emoteTab()) {
         for (com.astra.Emotes.Emote em : com.astra.Emotes.ALL) {
            if (!com.astra.Shop.disabled("emote", em.id())) {
               Entry e = new Entry("emote", null, null, em);
               (e.owned() ? owned : rest).add(e);
            }
         }
      }

      for (String kind : t.kinds()) {
         for (com.astra.Cosmetics.Cosmetic c : com.astra.Cosmetics.ofKind(kind)) {
            if (com.astra.Shop.disabled(kind, c.id()) || com.astra.Cosmetics.isMcCape(c) && !com.astra.Vip.owner() && !com.astra.Vip.admin()) {
               continue;
            }

            Entry e = new Entry(kind, c, null);
            (e.owned() ? owned : rest).add(e);
         }
      }

      try {
         for (com.astra.studio.cosmetic.Cosmetics.Def d : com.astra.studio.cosmetic.Cosmetics.ALL) {
            if (t.studio().test(d) && !REMOVED_STUDIO.contains(d.id()) && !"Own Cape".equals(d.en()) && !"Own Wings".equals(d.en())) {
               Entry e = new Entry(null, null, d);
               (e.owned() ? owned : rest).add(e);
            }
         }
      } catch (RuntimeException e) {
         // the studio cosmetics couldn't load: Astra's own still show
      }

      List<Entry> all = new ArrayList<>();
      all.addAll(owned);
      all.addAll(rest);
      all.removeIf(e -> !q.isEmpty() && !e.name().toLowerCase(Locale.ROOT).contains(q));
      all.removeIf(e -> filter == 1 && !e.owned() || filter == 2 && e.owned());
      // pictures of the whole tab decoded in the background: the cards fill in at once
      com.astra.Cosmetics.prefetch(all.stream().filter(e -> e.astra() != null).map(Entry::astra).toList());
      if (!this.emoteTab()) {
         all.add(0, new Entry(null, null, null));
      }
      this.list = all;
      int total = (all.size() + this.cols - 1) / this.cols;
      scroll = Math.max(0, Math.min(scroll, total - this.rows));
   }

   private boolean selected(Entry e) {
      if (e.emote() != null) {
         return com.astra.Emotes.onWheel(e.emote());
      }

      if (e.astra() != null) {
         return com.astra.Cosmetics.mine(e.kind()) == e.astra().id();
      }

      if (e.studio() != null) {
         return e.studio().id().equals(com.astra.studio.cosmetic.Cosmetics.selectedId(e.studio().slot()));
      }

      // None: nothing of this tab is worn
      for (String kind : this.tab().kinds()) {
         if (com.astra.Cosmetics.mine(kind) != 0) {
            return false;
         }
      }

      return this.studioWorn() == null;
   }

   /** The studio cosmetic worn that belongs to this tab, or null. */
   private com.astra.studio.cosmetic.Cosmetics.Def studioWorn() {
      try {
         for (com.astra.studio.cosmetic.Cosmetics.Slot s : com.astra.studio.cosmetic.Cosmetics.Slot.values()) {
            com.astra.studio.cosmetic.Cosmetics.Def d = com.astra.studio.cosmetic.Cosmetics.byId(com.astra.studio.cosmetic.Cosmetics.selectedId(s));
            if (d != null && this.tab().studio().test(d)) {
               return d;
            }
         }
      } catch (RuntimeException e) {
         // no studio cosmetics
      }

      return null;
   }

   void render(GuiGraphics ctx, int mx, int my, double time) {
      Minecraft mc = Minecraft.getInstance();
      Font font = mc.font;
      boolean lab = com.astra.gui.lab.Lab.on() && !com.astra.gui.lab.Lab.drawing();
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      // you, on the left
      if (lab) {
         com.astra.gui.lab.Lab.begin(ctx);
         float pr = Math.min(d.cardRadius * 0.6F, 14.0F);
         com.astra.gui.lab.Lab.rect(this.x0, this.y0, this.split - this.x0, this.y1 - this.y0, pr, d.panel, d.panelLow);
         com.astra.gui.lab.Lab.border(this.x0, this.y0, this.split - this.x0, this.y1 - this.y0, pr, 1.0F, d.panelLine, d.panelLineLow);
         com.astra.gui.lab.Lab.end();
      } else {
         MenuShell.rnd(ctx, this.x0, this.y0, this.split - this.x0, this.y1 - this.y0, MenuShell.CARD);
      }

      int figBottom = this.y1 - 44;
      if (this.emoteTab()) {
         if (hoverEmote != null && hoverEmote != shownEmote) {
            shownEmote = hoverEmote;
         }

         com.astra.Emotes.setMenuPreview(shownEmote);
      }

      if (mc.player != null) {
         this.screen.livePreviewAt(ctx, this.x0 + 4, this.y0 + 4, this.split - 4, figBottom, mx, time);
      } else {
         TitleWardrobe.model(ctx, this.x0 + 4, this.y0 + 4, this.split - 4, figBottom, mx, my);
      }

      if (this.emoteTab()) {
         com.astra.Emotes.setMenuPreview(null);
         if (shownEmote != null && lab) {
            com.astra.gui.lab.Lab.begin(ctx);
            String en = com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.SEMIBOLD, 8.0F, shownEmote.name(), this.split - this.x0 - 12.0F);
            LabUi.centered(com.astra.gui.lab.Lab.SEMIBOLD, 8.0F, en, (this.x0 + this.split) / 2.0F, figBottom - 24.0F, d.text);
            com.astra.gui.lab.Lab.end();
         } else if (shownEmote != null) {
            ctx.drawCenteredString(font, font.plainSubstrByWidth(shownEmote.name(), this.split - this.x0 - 12), (this.x0 + this.split) / 2, figBottom - 12, -1);
         }
      }

      // buttons under you
      this.buttons.clear();
      String[][] labels = {{"Remove all", "Emotes"}, {"Skin", "Creator"}};
      Runnable[][] acts = {{this::removeAll, () -> {
         tabForTest("Emotes");
         scroll = 0;
         GLIDE.jump(0);
         this.rebuildList();
      }}, {() -> this.screen.openGroup(Group.SKIN), () -> this.screen.openGroup(Group.CREATOR_CODE)}};
      int bw = (this.split - this.x0 - 12) / 2;
      if (lab) {
         com.astra.gui.lab.Icon[][] icons = {{com.astra.gui.lab.Icon.CLOSE, com.astra.gui.lab.Icon.HAND}, {com.astra.gui.lab.Icon.USER, com.astra.gui.lab.Icon.STAR}};
         com.astra.gui.lab.Lab.begin(ctx);
         for (int r = 0; r < 2; r++) {
            for (int c = 0; c < 2; c++) {
               int bx = this.x0 + 4 + c * (bw + 4);
               int by = figBottom + 4 + r * 18;
               LabUi.button("wardrobe:" + labels[r][c], labels[r][c], icons[r][c], bx, by, bw, 15.0F, mx, my, false);
               this.buttons.add(new Object[]{new int[]{bx, by, bw, 15}, acts[r][c]});
            }
         }

         com.astra.gui.lab.Lab.end();
      }

      for (int r = 0; r < (lab ? 0 : 2); r++) {
         for (int c = 0; c < 2; c++) {
            int bx = this.x0 + 4 + c * (bw + 4);
            int by = figBottom + 4 + r * 18;
            boolean h = mx >= bx && mx < bx + bw && my >= by && my < by + 15;
            MenuShell.rnd(ctx, bx, by, bw, 15, h ? MenuShell.CARD_HOVER : 0x30FFFFFF);
            ctx.drawCenteredString(font, font.plainSubstrByWidth(labels[r][c], bw - 4), bx + bw / 2, by + 4, -1);
            this.buttons.add(new Object[]{new int[]{bx, by, bw, 15}, acts[r][c]});
         }
      }

      // tabs
      int accent = MenuTheme.accent() | 0xFF000000;
      if (lab) {
         this.renderLabBar(ctx, mx, my, d);
      }

      for (int i = 0; i < (lab ? 0 : this.tabRects.size()); i++) {
         int[] r = this.tabRects.get(i);
         boolean on = i == Math.floorMod(tab, TABS.size());
         boolean h = mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
         MenuShell.rnd(ctx, r[0], r[1], r[2], r[3], on ? AstraScreen.withAlpha(accent, 0xC0) : h ? MenuShell.CARD_HOVER : MenuShell.CARD);
         String name = TABS.get(i).name();
         com.astra.compat.Gui.push(ctx);
         com.astra.compat.Gui.translate(ctx, r[0] + r[2] / 2.0F - font.width(name) * TAB_SCALE / 2.0F, r[1] + 3);
         com.astra.compat.Gui.scale(ctx, TAB_SCALE, TAB_SCALE);
         ctx.drawString(font, name, 0, 0, on ? -1 : MenuTheme.text(), false);
         com.astra.compat.Gui.pop(ctx);
      }

      // search and filter
      int sy = this.search.getY() - 3;
      if (!lab) {
      MenuShell.rnd(ctx, this.gridX, sy, this.filterX - this.gridX - 6, 16, MenuShell.CARD);
      ctx.drawString(font, "⌕", this.gridX + 6, sy + 4, MenuShell.SUB, false);
      boolean fh = mx >= this.filterX && mx < this.filterX + this.filterW && my >= sy && my < sy + 16;
      MenuShell.rnd(ctx, this.filterX, sy, this.filterW, 16, fh ? MenuShell.CARD_HOVER : MenuShell.CARD);
      ctx.drawString(font, filterLabel(), this.filterX + 5, sy + 4, MenuTheme.text(), false);
      }

      // status line: what a click did, or how many there are
      Component st = this.screen.cosmeticStatus();
      boolean lock = net.minecraft.util.Util.getMillis() - this.lockedAt < 2500L;
      String line = lock ? "This one comes with Astra+" : (st != null && !st.getString().isEmpty() ? null : (this.list.size() - 1) + " cosmetics · click to wear, click again for settings");
      if (this.emoteTab()) {
         boolean fresh = this.emoteMsg != null && net.minecraft.util.Util.getMillis() - this.emoteMsgAt < 3000L;
         line = fresh ? this.emoteMsg : this.list.size() + " emotes · hover to see it on you, click to put it on your emote wheel";
         st = null;
      }
      if (lab) {
         String txt = line != null ? line : st.getString();
         txt = txt.replace(" \u00b7 ", "  -  ").replaceFirst("^[^A-Za-z0-9]+", "");
         int col = line != null ? (lock ? 0xFFFFD25C : d.muted) : 0xFF7CE38B;
         com.astra.gui.lab.Lab.begin(ctx);
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.0F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 7.0F, txt, this.x1 - this.gridX), this.gridX, this.gridY - 6.5F, col);
         com.astra.gui.lab.Lab.end();
      } else if (line != null) {
         ctx.drawString(font, font.plainSubstrByWidth(line, this.x1 - this.gridX), this.gridX, this.gridY - 11, lock ? 0xFFFFD25C : MenuShell.SUB, false);
      } else {
         ctx.drawString(font, font.substrByWidth(st, this.x1 - this.gridX).getString(), this.gridX, this.gridY - 11, 0xFF7CE38B, false);
      }

      // the cards
      cardTexts = lab ? new java.util.ArrayList<>() : null;
      ctx.enableScissor(this.gridX - 4, this.gridY - 2, this.x1 + 2, this.y1);
      int n = this.list.size();
      com.astra.Emotes.Emote hovNow = null;
      // Smooth scrolling: the card rows glide (clicks use the same drawn place).
      drawnPx = GLIDE.follow(scroll * GAP_Y);
      int first = drawnPx / GAP_Y;
      for (int r = 0; r <= this.rows + 1; r++) {
         for (int c = 0; c < this.cols; c++) {
            int i = (first + r) * this.cols + c;
            if (i >= n) {
               break;
            }

            int x = this.gridX + c * GAP_X;
            int y = this.gridY + (first + r) * GAP_Y - drawnPx;
            if (y >= this.y1) {
               break;
            }

            Entry e = this.list.get(i);
            boolean sel = this.selected(e);
            boolean hov = mx >= x && mx < x + CW && my >= y && my < y + CH && my < this.y1 && my >= this.gridY;
            if (e.emote() != null) {
               this.emoteCard(ctx, e, x, y, sel, hov);
               if (hov) {
                  hovNow = e.emote();
               }
            } else if (e.studio() == null && (e.astra() != null || this.tab().kinds().size() > 0)) {
               this.screen.drawCosCard(ctx, e.astra(), e.astra() != null ? e.kind() : this.tab().kinds().get(0), x, y, sel, hov, time);
            } else {
               this.studioCard(ctx, e, x, y, sel, hov, time);
            }
         }
      }

      ctx.disableScissor();
      if (lab) {
         java.util.List<Object[]> texts = cardTexts;
         cardTexts = null;
         com.astra.gui.lab.Lab.begin(ctx);
         com.astra.gui.lab.Lab.clip(this.gridX - 4, this.gridY - 2, this.x1 + 6 - this.gridX, this.y1 - this.gridY + 2);
         for (Object[] t : texts) {
            labCardText(d, (String)t[0], (Float)t[1], (Float)t[2], (Boolean)t[3], (String)t[4], (Integer)t[5], (Boolean)t[6]);
         }

         com.astra.gui.lab.Lab.unclip();
         com.astra.gui.lab.Lab.end();
      }

      if (hovNow != hoverEmote) {
         emoteSince = net.minecraft.util.Util.getMillis();
         if (hovNow != null) {
            HoverSound.hover("emote:" + hovNow.id());
         }
      }

      hoverEmote = hovNow;
      int total = (n + this.cols - 1) / this.cols;
      if (total > this.rows) {
         int gh = this.rows * GAP_Y - 5;
         int barH = Math.max(14, gh * this.rows / total);
         int barY = this.gridY + (gh - barH) * drawnPx / Math.max(1, (total - this.rows) * GAP_Y);
         int bx = Math.min(this.x1 - 1, this.gridX + this.cols * GAP_X);
         if (lab) {
            com.astra.gui.lab.Lab.begin(ctx);
            LabUi.scrollbar(bx, this.gridY, gh, drawnPx / (float)GAP_Y, total - this.rows, this.rows);

            com.astra.gui.lab.Lab.end();
         } else {
            MenuShell.rnd(ctx, bx, this.gridY, 3, gh, MenuShell.CARD);
            MenuShell.rnd(ctx, bx, barY, 3, barH, accent);
         }
      }
   }

   /** An emote: you doing it (it plays while the mouse is on it), its name, and whether it is on your wheel. */
   private void emoteCard(GuiGraphics ctx, Entry e, int x, int y, boolean sel, boolean hov) {
      Font font = Minecraft.getInstance().font;
      MenuTheme.shadow(ctx, x, y, CW, CH, 7, 5, hov ? 70 : 45);
      AstraScreen.round(ctx, x, y, CW, CH, hov ? MenuTheme.cardHover() : MenuTheme.card());
      PreviewMotion.stage(ctx, x + 4, y + 3, 62, 44, hov ? 1.0F : 0.0F, sel);
      AstraScreen.outline(ctx, x, y, CW, CH, sel ? MenuTheme.accent() | 0xFF000000 : (hov ? AstraScreen.withAlpha(MenuTheme.accent2(), 176) : MenuTheme.cardHover()));
      int by1 = Math.max(y + 3, this.gridY - 2);
      int by2 = Math.min(y + 47, this.y1);
      if (by2 > by1 + 4) {
         ctx.enableScissor(x + 4, by1, x + 66, by2);
         try {
            EmoteThumbs.draw(ctx, e.emote(), x + 4, y + 3, 62, 44, hov ? (net.minecraft.util.Util.getMillis() - emoteSince) / 1000.0F : -1.0F);
         } catch (RuntimeException ex) {
            // a thumbnail that can't draw still leaves its card
         }

         ctx.disableScissor();
      }

      boolean owned = e.owned();
      boolean offered = owned || com.astra.Shop.inShop("emote", e.emote().id());
      boolean asking0 = !owned && offered && pendingEmote == e.emote() && System.currentTimeMillis() - pendingEmoteAt <= 5000L;
      if (queueCardText(e.name(), x + 35, y, sel, sel ? "\u2714 on wheel" : owned ? "owned" : asking0 ? "click to buy" : offered ? "\u26c1 " + com.astra.Shop.price("emote", e.emote().id()) : "\ud83d\udd12 locked",
         sel ? -9444448 : owned ? MenuTheme.subtext() : asking0 ? 0xFF7CE38B : offered ? 0xFFFFD25C : 0xFF808080, false)) {
         return;
      }

      AstraScreen.cardName(ctx, font, e.name(), x + 35, y + 49, 64, sel ? -1 : MenuTheme.subtext(), hov);
      boolean asking = !owned && offered && pendingEmote == e.emote() && System.currentTimeMillis() - pendingEmoteAt <= 5000L;
      String sub = sel ? "✔ on wheel" : owned ? "owned" : asking ? "click to buy" : offered ? "⛁ " + com.astra.Shop.price("emote", e.emote().id()) : "🔒 locked";
      ctx.drawCenteredString(font, sub, x + 35, y + 61, sel ? -9444448 : owned ? MenuTheme.subtext() : asking ? 0xFF7CE38B : offered ? 0xFFFFD25C : 0xFF808080);
   }

   private static com.astra.Emotes.Emote pendingEmote;
   private static long pendingEmoteAt;

   /**
    * Click on an emote: onto the wheel (first free place) or off it again; not yours yet: buy it right here (first
    * click asks, a second click within 5 s buys). Everything stays on this page: the figure on the left does the
    * emote, the message shows in the status line above the cards.
    */
   private void pickEmote(com.astra.Emotes.Emote em) {
      shownEmote = em;
      if (!com.astra.Shop.owns("emote", em.id())) {
         if (!com.astra.Shop.inShop("emote", em.id())) {
            this.say("\ud83d\udd12 " + em.name() + " is not in the shop right now");
            return;
         }

         long now = System.currentTimeMillis();
         int price = com.astra.Shop.price("emote", em.id());
         if (pendingEmote != em || now - pendingEmoteAt > 5000L) {
            pendingEmote = em;
            pendingEmoteAt = now;
            this.say(com.astra.Shop.tokens() >= price
               ? "\u26c1 " + em.name() + " costs " + price + " tokens · click again to buy"
               : "\u26c1 " + em.name() + " costs " + price + " tokens, you have " + com.astra.Shop.tokens());
            return;
         }

         pendingEmote = null;
         this.say("Buying " + em.name() + "...");
         com.astra.Shop.buy("emote", em.id()).thenAccept(err -> Minecraft.getInstance().execute(() -> {
            if (err == null) {
               this.wheelOn(em);
               this.rebuildList();
            } else {
               this.say("\u2716 " + err);
            }
         }));
         return;
      }

      for (int p = 0; p < com.astra.Emotes.pages(); p++) {
         com.astra.Emotes.Emote[] w = com.astra.Emotes.wheel(p);
         for (int i = 0; i < w.length; i++) {
            if (em.equals(w[i])) {
               com.astra.Emotes.equip(p * com.astra.Emotes.SLOTS + i, null);
               this.say(em.name() + " is off your emote wheel");
               return;
            }
         }
      }

      this.wheelOn(em);
   }

   /** Puts an emote you own in the first free place of your wheel. */
   private void wheelOn(com.astra.Emotes.Emote em) {

      int places = com.astra.Emotes.SLOTS * com.astra.Emotes.pages();
      for (int p = 0; p < com.astra.Emotes.pages(); p++) {
         com.astra.Emotes.Emote[] w = com.astra.Emotes.wheel(p);
         for (int i = 0; i < w.length; i++) {
            if (w[i] == null && p * com.astra.Emotes.SLOTS + i < places) {
               com.astra.Emotes.equip(p * com.astra.Emotes.SLOTS + i, em);
               this.say("✔ " + em.name() + " is on your emote wheel (page " + (p + 1) + ")");
               return;
            }
         }
      }

      this.say("Your emote wheel is full: click one on it to take it off");
   }

   private void say(String msg) {
      this.emoteMsg = msg;
      this.emoteMsgAt = net.minecraft.util.Util.getMillis();
   }

   private void studioCard(GuiGraphics ctx, Entry e, int x, int y, boolean sel, boolean hov, double time) {
      Font font = Minecraft.getInstance().font;
      MenuTheme.shadow(ctx, x, y, CW, CH, 7, 5, hov ? 70 : 45);
      AstraScreen.round(ctx, x, y, CW, CH, hov ? MenuTheme.cardHover() : MenuTheme.card());
      PreviewMotion.stage(ctx, x + 4, y + 3, 62, 44, hov ? 1.0F : 0.0F, sel);
      AstraScreen.outline(ctx, x, y, CW, CH, sel ? MenuTheme.accent() | 0xFF000000 : (hov ? AstraScreen.withAlpha(MenuTheme.accent2(), 176) : MenuTheme.cardHover()));
      com.astra.studio.cosmetic.Cosmetics.Def def = e.studio();
      if (def == null) {
         ctx.drawCenteredString(font, "✕", x + 35, y + 20, MenuTheme.subtext());
      } else {
         // Only the cosmetic itself on its card (the big preview on the left shows it on you), with the camera
         // every cosmetic card shares (CardPreview, docs/previews.md).
         int by1 = Math.max(y + 3, this.gridY - 2);
         int by2 = Math.min(y + 47, this.y1);
         if (by2 > by1 + 4) {
            ctx.enableScissor(x + 4, by1, x + 66, by2);
            try {
               com.astra.studio.preview.CardPreview.cosmetic(ctx, def, x + 4, y + 3, 62, 44, time, com.astra.studio.preview.CardPreview.seed(x, y));
            } catch (RuntimeException ex) {
               // a preview that can't draw still leaves its card
            }

            ctx.disableScissor();
         }
      }

      if (queueCardText(e.name(), x + 35, y, sel, sel ? "\u2714 wearing" : def == null ? "" : e.owned() ? "owned" : "\u2b50 Astra+", sel ? -9444448 : e.owned() ? MenuTheme.subtext() : 0xFFFFD25C, false)) {
         return;
      }

      AstraScreen.cardName(ctx, font, e.name(), x + 35, y + 49, 64, sel ? -1 : MenuTheme.subtext(), hov);
      String sub = sel ? "✔ wearing" : def == null ? "" : e.owned() ? "owned" : "⭐ Astra+";
      ctx.drawCenteredString(font, sub, x + 35, y + 61, sel ? -9444448 : e.owned() ? MenuTheme.subtext() : 0xFFFFD25C);
   }

   /** Lab look: card names and prices wait here and are drawn in one pass after the card pictures. */
   private static java.util.List<Object[]> cardTexts;

   /** Lab look only: queues a card's name and owned/price line; false = draw them the old way. */
   static boolean queueCardText(String name, float cx, float y, boolean sel, String sub, int subColor, boolean lock) {
      if (cardTexts == null) {
         return false;
      }

      cardTexts.add(new Object[]{name, cx, y, sel, sub, subColor, lock});
      return true;
   }

   private static void labCardText(com.astra.gui.lab.Design d, String name, float cx, float y, boolean sel, String sub, int subColor, boolean lock) {
      com.astra.gui.lab.Lab.alpha(1.0F);
      String n = com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.SEMIBOLD, 7.2F, name.replaceFirst("^[^A-Za-z0-9(\\[]+", ""), 64.0F);
      LabUi.centered(com.astra.gui.lab.Lab.SEMIBOLD, 7.2F, n, cx, y + 53.0F, sel ? d.text : com.astra.gui.lab.Lab.mix(d.text, d.muted, 0.35F));
      com.astra.gui.lab.Icon icon = null;
      boolean coin = false;
      if (sub.startsWith("\u2714")) {
         icon = com.astra.gui.lab.Icon.CHECK;
      } else if (sub.startsWith("\u26c1")) {
         coin = true;
      } else if (sub.startsWith("\ud83d\udd12")) {
         icon = com.astra.gui.lab.Icon.LOCK;
      } else if (sub.startsWith("\u2b50")) {
         icon = com.astra.gui.lab.Icon.STAR;
      }

      String t = sub.replaceFirst("^[^A-Za-z0-9]+", "");
      int col = sel ? 0xFF6BE38A : subColor;
      float size = 6.5F;
      float tw = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.MEDIUM, size, t);
      float iw = icon != null || coin ? 8.0F : 0.0F;
      float tx = cx - (tw + iw) / 2.0F;
      float cy = y + 64.5F;
      if (coin) {
         com.astra.gui.lab.Lab.rect(tx, cy - 3.0F, 6.0F, 6.0F, 3.0F, 0xFFFFC83D);
         com.astra.gui.lab.Lab.rect(tx + 1.5F, cy - 1.5F, 3.0F, 3.0F, 1.5F, 0xFFE0A21C);
      } else if (icon != null) {
         com.astra.gui.lab.Lab.icon(icon, tx + 3.0F, cy, 6.0F, d.iconStroke, col);
      }

      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, size, t, tx + iw, cy, col);
      if (lock) {
         com.astra.gui.lab.Lab.icon(com.astra.gui.lab.Icon.LOCK, cx + 26.0F, y + 9.0F, 6.5F, d.iconStroke, 0xFFFFD25C);
      }
   }

   /** Lab look: the Tokens and Daily / Streak pills in the Wardrobe title row (MenuShell keeps the click areas). */
   static void labPills(GuiGraphics ctx, int tx, int y, int tw, int dx, int dw, boolean claim, int streak, int mx, int my) {
      if (com.astra.gui.lab.Lab.drawing()) {
         return;
      }

      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      com.astra.gui.lab.Lab.begin(ctx);
      String tokens = com.astra.Shop.tokens() + " Tokens";
      float x = dx + dw + 5.0F;
      float w = tx + tw - x;
      tokens = com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.SEMIBOLD, 7.5F, tokens, w - 24.0F);
      com.astra.gui.lab.Lab.rect(x, y, w, 18.0F, 9.0F, d.control);
      com.astra.gui.lab.Lab.border(x, y, w, 18.0F, 9.0F, 1.0F, com.astra.gui.lab.Lab.fade(0xFFFFC83D, 0.45F), d.controlLine);
      com.astra.gui.lab.Lab.rect(x + 7.0F, y + 5.5F, 7.0F, 7.0F, 3.5F, 0xFFFFC83D);
      com.astra.gui.lab.Lab.rect(x + 9.0F, y + 7.5F, 3.0F, 3.0F, 1.5F, 0xFFE0A21C);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 7.5F, tokens, x + 18.0F, y + 9.0F, 0xFFFFD25C);
      String daily = claim ? "Daily +250" : "Streak " + streak;
      LabUi.button("wdaily", daily, claim ? com.astra.gui.lab.Icon.SPARKLE : com.astra.gui.lab.Icon.FLAME, dx, y, dw, 18.0F, claim ? mx : -1, claim ? my : -1, claim);
      com.astra.gui.lab.Lab.end();
   }

   /** Lab look: the slot tabs and the search / filter row with the new fonts. */
   private void renderLabBar(GuiGraphics ctx, int mx, int my, com.astra.gui.lab.Design d) {
      com.astra.gui.lab.Lab.begin(ctx);
      for (int i = 0; i < this.tabRects.size(); i++) {
         int[] r = this.tabRects.get(i);
         boolean on = i == Math.floorMod(tab, TABS.size());
         boolean h = mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
         float hv = LabUi.hover("wtab" + i, h);
         float rr = r[3] / 2.0F;
         com.astra.gui.lab.Lab.rect(r[0], r[1], r[2], r[3], rr, on ? d.selected : com.astra.gui.lab.Lab.mix(d.control, d.cardHover, hv), on ? d.selectedLow : com.astra.gui.lab.Lab.mix(d.control, d.cardHover, hv));
         com.astra.gui.lab.Lab.border(r[0], r[1], r[2], r[3], rr, on ? 1.2F : 1.0F, on ? d.accent : d.controlLine, on ? com.astra.gui.lab.Lab.fade(d.accent, 0.5F) : d.controlLine);
         String name = TABS.get(i).name();
         float size = Math.min(7.0F, r[3] * 0.55F);
         LabUi.centered(on ? com.astra.gui.lab.Lab.SEMIBOLD : com.astra.gui.lab.Lab.MEDIUM, size, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, size, name, r[2] - 4.0F), r[0] + r[2] / 2.0F, r[1] + r[3] / 2.0F, on ? d.selectedText : d.text);
      }

      int sy = this.search.getY() - 3;
      this.search.setHint(Component.empty());
      LabUi.field(this.gridX, sy, this.filterX - this.gridX - 6, 16.0F, this.search.isFocused());
      com.astra.gui.lab.Lab.icon(com.astra.gui.lab.Icon.SEARCH, this.gridX + 9.0F, sy + 8.0F, 7.0F, d.iconStroke, d.muted);
      if (this.search.getValue().isEmpty() && !this.search.isFocused()) {
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.5F, "Search cosmetics...", this.search.getX(), sy + 8.0F, com.astra.gui.lab.Lab.fade(d.muted, 0.8F));
      }
      boolean fh = mx >= this.filterX && mx < this.filterX + this.filterW && my >= sy && my < sy + 16;
      String fl = new String[]{"All", "Owned", "Not owned"}[filter];
      com.astra.gui.lab.Icon fi = new com.astra.gui.lab.Icon[]{com.astra.gui.lab.Icon.CHEVRON, com.astra.gui.lab.Icon.CHECK, com.astra.gui.lab.Icon.LOCK}[filter];
      LabUi.button("wfilter", fl, fi, this.filterX, sy, this.filterW, 16.0F, fh ? mx : -1, fh ? my : -1, filter != 0);
      com.astra.gui.lab.Lab.end();
   }

   boolean click(double mx, double my) {
      for (Object[] b : this.buttons) {
         int[] r = (int[])b[0];
         if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
            ((Runnable)b[1]).run();
            return true;
         }
      }

      for (int i = 0; i < this.tabRects.size(); i++) {
         int[] r = this.tabRects.get(i);
         if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
            tab = i;
            scroll = 0;
            GLIDE.jump(0);
            this.rebuildList();
            return true;
         }
      }

      int sy = this.search.getY() - 3;
      if (mx >= this.filterX && mx < this.filterX + this.filterW && my >= sy && my < sy + 16) {
         filter = (filter + 1) % 3;
         scroll = 0;
         GLIDE.jump(0);
         return true;
      }

      if (mx >= this.gridX && my >= this.gridY && my < this.y1) {
         // The same place the cards were drawn last frame (they glide when scrolled).
         int c = (int)((mx - this.gridX) / GAP_X);
         int r = (int)((my - this.gridY + drawnPx) / GAP_Y);
         if (c < this.cols && (mx - this.gridX) % GAP_X < CW && (my - this.gridY + drawnPx) % GAP_Y < CH) {
            int i = r * this.cols + c;
            if (i < this.list.size()) {
               this.pick(this.list.get(i));
               return true;
            }
         }
      }

      return false;
   }

   private void pick(Entry e) {
      if (e.emote() != null) {
         this.pickEmote(e.emote());
         this.rebuildList();
         return;
      }

      if (e.astra() != null) {
         this.takeOffStudio();
         // A cape and a studio back item (or cape) would sit inside each other: one at a time.
         if ("cape".equals(e.kind()) && StudioCosmeticsPanel.backCovers()) {
            com.astra.studio.cosmetic.Cosmetics.Def back = com.astra.studio.cosmetic.Cosmetics.byId(com.astra.studio.cosmetic.Cosmetics.selectedId(com.astra.studio.cosmetic.Cosmetics.Slot.BACK));
            if (back != null) {
               com.astra.studio.cosmetic.Cosmetics.toggle(back);
            }
         }

         this.screen.pickCosmetic(e.kind(), e.astra());
      } else if (e.studio() != null) {
         if (MediaCosmetics.locked(e.studio())) {
            this.lockedAt = net.minecraft.util.Util.getMillis();
            return;
         }

         boolean wearing = this.selected(e);
         if (!wearing) {
            this.takeOffStudio();
            for (String kind : this.tab().kinds()) {
               if (com.astra.Cosmetics.mine(kind) != 0) {
                  com.astra.Cosmetics.pick(kind, 0);
               }
            }
         }

         if (!wearing && e.studio().slot() == com.astra.studio.cosmetic.Cosmetics.Slot.BACK && !e.studio().wings() && com.astra.Cosmetics.mine("cape") != 0) {
            com.astra.Cosmetics.pick("cape", 0);
         }

         com.astra.studio.cosmetic.Cosmetics.toggle(e.studio());
      } else {
         for (String kind : this.tab().kinds()) {
            if (com.astra.Cosmetics.mine(kind) != 0) {
               com.astra.Cosmetics.pick(kind, 0);
            }
         }

         this.takeOffStudio();
      }

      this.rebuildList();
   }

   private void takeOffStudio() {
      com.astra.studio.cosmetic.Cosmetics.Def on = this.studioWorn();
      if (on != null) {
         com.astra.studio.cosmetic.Cosmetics.toggle(on);
      }
   }

   private void removeAll() {
      for (Tab t : TABS) {
         for (String kind : t.kinds()) {
            if (com.astra.Cosmetics.mine(kind) != 0) {
               com.astra.Cosmetics.pick(kind, 0);
            }
         }
      }

      try {
         com.astra.studio.cosmetic.Cosmetics.clearAll();
      } catch (RuntimeException e) {
         // no studio cosmetics
      }
   }

   boolean scroll(double v) {
      int total = (this.list.size() + this.cols - 1) / this.cols;
      scroll = Math.max(0, Math.min(Math.max(0, total - this.rows), scroll - (int)Math.signum(v)));
      return true;
   }

   /** For the game test: show this tab. */
   /** Game test: scroll the grid down by n rows; returns the row it is on now. */
   static int scrollForTest(int n) {
      scroll += n;
      return scroll;
   }

   static int scrollNowForTest() {
      return scroll;
   }

   /** The page drawn last (game test). */
   private static WardrobePage last;

   /** Game test: the filter (0 all, 1 owned, 2 not owned). */
   static void filterForTest(int f) {
      filter = f;
      scroll = 0;
      if (last != null) {
         last.rebuildList();
      }
   }

   /** Game test: a click on the n-th card of the list as it is now; returns its name. */
   static String clickForTest(int n) {
      if (last == null || n >= last.list.size()) {
         return null;
      }

      Entry e = last.list.get(n);
      last.pick(e);
      return e.name();
   }

   /** Game test: the names of the cards of the list as it is now. */
   static List<String> namesForTest() {
      return last == null ? List.of() : last.list.stream().map(Entry::name).toList();
   }

   static void tabForTest(String name) {
      for (int i = 0; i < TABS.size(); i++) {
         if (TABS.get(i).name().equalsIgnoreCase(name)) {
            tab = i;
            scroll = 0;
         }
      }
   }
}
