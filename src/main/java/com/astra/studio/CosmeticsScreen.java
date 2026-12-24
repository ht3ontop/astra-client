package com.astra.studio;

import java.awt.Color;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.cosmetic.Cosmetics;
import com.astra.studio.cosmetic.CustomCapes;
import com.astra.studio.cosmetic.LightArmor;
import com.astra.studio.cosmetic.MediaCosmetics;
import com.astra.studio.cosmetic.PetExtras;
import com.astra.studio.cosmetic.PetName;
import com.astra.studio.cosmetic.PocketPlayer;
import com.astra.studio.cosmetic.PremiumPets;
import com.astra.studio.cosmetic.VipSets;
import com.astra.studio.online.DiscordLink;
import com.astra.studio.preview.CardPreview;
import com.astra.studio.preview.StylePreviews;
import com.astra.studio.ui.Backgrounds;
import com.astra.studio.ui.ColorWheel;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;

public class CosmeticsScreen extends ScaledScreen {
   private static final int HEADER = 28;
   private static final int GAP = 6;
   private final Screen parent;
   private final List<CosmeticsScreen.Hot> hots = new ArrayList<>();
   private static Cosmetics.Slot tab = Cosmetics.Slot.HEAD;
   private static float yaw = 25.0F;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int vx1;
   private int vy1;
   private int vx2;
   private int vy2;
   private int gx1;
   private int gy1;
   private int gx2;
   private int gy2;
   private int tabY;
   private int cols;
   private int cardW;
   private int cardH;
   private float scroll;
   private float scrollTarget;
   private int contentH;
   private boolean dragging;
   private long lastFrame;
   private Cosmetics.Def hovered;
   private Cosmetics.Def editing;
   private int popX;
   private int popY;
   private int popH;
   private static final int POP_W = 160;
   private EditBox nameBox;
   private EditBox searchBox;
   private static String query = "";
   private static int filter;
   private static boolean onlyFavorites;
   private static final int STAR = -10163;
   private int rowY;
   private int searchX2;
   private static boolean petSecond;
   private final List<CosmeticsScreen.Hot> popupHots = new ArrayList<>();
   private int dragSlider;
   private int sliderX1;
   private int sliderX2;
   private int sliderY;
   private final int[] wingSliderY = new int[2];
   private static final int WINGS_H = 80;
   private static final int WHEEL = 56;
   private int wheelX;
   private int wheelY;
   private boolean wheelOn;
   private final List<CosmeticsScreen.Hot> setHots = new ArrayList<>();
   private VipSets.Set hoveredSet;
   private boolean endForTest;
   private final List<CosmeticsScreen.CardSpot> cardSpots = new ArrayList<>();
   private boolean bellyEdit;
   private boolean hatPick;
   private int hatX;
   private int hatY;
   private int hatW;
   private int hatH;
   private int hatScroll;
   private final com.astra.gui.Glide hatGlide = new com.astra.gui.Glide();


   private static boolean choosingSecond() {
      return tab == Cosmetics.Slot.PET && petSecond;
   }

   public CosmeticsScreen(Screen parent) {
      super(Component.literal("Astra - Cosmetics"));
      this.parent = parent;
   }

   static void setTabForTest(Cosmetics.Slot slot) {
      tab = slot;
   }

   static void secondForTest(boolean on) {
      petSecond = on;
   }

   CosmeticsScreen scrollToEndForTest() {
      this.endForTest = true;
      return this;
   }

   static void selectTab(Cosmetics.Slot slot) {
      tab = slot;
   }

   @Override
   protected void initScaled() {
      this.pw = Math.min(this.vw - 10, 620);
      this.ph = Math.min(this.vh - 10, 350);
      int[] pos = this.windowPos("cosmetics", this.pw, this.ph);
      this.px = pos[0];
      this.py = pos[1];
      int previewW = Math.max(110, Math.min(200, this.pw / 3));
      this.vx1 = this.px + 12;
      this.vy1 = this.py + 28 + 8;
      this.vx2 = this.vx1 + previewW;
      this.vy2 = this.py + this.ph - 30;
      this.gx1 = this.vx2 + 10;
      this.gx2 = this.px + this.pw - 10;
      this.tabY = this.vy1;
      this.rowY = this.tabY + 22;
      this.gy1 = this.rowY + 21;
      this.gy2 = this.vy2;
      int usable = this.gx2 - this.gx1 - 6;
      this.cols = Math.max(1, (usable + 6) / 82);
      this.cardW = (usable - (this.cols - 1) * 6) / this.cols;
      this.cardH = Math.min(110, this.cardW + 14);
      this.nameBox = new EditBox(this.font, 0, 0, 90, 10, Component.literal("Name"));
      this.nameBox.setBordered(false);
      this.nameBox.setMaxLength(24);
      this.nameBox.setTextColor(-920842);
      this.nameBox.setHint(Component.literal(Lang.t("give it a name…", "gib ihm einen…")).withColor(-10525067));
      this.nameBox.visible = false;
      if (this.editing != null && this.editing.slot() == Cosmetics.Slot.PET) {
         this.nameBox.setValue(PetName.raw(this.editing.id()));
      }

      this.nameBox.setResponder(t -> {
         if (this.editing != null && this.editing.slot() == Cosmetics.Slot.PET) {
            PetName.set(this.editing.id(), t);
         }
      });
      this.addRenderableWidget(this.nameBox);
      this.searchX2 = this.gx2 - this.chipsW();
      this.searchBox = new EditBox(
         this.font, this.gx1 + 15, this.rowY + 4, Math.max(10, this.searchX2 - this.gx1 - 32), 10, Component.literal(Lang.t("Search", "Suche"))
      );
      this.searchBox.setBordered(false);
      this.searchBox.setMaxLength(30);
      this.searchBox.setTextColor(-920842);
      this.searchBox.setHint(Component.literal(Lang.t("Search…", "Suchen…")).withColor(-10525067));
      this.searchBox.setValue(query);
      this.searchBox.setResponder(t -> {
         query = t;
         this.scroll = this.scrollTarget = 0.0F;
         this.clampScroll();
      });
      this.addRenderableWidget(this.searchBox);
      if (this.endForTest) {
         this.scroll = this.scrollTarget = 100000.0F;
      }

      this.clampScroll();
   }

   private List<Cosmetics.Def> entries() {
      List<Cosmetics.Def> list = new ArrayList<>();
      String q = StylesScreen.norm(query.strip());

      for (Cosmetics.Slot slot : q.isEmpty() ? new Cosmetics.Slot[]{tab} : Cosmetics.Slot.values()) {
         for (Cosmetics.Def d : Cosmetics.of(slot)) {
            if ((filter == 0 || filter == group(d.id()))
               && (!onlyFavorites || favorite(d))
               && (q.isEmpty() || StylesScreen.norm(d.en() + " " + d.de()).contains(q))) {
               list.add(d);
            }
         }
      }

      list.sort(Comparator.comparingInt(dx -> MediaCosmetics.is(dx.id()) ? (MediaCosmetics.locked(dx) ? 10 : -10) + tierRank(dx.id()) : 0));
      list.replaceAll(PremiumPets::shown);
      return list;
   }

   private static int tierRank(String id) {
      String t = MediaCosmetics.tag(id);
      return "VIP".equals(t) ? -3 : ("MEDIA".equals(t) ? -2 : -1);
   }

   private static boolean plain() {
      return query.isBlank() && filter == 0 && !onlyFavorites;
   }

   private static int group(String id) {
      return !MediaCosmetics.is(id) ? 1 : ("PREMIUM".equals(MediaCosmetics.tag(id)) ? 2 : 3);
   }

   private static boolean favorite(Cosmetics.Def d) {
      return ModConfig.get().cosmeticFavorites.contains(PremiumPets.withoutGold(d.id()));
   }

   private void toggleFavorite(Cosmetics.Def d) {
      List<String> all = ModConfig.get().cosmeticFavorites;
      String id = PremiumPets.withoutGold(d.id());
      if (!all.remove(id)) {
         all.add(id);
      }

      ModConfig.get().saveCosmeticsOnly();
      this.clampScroll();
   }

   private static String[] chips() {
      return new String[]{Lang.t("All", "Alle"), Lang.t("Free", "Gratis"), "Premium", "VIP"};
   }

   private int chipsW() {
      int w = 20;

      for (String s : chips()) {
         w += Math.round(this.font.width(s) * 0.75F) + 13;
      }

      return w;
   }

   private void renderFilterRow(GuiGraphics ctx, int mx, int my) {
      int y2 = this.rowY + 16;
      int x2 = this.searchX2 - 2;
      Theme.round(ctx, this.gx1, this.rowY, x2, y2, Theme.FIELD);
      if (this.searchBox.isFocused()) {
         Theme.accentOutline(ctx, this.gx1, this.rowY, x2, y2, 1.0F);
      }

      int lx = this.gx1 + 5;
      int ly = this.rowY + 4;
      int lc = this.searchBox.isFocused() ? Theme.ACCENT_SOFT : -10525067;
      ctx.fill(lx + 1, ly, lx + 5, ly + 1, lc);
      ctx.fill(lx + 1, ly + 5, lx + 5, ly + 6, lc);
      ctx.fill(lx, ly + 1, lx + 1, ly + 5, lc);
      ctx.fill(lx + 5, ly + 1, lx + 6, ly + 5, lc);
      ctx.fill(lx + 5, ly + 6, lx + 6, ly + 7, lc);
      ctx.fill(lx + 6, ly + 7, lx + 7, ly + 8, lc);
      this.searchBox.visible = this.editing == null;
      if (!this.searchBox.visible && !query.isEmpty()) {
         ctx.drawString(this.font, Theme.ellipsize(this.font, query, x2 - this.gx1 - 32), this.gx1 + 15, this.rowY + 4, -920842, false);
      }

      if (!query.isEmpty()) {
         boolean over = inside(mx, my, x2 - 14, this.rowY, x2, y2);
         ctx.drawString(this.font, "x", x2 - 10, this.rowY + 4, over ? -920842 : -10525067, false);
         this.hots.add(new CosmeticsScreen.Hot(x2 - 14, this.rowY, x2, y2, () -> this.searchBox.setValue("")));
      }

      this.hots.add(new CosmeticsScreen.Hot(this.gx1, this.rowY, x2, y2, () -> {
         this.searchBox.setFocused(true);
         this.setFocused(this.searchBox);
      }));
      int x = this.searchX2 + 1;
      String[] names = chips();

      for (int i = 0; i < names.length; i++) {
         int w = Math.round(this.font.width(names[i]) * 0.75F) + 10;
         int n = i;
         boolean on = filter == i;
         boolean over = inside(mx, my, x, this.rowY, x + w, y2);
         Theme.round(ctx, x, this.rowY, x + w, y2, on ? Theme.ITEM_SELECTED : (over ? Theme.CARD_HOVER : Theme.CARD));
         if (on) {
            ctx.fill(x + 3, y2 - 2, x + w - 3, y2, Theme.ACCENT_A);
         }

         Theme.smallText(ctx, this.font, names[i], x + 5, this.rowY + 5.0F, !on && !over ? -6511697 : -920842, 0.75F, false);
         this.hots.add(new CosmeticsScreen.Hot(x, this.rowY, x + w, y2, () -> {
            filter = n;
            this.scroll = this.scrollTarget = 0.0F;
            this.clampScroll();
         }));
         x += w + 3;
      }

      boolean over = inside(mx, my, this.gx2 - 17, this.rowY, this.gx2, y2);
      Theme.round(ctx, this.gx2 - 17, this.rowY, this.gx2, y2, onlyFavorites ? Theme.ITEM_SELECTED : (over ? Theme.CARD_HOVER : Theme.CARD));
      if (onlyFavorites) {
         ctx.fill(this.gx2 - 14, y2 - 2, this.gx2 - 3, y2, Theme.ACCENT_A);
      }

      ctx.drawString(
         this.font, "★", this.gx2 - 9 - this.font.width("★") / 2, this.rowY + 4, !onlyFavorites && !over ? -6511697 : -10163, false
      );
      this.hots.add(new CosmeticsScreen.Hot(this.gx2 - 17, this.rowY, this.gx2, y2, () -> {
         onlyFavorites = !onlyFavorites;
         this.scroll = this.scrollTarget = 0.0F;
         this.clampScroll();
      }));
   }

   private int cardCount() {
      return this.entries().size() + (plain() ? 1 : 0);
   }

   private void clampScroll() {
      int rows = (this.cardCount() + this.cols - 1) / this.cols;
      this.contentH = rows * (this.cardH + 6) - 6;
      float max = Math.max(0, this.contentH - (this.gy2 - this.gy1));
      this.scrollTarget = Math.max(0.0F, Math.min(max, this.scrollTarget));
      this.scroll = Math.max(0.0F, Math.min(max, this.scroll));
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      long now = Util.getMillis();
      float dt = this.lastFrame == 0L ? 0.0F : Math.min(0.1F, (float)(now - this.lastFrame) / 1000.0F);
      this.lastFrame = now;
      this.scroll = this.scroll + (this.scrollTarget - this.scroll) * Math.min(1.0F, dt * 14.0F);
      this.hots.clear();
      this.hovered = null;
      Theme.windowShadow(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Backgrounds.drawInPanel(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Theme.window(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph, 28);
      Theme.gradientText(ctx, this.font, "Cosmetics", this.px + 16, this.py + 11, Theme.ACCENT_SOFT, Theme.ACCENT_B);
      String sub = ModConfig.get().onlineCosmetics
         ? Lang.t("Others with the mod see them too", "Andere mit der Mod sehen sie auch")
         : Lang.t("Only you can see them (F5 / inventory)", "Nur du siehst sie (F5 / Inventar)");
      int subX = this.px + 22 + this.font.width("Cosmetics");
      ModConfig c = ModConfig.get();
      String onLabel = c.cosmeticsOn ? Lang.t("On", "An") : Lang.t("Off", "Aus");
      int onW = this.font.width(onLabel) + 22;
      int onX = this.px + this.pw - 12 - onW;
      if (subX + this.font.width(sub) * 0.75F < onX - 8) {
         Theme.smallText(ctx, this.font, sub, subX, this.py + 12.5F, -10525067, 0.75F, false);
      }

      this.toggle(ctx, onX, this.py + 6, onW, 16, onLabel, c.cosmeticsOn, mx, my, () -> {
         c.cosmeticsOn = !c.cosmeticsOn;
         c.saveCosmeticsOnly();
      });
      this.renderTabs(ctx, mx, my);
      this.renderFilterRow(ctx, mx, my);
      this.renderGrid(ctx, mx, my);
      this.renderPreview(ctx, mx, my);
      int fy = this.py + this.ph - 22;
      ctx.fill(this.px + 8, fy - 4, this.px + this.pw - 8, fy - 3, Theme.withAlpha(-1, 0.06F));
      String backLabel = Lang.t("Back", "Zurück");
      int backW = this.font.width(backLabel) + 16;
      this.button(ctx, this.px + this.pw - 10 - backW, fy, backW, 16, backLabel, mx, my, () -> {
         query = "";
         this.editing = null;
         this.onClose();
      });
      String clearLabel = Lang.t("Remove all", "Alles abnehmen");
      int clearW = this.font.width(clearLabel) + 16;
      this.button(ctx, this.px + 10, fy, clearW, 16, clearLabel, mx, my, Cosmetics::clearAll);
      String ownCape = Lang.t("+ Own cape", "+ Eigenes Cape");
      int ownW = this.font.width(ownCape) + 16;
      this.button(ctx, this.px + 16 + clearW, fy, ownW, 16, ownCape, mx, my, () -> this.minecraft.setScreen(new CapeImportScreen(this)));
      String pocket = Lang.t("Pocket player", "Mini-Spieler") + (ModConfig.get().pocketOn ? " •" : "");
      int pocketW = this.font.width(pocket) + 16;
      int pocketX = this.px + 22 + clearW + ownW;
      boolean petRow = tab == Cosmetics.Slot.PET;
      if (!petRow && pocketX + pocketW < this.px + this.pw - 16 - backW) {
         this.button(ctx, pocketX, fy, pocketW, 16, pocket, mx, my, () -> this.minecraft.setScreen(SettingsScreen.open(this, "pocketplayer", false)));
      }

      if (tab == Cosmetics.Slot.PET) {
         String l1 = Lang.t("1st companion", "1. Begleiter");
         String l2 = Lang.t("2nd companion", "2. Begleiter");
         int w1 = this.font.width(l1) + 22;
         int w2 = this.font.width(l2) + 22;
         int sx = this.px + 22 + clearW + ownW;
         if (sx + w1 + w2 + 4 < this.px + this.pw - 16 - backW) {
            this.toggle(ctx, sx, fy, w1, 16, l1, !petSecond, mx, my, () -> petSecond = false);
            this.toggle(ctx, sx + w1 + 4, fy, w2, 16, l2, petSecond, mx, my, () -> petSecond = true);
         }
      }

      this.renderPopup(ctx, mx, my);
      this.renderWidgets(ctx, mx, my, delta);
   }

   private void renderTabs(GuiGraphics ctx, int mx, int my) {
      Cosmetics.Slot[] slots = Cosmetics.Slot.values();
      int w = (this.gx2 - this.gx1 - (slots.length - 1) * 4) / slots.length;

      for (int i = 0; i < slots.length; i++) {
         Cosmetics.Slot s = slots[i];
         int x1 = this.gx1 + i * (w + 4);
         int x2 = i == slots.length - 1 ? this.gx2 : x1 + w;
         boolean active = s == tab && query.isBlank();
         boolean hover = inside(mx, my, x1, this.tabY, x2, this.tabY + 18);
         int bg = active ? Theme.ITEM_SELECTED : (hover ? Theme.CARD_HOVER : Theme.CARD);
         Theme.round(ctx, x1, this.tabY, x2, this.tabY + 18, bg);
         if (active) {
            ctx.fill(x1 + 4, this.tabY + 16, x2 - 4, this.tabY + 18, Theme.ACCENT_A);
         }

         String label = s.label();
         Cosmetics.Def worn = Cosmetics.byId(Cosmetics.selectedId(s));
         if (worn != null) {
            label = label + (Cosmetics.hidden(s) ? " ◦" : " •");
         }

         label = Theme.ellipsize(this.font, label, x2 - x1 - 4);
         ctx.drawString(
            this.font, label, (x1 + x2 - this.font.width(label)) / 2, this.tabY + 5, !active && !hover ? -6511697 : -920842, false
         );
         this.hots.add(new CosmeticsScreen.Hot(x1, this.tabY, x2, this.tabY + 18, () -> {
            tab = s;
            if (!query.isEmpty()) {
               this.searchBox.setValue("");
            }

            this.scroll = this.scrollTarget = 0.0F;
            this.clampScroll();
         }));
      }
   }

   private void renderGrid(GuiGraphics ctx, int mx, int my) {
      this.cardSpots.clear();
      List<Cosmetics.Def> list = this.entries();
      String first = Cosmetics.selectedId(Cosmetics.Slot.PET);
      String secondId = Cosmetics.selectedPet2Id();
      float time = (float)Util.getMillis() / 1000.0F;
      boolean mouseInGrid = inside(mx, my, this.gx1, this.gy1, this.gx2, this.gy2) && !this.insidePopup(mx, my);
      ctx.enableScissor(this.gx1, this.gy1, this.gx2, this.gy2);
      int shift = plain() ? 1 : 0;
      if (list.isEmpty() && shift == 0) {
         String none = onlyFavorites && ModConfig.get().cosmeticFavorites.isEmpty()
            ? Lang.t("No favorites yet - click the ☆ on a card.", "Noch keine Favoriten - klick auf den ☆ auf einer Karte.")
            : Lang.t("Nothing found", "Nichts gefunden");
         ctx.drawString(this.font, none, (this.gx1 + this.gx2 - this.font.width(none)) / 2, this.gy1 + 30, -10525067, false);
      }

      for (int i = 0; i < list.size() + shift; i++) {
         int col = i % this.cols;
         int row = i / this.cols;
         int x1 = this.gx1 + col * (this.cardW + 6);
         int y1 = this.gy1 + row * (this.cardH + 6) - Math.round(this.scroll);
         int x2 = x1 + this.cardW;
         int y2 = y1 + this.cardH;
         if (y2 >= this.gy1 && y1 <= this.gy2) {
            Cosmetics.Def def = i < shift ? null : list.get(i - shift);
            Cosmetics.Slot place = def == null ? tab : def.slot();
            String worn = choosingSecond() && place == Cosmetics.Slot.PET ? secondId : Cosmetics.selectedId(place);
            boolean active = def == null ? worn.isEmpty() : def.id().equals(worn);
            boolean hover = mouseInGrid && inside(mx, my, x1, y1, x2, y2);
            if (hover) {
               this.hovered = def;
            }

            Theme.round(ctx, x1, y1, x2, y2, active ? Theme.ITEM_SELECTED : (hover ? Theme.CARD_HOVER : Theme.CARD));
            if (active) {
               Theme.accentOutline(ctx, x1, y1, x2, y2, 1.0F);
            }

            int bx1 = x1 + 3;
            int by1 = y1 + 3;
            int bx2 = x2 - 3;
            int by2 = y2 - 14;
            // the card preview stage every style and cosmetic card shares (docs/previews.md)
            CardPreview.stage(ctx, bx1, by1, bx2 - bx1, by2 - by1, hover ? 1.0F : 0.0F, active, Theme.ACCENT_A, true);
            if (def == null) {
               int cx = (bx1 + bx2) / 2;
               int cy = (by1 + by2) / 2;
               int r = Math.min(bx2 - bx1, by2 - by1) / 4;

               for (int a = 0; a < 48; a++) {
                  double t = a * Math.PI * 2.0 / 48.0;
                  int x = cx + (int)Math.round(Math.cos(t) * r);
                  int y = cy + (int)Math.round(Math.sin(t) * r);
                  ctx.fill(x, y, x + 2, y + 2, -10525067);
               }

               for (int d = -r + 2; d <= r - 2; d++) {
                  ctx.fill(cx + d, cy + d, cx + d + 2, cy + d + 2, -10525067);
               }
            } else {
               // only the cosmetic, close up, from the camera every cosmetic card shares
               ctx.enableScissor(bx1, by1, bx2, by2);
               CardPreview.cosmetic(ctx, def, bx1, by1, bx2 - bx1, by2 - by1, time, i);
               ctx.disableScissor();
            }

            if (place == Cosmetics.Slot.PET && def != null && (def.id().equals(first) || def.id().equals(secondId))) {
               String badge = def.id().equals(first) ? "1" : "2";
               Theme.round(ctx, x1 + 3, y1 + 3, x1 + 13, y1 + 13, Theme.ACCENT_A);
               ctx.drawString(this.font, badge, x1 + 8 - this.font.width(badge) / 2, y1 + 4, -1, false);
            }

            boolean locked = MediaCosmetics.locked(def);
            if (def != null && MediaCosmetics.is(def.id())) {
               if (locked) {
                  Theme.round(ctx, x1 + 1, y1 + 1, x2 - 1, y2 - 1, Theme.withAlpha(-15987694, hover ? 0.25F : 0.55F));
               }

               String tag = MediaCosmetics.tag(def.id());
               if (!"MEDIA".equals(tag)) {
                  int tw = Math.round(this.font.width(tag) * 0.75F) + (locked ? 16 : 8);
                  int tx = (x1 + x2 - tw) / 2;
                  int ty = y2 - 25;
                  Theme.round(ctx, tx, ty, tx + tw, ty + 10, locked ? -533714368 : Theme.ACCENT_A);
                  if (locked) {
                     ctx.fill(tx + 4, ty + 4, tx + 9, ty + 8, -1515272);
                     ctx.fill(tx + 5, ty + 2, tx + 8, ty + 3, -1515272);
                     ctx.fill(tx + 5, ty + 3, tx + 6, ty + 4, -1515272);
                     ctx.fill(tx + 7, ty + 3, tx + 8, ty + 4, -1515272);
                  }

                  Theme.smallText(ctx, this.font, tag, tx + (locked ? 12 : 4), ty + 2.5F, -1, 0.75F, false);
               }
            }

            if (def != null) {
               boolean fav = favorite(def);
               boolean numbered = place == Cosmetics.Slot.PET && (def.id().equals(first) || def.id().equals(secondId));
               int sx = x1 + (numbered ? 15 : 3);
               int sy = y1 + 3;
               if (fav || hover) {
                  boolean over = mouseInGrid && inside(mx, my, sx, sy, sx + 11, sy + 11);
                  ctx.drawString(this.font, fav ? "★" : "☆", sx + 2, sy + 1, fav ? -10163 : (over ? -1 : -1325400065), true);
               }

               if (y1 >= this.gy1 && sy + 11 <= this.gy2) {
                  this.hots.add(new CosmeticsScreen.Hot(sx, sy, sx + 11, sy + 11, () -> this.toggleFavorite(def)));
               }
            }

            String name = def == null ? Lang.t("Nothing", "Nichts") : def.label();
            name = Theme.ellipsize(this.font, name, (int)((this.cardW - 6) / 0.75F));
            Theme.smallText(
               ctx,
               this.font,
               name,
               x1 + (this.cardW - this.font.width(name) * 0.75F) / 2.0F,
               y2 - 11,
               active ? -920842 : -6511697,
               0.75F,
               false
            );
            if (def != null && !locked) {
               int bx = x2 - 13;
               int by = y1 + 3;
               boolean bHover = mouseInGrid && inside(mx, my, bx, by, bx + 10, by + 10);
               boolean open = def == this.editing;
               boolean paint = colorH(def) > 24;
               Theme.round(ctx, bx, by, bx + 10, by + 10, open ? Theme.ACCENT_A : (bHover ? Theme.CARD_HOVER : Theme.withAlpha(-16777216, 0.45F)));
               int ic = !open && !bHover ? -6511697 : -1;

               for (int k = 0; k < 3; k++) {
                  ctx.fill(bx + 2, by + 2 + k * 3, bx + 8, by + 3 + k * 3, ic);
                  int knob = bx + (k == 0 ? 5 : (k == 1 ? 3 : 6));
                  ctx.fill(knob, by + 1 + k * 3, knob + 1, by + 4 + k * 3, ic);
               }

               if (paint) {
                  Integer chosen = Cosmetics.color(def);
                  ctx.fill(
                     bx - 6,
                     by + 3,
                     bx - 2,
                     by + 7,
                     rainbow(def) ? Color.HSBtoRGB((float)(System.currentTimeMillis() % 4000L) / 4000.0F, 0.8F, 1.0F) : (chosen != null ? chosen : -1)
                  );
                  ctx.fill(bx - 6, by + 3, bx - 5, by + 7, -41035);
               }

               if (y1 >= this.gy1 && by + 10 <= this.gy2) {
                  this.hots.add(new CosmeticsScreen.Hot(bx, by, bx + 10, by + 10, () -> this.openPopup(def, x1, x2, y1)));
               }

               if (y2 > this.gy1 && y1 < this.gy2) {
                  this.cardSpots.add(new CosmeticsScreen.CardSpot(x1, Math.max(y1, this.gy1), x2, Math.min(y2, this.gy2), def));
               }
            }

            if (y1 >= this.gy1 - this.cardH / 2 && y2 <= this.gy2 + this.cardH / 2) {
               this.hots.add(new CosmeticsScreen.Hot(Math.max(x1, this.gx1), Math.max(y1, this.gy1), Math.min(x2, this.gx2), Math.min(y2, this.gy2), () -> {
                  if (choosingSecond() && place == Cosmetics.Slot.PET) {
                     Cosmetics.togglePet2(def);
                  } else if (def == null) {
                     clearSlot(tab);
                  } else {
                     Cosmetics.toggle(def);
                  }
               }));
            }
         }
      }

      ctx.disableScissor();
      int view = this.gy2 - this.gy1;
      if (this.contentH > view) {
         int barH = Math.max(16, view * view / this.contentH);
         int barY = this.gy1 + Math.round((view - barH) * (this.scroll / (this.contentH - view)));
         ctx.fill(this.gx2 - 3, this.gy1, this.gx2 - 1, this.gy2, Theme.withAlpha(-1, 0.05F));
         ctx.fill(this.gx2 - 3, barY, this.gx2 - 1, barY + barH, Theme.ACCENT_A);
      }
   }

   private void openPopup(Cosmetics.Def def, int cardX1, int cardX2, int cardY1) {
      if (this.editing == def) {
         this.editing = null;
      } else {
         this.editing = null;
         this.nameBox.setFocused(false);
         this.nameBox.setValue(def.slot() == Cosmetics.Slot.PET ? PetName.raw(def.id()) : "");
         this.editing = def;
         this.bellyEdit = false;
         this.hatPick = false;
         this.popH = this.popupH(def);
         this.popX = cardX2 + 4 + 160 <= this.px + this.pw - 4 ? cardX2 + 4 : cardX1 - 4 - 160;
         this.popX = Math.max(this.px + 4, this.popX);
         this.popY = Math.max(this.py + 28 + 4, Math.min(this.py + this.ph - this.popH - 4, cardY1));
      }
   }

   private int popupH(Cosmetics.Def def) {
      return top(def) + (def.wings() ? 80 : 0) + colorH(def) + (def.slot() == Cosmetics.Slot.PET ? 105 + (copyShown(def) ? 15 : 0) : 0);
   }

   private void heading(GuiGraphics ctx, String text, int x, int y, int w) {
      Theme.smallText(ctx, this.font, text, x + 8, y, Theme.ACCENT_SOFT, 0.75F, false);
      int lx = x + 12 + Math.round(this.font.width(text) * 0.75F);
      ctx.fill(lx, y + 3, x + w - 8, y + 4, Theme.withAlpha(-1, 0.08F));
   }

   private static boolean copyShown(Cosmetics.Def def) {
      if (ModConfig.get().petCopyFirst && def.slot() == Cosmetics.Slot.PET) {
         String first = Cosmetics.selectedId(Cosmetics.Slot.PET);
         return def.id().equals(Cosmetics.selectedPet2Id()) && !first.isEmpty() && !first.equals(def.id()) && Cosmetics.byId(first) != null;
      } else {
         return false;
      }
   }

   static void copyFromFirstForTest(Cosmetics.Def def) {
      copyFromFirst(def);
   }

   private static void copyFromFirst(Cosmetics.Def def) {
      Cosmetics.Def first = Cosmetics.byId(Cosmetics.selectedId(Cosmetics.Slot.PET));
      if (first != null) {
         Cosmetics.setSize(def, Cosmetics.size(first));
         if (Cosmetics.paintable(def) && Cosmetics.paintable(first) && !MediaCosmetics.colorLocked(def.id())) {
            Cosmetics.setColor(def, Cosmetics.color(first));
         }

         if (Cosmetics.hasBelly(def) && Cosmetics.hasBelly(first)) {
            Cosmetics.setColor2(def, Cosmetics.color2(first));
         }

         Cosmetics.Def hat = PetExtras.hat(first);
         Cosmetics.Def extra = PetExtras.extra(first);
         PetExtras.setHat(def, hat == null ? null : hat.id());
         PetExtras.setExtra(def, extra == null ? null : extra.id());
      }
   }

   private static int top(Cosmetics.Def def) {
      return def.slot() == Cosmetics.Slot.PET ? 20 : 72;
   }

   private static boolean bellyTabs(Cosmetics.Def def) {
      return Cosmetics.hasBelly(def) && !MediaCosmetics.colorLocked(def.id());
   }

   private Integer curColor(Cosmetics.Def def) {
      return this.bellyEdit && bellyTabs(def) ? Cosmetics.color2(def) : Cosmetics.color(def);
   }

   private void putColor(Cosmetics.Def def, Integer color) {
      if (this.bellyEdit && bellyTabs(def)) {
         Cosmetics.setColor2(def, color);
      } else {
         Cosmetics.setColor(def, color);
      }
   }

   private static int colorH(Cosmetics.Def def) {
      if (!Cosmetics.paintable(def)) {
         return 0;
      } else {
         int tabs = bellyTabs(def) ? 16 : 0;
         if (MediaCosmetics.freeColor(def.id())) {
            return 94 + tabs;
         } else {
            return MediaCosmetics.colorLocked(def.id()) ? 24 : 68 + tabs + (furColors(def) ? 30 : 0);
         }
      }
   }

   private void switchGold(Cosmetics.Def def) {
      this.blurName();
      this.editing = null;
      Cosmetics.Def now = PremiumPets.toggleGold(def);
      this.nameBox.setValue(PetName.raw(now.id()));
      this.editing = now;
      int old = this.popH;
      this.popH = this.popupH(now);
      if (this.popH != old) {
         this.popY = Math.max(this.py + 28 + 4, Math.min(this.py + this.ph - this.popH - 4, this.popY));
      }
   }

   private void blurSearch() {
      if (this.searchBox.isFocused()) {
         this.searchBox.setFocused(false);
         this.setFocused(null);
      }
   }

   private void blurName() {
      if (this.nameBox.isFocused()) {
         this.nameBox.setFocused(false);
         this.setFocused(null);
         ModConfig.get().saveCosmeticsOnly();
      }
   }

   public boolean keyPressed(KeyEvent input) {
      if (!this.nameBox.isFocused() || input.key() != 257 && input.key() != 335) {
         if (!this.searchBox.isFocused() || input.key() != 257 && input.key() != 335) {
            return super.keyPressed(input);
         } else {
            this.blurSearch();
            return true;
         }
      } else {
         this.blurName();
         return true;
      }
   }

   public void removed() {
      this.blurName();
      super.removed();
   }

   private boolean insidePopup(double mx, double my) {
      return this.editing != null && this.hatPick
         ? inside(mx, my, this.hatX, this.hatY, this.hatX + this.hatW, this.hatY + this.hatH)
         : this.editing != null && inside(mx, my, this.popX, this.popY, this.popX + 160, this.popY + this.popH);
   }

   private void renderHatPick(GuiGraphics ctx, Cosmetics.Def pet, int mx, int my) {
      this.popupHots.clear();
      this.wheelOn = false;
      this.sliderY = -10000;

      for (int i = 0; i < this.wingSliderY.length; i++) {
         this.wingSliderY[i] = -10000;
      }

      this.nameBox.visible = false;
      ModConfig c = ModConfig.get();
      boolean two = c.petTwoItems && c.petPremiumHats;
      List<CosmeticsScreen.HatCell> cells = new ArrayList<>();
      if (two) {
         cells.add(new CosmeticsScreen.HatCell(0, null, Lang.t("HAT", "HUT")));
      }

      cells.add(new CosmeticsScreen.HatCell(1, null, Lang.t("No hat", "Kein Hut")));

      for (String id : PetExtras.HATS) {
         if (PetExtras.hatShown(id) && (!two || !PetExtras.EXTRAS.contains(id))) {
            Cosmetics.Def d = Cosmetics.byId(id);
            if (d != null) {
               cells.add(new CosmeticsScreen.HatCell(1, id, d.label()));
            }
         }
      }

      if (two) {
         cells.add(new CosmeticsScreen.HatCell(0, null, Lang.t("EXTRA: GLASSES, SCARF OR BOW", "DAZU: BRILLE, SCHAL ODER FLIEGE")));
         cells.add(new CosmeticsScreen.HatCell(2, null, Lang.t("Nothing", "Nichts")));

         for (String idx : PetExtras.EXTRAS) {
            Cosmetics.Def d = Cosmetics.byId(idx);
            if (d != null) {
               cells.add(new CosmeticsScreen.HatCell(2, idx, d.label()));
            }
         }
      }

      this.hatW = Math.min(420, this.pw - 16);
      int cols = 6;
      int gap = 4;
      int cellW = (this.hatW - 16 - (cols - 1) * gap) / cols;
      int cellH = 46;
      int headH = 13;
      int[] cx = new int[cells.size()];
      int[] cy = new int[cells.size()];
      int col = 0;
      int rowY = 0;

      for (int i = 0; i < cells.size(); i++) {
         if (cells.get(i).kind() == 0) {
            if (col != 0) {
               rowY += cellH + gap;
            }

            if (i > 0) {
               rowY += 2;
            }

            cx[i] = 0;
            cy[i] = rowY;
            rowY += headH;
            col = 0;
         } else {
            cx[i] = col * (cellW + gap);
            cy[i] = rowY;
            if (++col == cols) {
               col = 0;
               rowY += cellH + gap;
            }
         }
      }

      int contentH = rowY + (col == 0 ? 0 : cellH + gap);
      this.hatH = Math.min(26 + contentH + 4, this.ph - 28 - 8);
      this.hatX = this.px + (this.pw - this.hatW) / 2;
      this.hatY = Math.max(this.py + 28 + 4, this.py + (this.ph - this.hatH) / 2);
      Theme.windowShadow(ctx, this.hatX, this.hatY, this.hatX + this.hatW, this.hatY + this.hatH);
      Theme.round(ctx, this.hatX, this.hatY, this.hatX + this.hatW, this.hatY + this.hatH, -166587880);
      Theme.accentOutline(ctx, this.hatX, this.hatY, this.hatX + this.hatW, this.hatY + this.hatH, 0.9F);
      String title = Lang.t("Pet cosmetics", "Cosmetics fürs Tier") + " - " + pet.label();
      ctx.drawString(this.font, Theme.ellipsize(this.font, title, this.hatW - 70), this.hatX + 8, this.hatY + 7, -920842, false);
      String back = Lang.t("Back", "Zurück");
      int bw = this.font.width(back) + 12;
      this.popupButton(ctx, this.hatX + this.hatW - 8 - bw, this.hatY + 5, bw, 12, back, false, mx, my, () -> this.hatPick = false);
      Cosmetics.Def nowHat = PetExtras.hat(pet);
      Cosmetics.Def nowExtra = PetExtras.extra(pet);
      int top = this.hatY + 22;
      int bottom = this.hatY + this.hatH - 4;
      this.hatScroll = Math.max(0, Math.min(Math.max(0, contentH - (bottom - top)), this.hatScroll));
      float time = (float)Util.getMillis() / 1000.0F;
      ctx.enableScissor(this.hatX + 2, top, this.hatX + this.hatW - 2, bottom);
      // Smooth scrolling: the cells glide (the click areas are made from the same drawn place).
      int hatDrawn = this.hatGlide.follow(this.hatScroll);

      for (int ix = 0; ix < cells.size(); ix++) {
         CosmeticsScreen.HatCell cell = cells.get(ix);
         int bx = this.hatX + 8 + cx[ix];
         int by = top + cy[ix] - hatDrawn;
         if (cell.kind() == 0) {
            if (by + headH >= top && by <= bottom) {
               this.heading(ctx, cell.text(), this.hatX, by + 3, this.hatW);
            }
         } else if (by + cellH >= top && by <= bottom) {
            String idxx = cell.id();
            boolean may = idxx == null || PetExtras.hatAllowed(idxx);
            Cosmetics.Def now = cell.kind() == 1 ? nowHat : nowExtra;
            boolean active = idxx == null ? now == null : now != null && now.id().equals(idxx);
            boolean hover = inside(mx, my, bx, by, bx + cellW, by + cellH) && my >= top && my <= bottom;
            Theme.round(ctx, bx, by, bx + cellW, by + cellH, active ? Theme.ITEM_SELECTED : (hover && may ? Theme.CARD_HOVER : Theme.CARD));
            if (active) {
               Theme.accentOutline(ctx, bx, by, bx + cellW, by + cellH, 1.0F);
            }

            int ix1 = Math.max(bx + 2, this.hatX + 2);
            int iy1 = Math.max(by + 2, top);
            int ix2 = bx + cellW - 2;
            int iy2 = Math.min(by + cellH - 11, bottom);
            if (iy2 > iy1) {
               ctx.enableScissor(ix1, iy1, ix2, iy2);
               float yaw = -30.0F + (float)Math.sin(time * 0.8F + ix) * 18.0F;
               StylePreviews.petHatPreview(
                  ctx, bx + 2, by + 2, cellW - 4, cellH - 13, pet.id(), cell.kind() == 1 ? idxx : null, cell.kind() == 2 ? idxx : null, yaw
               );
               ctx.disableScissor();
            }

            if (!may) {
               Theme.round(ctx, bx + 1, by + 1, bx + cellW - 1, by + cellH - 1, Theme.withAlpha(-15987694, 0.55F));
            }

            String label = Theme.ellipsize(this.font, may ? cell.text() : "Premium", (int)((cellW - 4) / 0.75F));
            Theme.smallText(
               ctx,
               this.font,
               label,
               bx + (cellW - this.font.width(label) * 0.75F) / 2.0F,
               by + cellH - 9,
               !may ? -10525067 : (!active && !hover ? -6511697 : -920842),
               0.75F,
               false
            );
            if (may && by >= top - 4 && by + cellH <= bottom + 4) {
               int kind = cell.kind();
               this.popupHots.add(new CosmeticsScreen.Hot(bx, Math.max(by, top), bx + cellW, Math.min(by + cellH, bottom), () -> {
                  if (kind == 1) {
                     PetExtras.setHat(pet, idxx);
                  } else {
                     PetExtras.setExtra(pet, idxx);
                  }
               }));
            }
         }
      }

      ctx.disableScissor();
      int view = bottom - top;
      if (contentH > view) {
         int barH = Math.max(12, view * view / contentH);
         int barY = top + Math.round((view - barH) * ((float)hatDrawn / Math.max(1, contentH - view)));
         ctx.fill(this.hatX + this.hatW - 5, barY, this.hatX + this.hatW - 3, barY + barH, Theme.ACCENT_A);
      }
   }

   private void renderPopup(GuiGraphics ctx, int mx, int my) {
      this.renderPopupBody(ctx, mx, my);
      if (this.editing != null && this.hatPick && this.editing.slot() == Cosmetics.Slot.PET) {
         this.renderHatPick(ctx, this.editing, mx, my);
      }
   }

   private void renderPopupBody(GuiGraphics ctx, int mx, int my) {
      this.popupHots.clear();
      this.wheelOn = false;
      this.nameBox.visible = this.editing != null && this.editing.slot() == Cosmetics.Slot.PET;
      if (!this.nameBox.visible) {
         this.blurName();
      }

      if (this.editing != null) {
         Cosmetics.Def def = this.editing;
         int want = this.popupH(def);
         if (want != this.popH) {
            this.popH = want;
            this.popY = Math.max(this.py + 28 + 4, Math.min(this.py + this.ph - this.popH - 4, this.popY));
         }

         int x = this.popX;
         int y = this.popY;
         int w = 160;
         Theme.windowShadow(ctx, x, y, x + w, y + this.popH);
         Theme.round(ctx, x, y, x + w, y + this.popH, -233696744);
         Theme.accentOutline(ctx, x, y, x + w, y + this.popH, 0.9F);
         ctx.drawString(this.font, Theme.ellipsize(this.font, def.label(), w - 26), x + 8, y + 7, -920842, false);
         this.popupButton(ctx, x + w - 16, y + 5, 11, 11, "×", false, mx, my, () -> this.editing = null);
         this.sliderY = -10000;
         boolean pet = def.slot() == Cosmetics.Slot.PET;
         if (!pet) {
            float hgt = Cosmetics.height(def);
            String value = (hgt > 0.0F ? "+" : "") + new BigDecimal(Float.toString(hgt)).stripTrailingZeros().toPlainString() + " px";
            ctx.drawString(this.font, Lang.t("Height", "Höhe") + ": " + value, x + 8, y + 24, -6511697, false);
            this.popupButton(ctx, x + w - 34, y + 21, 13, 13, "+", false, mx, my, () -> Cosmetics.setHeight(def, Cosmetics.height(def) + 0.5F));
            this.popupButton(ctx, x + w - 19, y + 21, 13, 13, "-", false, mx, my, () -> Cosmetics.setHeight(def, Cosmetics.height(def) - 0.5F));
            this.sliderX1 = x + 8;
            this.sliderX2 = x + w - 8;
            this.sliderY = y + 40;
            Theme.round(ctx, this.sliderX1, this.sliderY, this.sliderX2, this.sliderY + 6, Theme.FIELD);
            int mid = (this.sliderX1 + this.sliderX2) / 2;
            ctx.fill(mid, this.sliderY - 1, mid + 1, this.sliderY + 7, -10525067);
            int knob = this.sliderX1 + Math.round((hgt + 8.0F) / 16.0F * (this.sliderX2 - this.sliderX1));
            ctx.fill(Math.min(knob, mid), this.sliderY + 1, Math.max(knob, mid), this.sliderY + 5, Theme.ACCENT_A);
            Theme.round(ctx, knob - 2, this.sliderY - 2, knob + 3, this.sliderY + 8, -1);
            Theme.smallText(ctx, this.font, Lang.t("lower", "tiefer"), this.sliderX1, this.sliderY + 9, -10525067, 0.75F, false);
            String higher = Lang.t("higher", "höher");
            Theme.smallText(
               ctx, this.font, higher, this.sliderX2 - this.font.width(higher) * 0.75F, this.sliderY + 9, -10525067, 0.75F, false
            );
            String reset = Lang.t("Reset", "Zurücksetzen");
            this.popupButton(ctx, x + 8, y + 56, this.font.width(reset) + 12, 12, reset, false, mx, my, () -> Cosmetics.setHeight(def, 0.0F));
         }

         int cy0 = y + top(def) + 4;
         if (def.slot() == Cosmetics.Slot.PET) {
            int r = cy0 - 4;
            this.heading(ctx, Lang.t("LOOK", "AUSSEHEN"), x, r, w);
            r += 10;
            int pct = Math.round(Cosmetics.size(def) * 100.0F);
            ctx.drawString(this.font, Lang.t("Size", "Größe") + ": " + pct + "%", x + 8, r + 3, -6511697, false);
            this.popupButton(ctx, x + w - 34, r + 1, 13, 13, "+", false, mx, my, () -> Cosmetics.setSize(def, Cosmetics.size(def) + 0.1F));
            this.popupButton(ctx, x + w - 19, r + 1, 13, 13, "-", false, mx, my, () -> Cosmetics.setSize(def, Cosmetics.size(def) - 0.1F));
            r += 16;
            String normal = Lang.t("Normal", "Normal");
            this.popupButton(ctx, x + 8, r, this.font.width(normal) + 12, 12, normal, pct == 100, mx, my, () -> Cosmetics.setSize(def, 1.0F));
            if (PremiumPets.canGold(def)) {
               boolean may = DiscordLink.has(32);
               boolean gold = PremiumPets.isGold(def.id());
               String text = may ? (gold ? "✔ " : "") + Lang.t("In gold", "In Gold") : "Gold: Premium";
               int gw = this.font.width(text) + 12;
               this.popupButton(ctx, x + w - 8 - gw, r, gw, 12, text, gold, mx, my, () -> {
                  if (may) {
                     this.switchGold(def);
                  }
               });
            }

            r += 15;
            Cosmetics.Def hat = PetExtras.hat(def);
            Cosmetics.Def extra = PetExtras.extra(def);
            String hatLabel = Lang.t("Pet cosmetics", "Cosmetics fürs Tier")
               + (hat == null ? "" : ": " + hat.label())
               + (extra == null ? "" : " + " + extra.label());
            this.popupButton(
               ctx, x + 8, r, w - 16, 14, Theme.ellipsize(this.font, hatLabel + " ›", w - 24), hat != null || extra != null, mx, my, () -> {
                  this.blurName();
                  this.hatPick = true;
                  this.hatScroll = 0;
               }
            );
            r += 17;
            if (copyShown(def)) {
               String copy = Lang.t("Same as 1st companion", "Wie beim 1. Begleiter");
               this.popupButton(ctx, x + 8, r, w - 16, 12, Theme.ellipsize(this.font, copy, w - 24), false, mx, my, () -> copyFromFirst(def));
               r += 15;
            }

            this.heading(ctx, Lang.t("NAME & BABY", "NAME & BABY"), x, r + 1, w);
            r += 11;
            String label = "Name:";
            int fx = x + 8 + this.font.width(label) + 5;
            ctx.drawString(this.font, label, x + 8, r + 4, -6511697, false);
            Theme.round(ctx, fx, r, x + w - 8, r + 15, Theme.FIELD);
            if (this.nameBox.isFocused()) {
               Theme.accentOutline(ctx, fx, r, x + w - 8, r + 15, 0.9F);
            }

            this.nameBox.setX(fx + 4);
            this.nameBox.setY(r + 4);
            this.nameBox.setWidth(x + w - 8 - fx - 6);
            this.popupHots.add(new CosmeticsScreen.Hot(fx, r, x + w - 8, r + 15, () -> {
               this.nameBox.setFocused(true);
               this.setFocused(this.nameBox);
            }));
            r += 19;
            boolean baby = PetExtras.isBaby(def);
            String grow = baby ? Lang.t("Make it grown up", "Sofort groß") : Lang.t("Make it a baby", "Als Baby");
            int gw2 = this.font.width(grow) + 12;
            this.popupButton(ctx, x + 8, r, gw2, 12, grow, false, mx, my, () -> PetExtras.setBaby(def, !baby));
            String info = baby
               ? Lang.t("Baby: " + Math.round(PetExtras.growth(def) * 100.0F) + "% grown", "Baby: zu " + Math.round(PetExtras.growth(def) * 100.0F) + " % groß")
               : Lang.t("grows up in 5 h of playing", "wächst in 5 Std. Spielzeit");
            Theme.smallText(
               ctx, this.font, Theme.ellipsize(this.font, info, (int)((w - gw2 - 20) / 0.75F)), x + 12 + gw2, r + 3.5F, -10525067, 0.75F, false
            );
            r += 16;
            cy0 = r + 6;
         }

         if (def.wings()) {
            ctx.fill(x + 8, cy0 - 5, x + w - 8, cy0 - 4, Theme.withAlpha(-1, 0.08F));
            this.wingRow(ctx, def, false, x, cy0, w, mx, my);
            this.wingRow(ctx, def, true, x, cy0 + 30, w, mx, my);
            boolean sync = Cosmetics.wingSync(def);
            String syncLabel = (sync ? "✔ " : "") + Lang.t("Sync", "Synchron");
            this.popupButton(
               ctx, x + 8, cy0 + 62, this.font.width(syncLabel) + 12, 12, syncLabel, sync, mx, my, () -> Cosmetics.setWingSync(def, !sync)
            );
            String wReset = Lang.t("Reset", "Zurücksetzen");
            int rw = this.font.width(wReset) + 12;
            this.popupButton(ctx, x + w - 8 - rw, cy0 + 62, rw, 12, wReset, false, mx, my, () -> Cosmetics.resetWings(def));
            cy0 += 80;
         }

         if (colorH(def) != 0) {
            ctx.fill(x + 8, cy0 - 5, x + w - 8, cy0 - 4, Theme.withAlpha(-1, 0.08F));
            if (bellyTabs(def)) {
               String topLabel = Lang.t("Top", "Oben");
               String bellyLabel = Lang.t("Belly", "Bauch");
               int tw = this.font.width(topLabel) + 12;
               this.popupButton(ctx, x + 8, cy0 - 1, tw, 12, topLabel, !this.bellyEdit, mx, my, () -> this.bellyEdit = false);
               this.popupButton(
                  ctx, x + 12 + tw, cy0 - 1, this.font.width(bellyLabel) + 12, 12, bellyLabel, this.bellyEdit, mx, my, () -> this.bellyEdit = true
               );
               cy0 += 16;
            }

            if (MediaCosmetics.freeColor(def.id())) {
               this.wheel(ctx, def, x, cy0, w, mx, my);
            } else if (MediaCosmetics.colorLocked(def.id())) {
               Theme.smallText(
                  ctx, this.font, Lang.t("Pick any color: only with VIP", "Farbe selbst wählen: nur mit VIP"), x + 8, cy0 + 3, -10525067, 0.75F, false
               );
            } else {
               boolean fur = furColors(def);
               ctx.drawString(this.font, fur ? Lang.t("Fur color", "Fellfarbe") : Lang.t("Color", "Farbe"), x + 8, cy0, -6511697, false);
               Integer current = this.curColor(def);
               int sx = x + 8;
               int sy = cy0 + 12;
               int size = 14;
               int step = (w - 16 - size) / 5;
               int off = 0;
               if (fur) {
                  for (int i = 0; i < Cosmetics.FUR.size(); i++) {
                     Cosmetics.Dye dye = Cosmetics.FUR.get(i);
                     int cx = sx + i * step;
                     boolean active = current != null && (current & 16777215) == (dye.color() & 16777215);
                     boolean hover = inside(mx, my, cx, sy, cx + size, sy + size);
                     Theme.round(ctx, cx + 1, sy + 1, cx + size - 1, sy + size - 1, dye.color());
                     if (active || hover) {
                        Theme.outline(ctx, cx, sy, cx + size, sy + size, active ? -1 : -2130706433);
                     }

                     this.popupHots.add(new CosmeticsScreen.Hot(cx, sy, cx + size, sy + size, () -> Cosmetics.setColor(def, dye.color())));
                  }

                  ctx.drawString(this.font, Lang.t("Colorful", "Bunt"), x + 8, cy0 + 30, -6511697, false);
                  off = 30;
                  sy += off;
               }

               for (int i = 0; i < Cosmetics.DYES.size(); i++) {
                  Cosmetics.Dye dye = Cosmetics.DYES.get(i);
                  int cx = sx + i % 6 * step;
                  int cy = sy + i / 6 * (size + 4);
                  boolean active = current != null && (current & 16777215) == (dye.color() & 16777215);
                  boolean hover = inside(mx, my, cx, cy, cx + size, cy + size);
                  Theme.round(ctx, cx + 1, cy + 1, cx + size - 1, cy + size - 1, dye.color());
                  if (active || hover) {
                     Theme.outline(ctx, cx, cy, cx + size, cy + size, active ? -1 : -2130706433);
                  }

                  this.popupHots.add(new CosmeticsScreen.Hot(cx, cy, cx + size, cy + size, () -> this.putColor(def, dye.color())));
               }

               String original = Lang.t("Original color", "Originalfarbe");
               this.popupButton(
                  ctx,
                  x + 8,
                  cy0 + 48 + off,
                  this.font.width(original) + 12,
                  12,
                  original,
                  current == null,
                  mx,
                  my,
                  () -> this.putColor(def, null)
               );
            }
         }
      }
   }

   private void wheel(GuiGraphics ctx, Cosmetics.Def def, int x, int y, int w, int mx, int my) {
      ctx.drawString(this.font, Lang.t("Mix a color", "Farbe mischen"), x + 8, y, -6511697, false);
      Integer current = this.curColor(def);
      this.wheelOn = true;
      this.wheelX = x + 8;
      this.wheelY = y + 13;
      ColorWheel.draw(ctx, this.wheelX, this.wheelY, 56, current != null && !rainbow(def) ? current | 0xFF000000 : -1);
      int sx = x + 8 + ColorWheel.width(56) + 10;
      int size = 13;

      for (int i = 0; i < Cosmetics.DYES.size(); i++) {
         Cosmetics.Dye dye = Cosmetics.DYES.get(i);
         int cx = sx + i % 4 * (size + 2);
         int cy = this.wheelY + i / 4 * (size + 8);
         boolean active = current != null && (current & 16777215) == (dye.color() & 16777215);
         Theme.round(ctx, cx + 1, cy + 1, cx + size - 1, cy + size - 1, dye.color());
         if (active || inside(mx, my, cx, cy, cx + size, cy + size)) {
            Theme.outline(ctx, cx, cy, cx + size, cy + size, active ? -1 : -2130706433);
         }

         this.popupHots.add(new CosmeticsScreen.Hot(cx, cy, cx + size, cy + size, () -> this.putColor(def, dye.color())));
      }

      boolean shell = "lightarmor".equals(def.id());
      String original = shell ? "Original" : Lang.t("Original color", "Originalfarbe");
      if (shell) {
         String all = Lang.t("Rainbow", "Regenbogen");
         int aw = this.font.width(all) + 12;
         this.popupButton(ctx, x + w - 8 - aw, y + 75, aw, 12, all, rainbow(def), mx, my, () -> Cosmetics.setColor(def, -16711423));
      }

      this.popupButton(ctx, x + 8, y + 75, this.font.width(original) + 12, 12, original, current == null, mx, my, () -> this.putColor(def, null));
   }

   private static boolean rainbow(Cosmetics.Def def) {
      Integer c = Cosmetics.color(def);
      return c != null && c == -16711423 && "lightarmor".equals(def.id());
   }

   private void pickColor(double mx, double my) {
      Integer now = rainbow(this.editing) ? null : this.curColor(this.editing);
      this.putColor(this.editing, ColorWheel.pick(this.dragSlider - 10, mx, my, this.wheelX, this.wheelY, 56, now == null ? -1 : now | 0xFF000000));
   }

   private void renderSets(GuiGraphics ctx, int mx, int my) {
      this.setHots.clear();
      this.hoveredSet = null;
      boolean may = DiscordLink.has(16);
      int n = VipSets.SETS.size();
      int gap = 3;
      int w = (this.vx2 - this.vx1 - 12 - gap * (n - 1)) / n;
      int y = this.vy1 + 15;
      Theme.smallText(ctx, this.font, "VIP-SETS", this.vx1 + 6, this.vy1 + 6, -6511697, 0.75F, false);

      for (int i = 0; i < n; i++) {
         VipSets.Set set = VipSets.SETS.get(i);
         int x = this.vx1 + 6 + i * (w + gap);
         boolean on = may && VipSets.worn(set);
         boolean hover = inside(mx, my, x, y, x + w, y + 14) && !this.insidePopup(mx, my);
         if (hover) {
            this.hoveredSet = set;
         }

         Theme.round(ctx, x, y, x + w, y + 14, on ? Theme.ITEM_SELECTED : (hover ? Theme.CARD_HOVER : Theme.FIELD));
         ctx.fill(x + 3, y + 12, x + w - 3, y + 13, Theme.withAlpha(set.color(), may ? 1.0F : 0.45F));
         String label = set.label();
         float sc = Math.min(0.85F, (w - 4.0F) / Math.max(1, this.font.width(label)));
         Theme.smallText(
            ctx,
            this.font,
            label,
            x + (w - this.font.width(label) * sc) / 2.0F,
            y + 6 - 4.0F * sc,
            !on && !hover ? -6511697 : -920842,
            sc,
            false
         );
         this.setHots.add(new CosmeticsScreen.Hot(x, y, x + w, y + 14, () -> VipSets.wear(set)));
      }
   }

   private static boolean furColors(Cosmetics.Def def) {
      return def.anchor() == Cosmetics.Anchor.GROUND && def.dyeable() && !MediaCosmetics.exclusive(def.id());
   }

   private void wingRow(GuiGraphics ctx, Cosmetics.Def def, boolean right, int x, int y, int w, int mx, int my) {
      float v = Cosmetics.wingShift(def, right);
      String value = (v > 0.0F ? "+" : "") + new BigDecimal(Float.toString(v)).stripTrailingZeros().toPlainString() + " px";
      String name = right ? Lang.t("Right wing", "Rechter Flügel") : Lang.t("Left wing", "Linker Flügel");
      ctx.drawString(this.font, name + ": " + value, x + 8, y + 3, -6511697, false);
      this.popupButton(ctx, x + w - 34, y, 13, 13, "<", false, mx, my, () -> Cosmetics.setWingShift(def, right, Cosmetics.wingShift(def, right) - 0.5F));
      this.popupButton(ctx, x + w - 19, y, 13, 13, ">", false, mx, my, () -> Cosmetics.setWingShift(def, right, Cosmetics.wingShift(def, right) + 0.5F));
      int sy = y + 18;
      this.wingSliderY[right ? 1 : 0] = sy;
      Theme.round(ctx, this.sliderX1, sy, this.sliderX2, sy + 6, Theme.FIELD);
      int mid = (this.sliderX1 + this.sliderX2) / 2;
      ctx.fill(mid, sy - 1, mid + 1, sy + 7, -10525067);
      int knob = this.sliderX1 + Math.round((v + 8.0F) / 16.0F * (this.sliderX2 - this.sliderX1));
      ctx.fill(Math.min(knob, mid), sy + 1, Math.max(knob, mid), sy + 5, Theme.ACCENT_B);
      Theme.round(ctx, knob - 2, sy - 2, knob + 3, sy + 8, -1);
   }

   private void popupButton(GuiGraphics ctx, int x, int y, int w, int h, String label, boolean active, int mx, int my, Runnable action) {
      boolean hover = inside(mx, my, x, y, x + w, y + h);
      Theme.round(ctx, x, y, x + w, y + h, active ? Theme.ACCENT_A : (hover ? Theme.CARD_HOVER : Theme.CARD));
      ctx.drawString(
         this.font, label, x + (w - this.font.width(label)) / 2, y + (h - 8) / 2 + 1, !hover && !active ? -6511697 : -920842, false
      );
      this.popupHots.add(new CosmeticsScreen.Hot(x, y, x + w, y + h, action));
   }

   private void setSliderFromMouse(double mx) {
      float t = (float)((mx - this.sliderX1) / Math.max(1, this.sliderX2 - this.sliderX1));
      float v = Math.max(0.0F, Math.min(1.0F, t)) * 16.0F - 8.0F;
      if (this.dragSlider == 1) {
         Cosmetics.setHeight(this.editing, v);
      } else if (this.dragSlider >= 2) {
         Cosmetics.setWingShift(this.editing, this.dragSlider == 3, v);
      }
   }

   private static void clearSlot(Cosmetics.Slot slot) {
      Cosmetics.Def worn = Cosmetics.byId(Cosmetics.selectedId(slot));
      if (worn != null) {
         Cosmetics.toggle(worn);
      }
   }

   private void renderPreview(GuiGraphics ctx, int mx, int my) {
      Theme.round(ctx, this.vx1, this.vy1, this.vx2, this.vy2, Theme.CARD);
      this.renderSets(ctx, mx, my);
      ModConfig c = ModConfig.get();
      List<String> ids = new ArrayList<>();
      boolean tryOn = inside(mx, my, this.gx1, this.gy1, this.gx2, this.gy2);

      for (Cosmetics.Slot s : Cosmetics.Slot.values()) {
         String id = Cosmetics.selectedId(s);
         if (tryOn && s == tab && !choosingSecond()) {
            id = this.hovered == null ? id : this.hovered.id();
         }

         String part = this.hoveredSet == null
            ? null
            : (s == Cosmetics.Slot.HEAD ? "crown" : (s == Cosmetics.Slot.BACK ? "wings" : (s == Cosmetics.Slot.AURA ? "aura" : null)));
         if (part != null) {
            ids.add(VipSets.part(this.hoveredSet, part).id());
         } else if (!id.isEmpty() && (c.cosmeticsOn || tryOn) && (!Cosmetics.hidden(s) || tryOn && s == tab)) {
            ids.add(id);
         }
      }

      String id2 = Cosmetics.selectedPet2Id();
      if (tryOn && choosingSecond() && this.hovered != null) {
         id2 = this.hovered.id();
      }

      boolean show2 = (c.cosmeticsOn || tryOn) && (!Cosmetics.hidden(Cosmetics.Slot.PET) || tryOn && tab == Cosmetics.Slot.PET);
      if (!id2.isEmpty() && show2 && !id2.equals(Cosmetics.selectedId(Cosmetics.Slot.PET))) {
         ids.add("~" + id2);
      }

      if (PocketPlayer.active()) {
         ids.add("#pocket");
      }

      int h = this.vy2 - this.vy1 - 16 - 28;
      ctx.enableScissor(this.vx1, this.vy1, this.vx2, this.vy2);
      String shown = String.join(",", ids);
      if (ids.contains("#pocket") && "head".equals(PocketPlayer.pose())) {
         shown = "^" + shown;
      }

      StylePreviews.cosmeticPreview(ctx, this.vx1, this.vy1 + 30, this.vx2 - this.vx1, h, shown, yaw);
      ctx.disableScissor();
      boolean onlyMedia = tryOn && MediaCosmetics.locked(this.hovered);
      boolean onlyVip = this.hoveredSet != null && !DiscordLink.has(16);
      if (onlyVip) {
         onlyMedia = true;
      }

      String hint = onlyVip
         ? Lang.t("Only for VIP", "Nur für VIP")
         : (
            this.hoveredSet != null
               ? Lang.t("Click again: cape or wings", "Nochmal klicken: Cape/Flügel")
               : (
                  onlyMedia
                     ? MediaCosmetics.who(this.hovered.id())
                     : (c.cosmeticsOn ? Lang.t("Drag to rotate", "Ziehen zum Drehen") : Lang.t("Cosmetics are off", "Cosmetics sind aus"))
               )
         );
      Theme.smallText(
         ctx,
         this.font,
         hint,
         (this.vx1 + this.vx2 - this.font.width(hint) * 0.75F) / 2.0F,
         this.vy2 - 11,
         onlyMedia ? Theme.ACCENT_SOFT : -10525067,
         0.75F,
         false
      );
   }

   private void toggle(GuiGraphics ctx, int x, int y, int w, int h, String label, boolean on, int mx, int my, Runnable action) {
      boolean hover = inside(mx, my, x, y, x + w, y + h);
      Theme.round(ctx, x, y, x + w, y + h, on ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.5F : 0.0F) : (hover ? Theme.CARD_HOVER : Theme.FIELD));
      ctx.fill(x + 6, y + 6, x + 10, y + 10, on ? -1 : -10525067);
      ctx.drawString(this.font, label, x + 14, y + (h - 8) / 2, on ? -1 : -6511697, false);
      this.hots.add(new CosmeticsScreen.Hot(x, y, x + w, y + h, action));
   }

   private void button(GuiGraphics ctx, int x, int y, int w, int h, String label, int mx, int my, Runnable action) {
      boolean hover = inside(mx, my, x, y, x + w, y + h);
      Theme.round(ctx, x, y, x + w, y + h, hover ? Theme.CARD_HOVER : Theme.CARD);
      ctx.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + (h - 8) / 2, hover ? -920842 : -6511697, false);
      this.hots.add(new CosmeticsScreen.Hot(x, y, x + w, y + h, action));
   }

   private static boolean inside(double mx, double my, int x1, int y1, int x2, int y2) {
      return mx >= x1 && mx < x2 && my >= y1 && my < y2;
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      if (!inside(click.x(), click.y(), this.gx1, this.rowY, this.searchX2, this.rowY + 16)) {
         this.blurSearch();
      }

      if (click.button() == 1 && (this.editing == null || !this.hatPick && !this.insidePopup(click.x(), click.y()))) {
         for (CosmeticsScreen.CardSpot c : this.cardSpots) {
            if (inside(click.x(), click.y(), c.x1(), c.y1(), c.x2(), c.y2())) {
               if (ModConfig.get().sounds) {
                  Compat.playClick();
               }

               this.blurName();
               this.openPopup(c.def(), c.x1(), c.x2(), c.y1());
               return true;
            }
         }
      }

      if (click.button() == 0 && this.editing != null) {
         if (!this.insidePopup(click.x(), click.y())) {
            if (this.hatPick) {
               this.hatPick = false;
            } else {
               this.editing = null;
            }

            return true;
         } else {
            this.blurName();
            if (inside(click.x(), click.y(), this.sliderX1 - 3, this.sliderY - 3, this.sliderX2 + 3, this.sliderY + 9)) {
               this.dragSlider = 1;
               this.setSliderFromMouse(click.x());
               return true;
            } else {
               int part = this.wheelOn ? ColorWheel.part(click.x(), click.y(), this.wheelX, this.wheelY, 56) : -1;
               if (part >= 0) {
                  this.dragSlider = 10 + part;
                  this.pickColor(click.x(), click.y());
                  return true;
               } else {
                  for (int i = 0; i < 2 && this.editing.wings(); i++) {
                     if (inside(click.x(), click.y(), this.sliderX1 - 3, this.wingSliderY[i] - 3, this.sliderX2 + 3, this.wingSliderY[i] + 9)) {
                        this.dragSlider = 2 + i;
                        this.setSliderFromMouse(click.x());
                        return true;
                     }
                  }

                  for (CosmeticsScreen.Hot h : this.popupHots) {
                     if (inside(click.x(), click.y(), h.x1(), h.y1(), h.x2(), h.y2())) {
                        if (ModConfig.get().sounds) {
                           Compat.playClick();
                        }

                        h.action().run();
                        return true;
                     }
                  }

                  return true;
               }
            }
         }
      } else {
         if (click.button() == 0) {
            for (CosmeticsScreen.Hot hx : this.setHots) {
               if (inside(click.x(), click.y(), hx.x1(), hx.y1(), hx.x2(), hx.y2())) {
                  if (ModConfig.get().sounds) {
                     Compat.playClick();
                  }

                  hx.action().run();
                  return true;
               }
            }

            if (inside(click.x(), click.y(), this.vx1, this.vy1, this.vx2, this.vy2)) {
               this.dragging = true;
               return true;
            }

            for (CosmeticsScreen.Hot hxx : this.hots) {
               if (inside(click.x(), click.y(), hxx.x1(), hxx.y1(), hxx.x2(), hxx.y2())) {
                  if (ModConfig.get().sounds) {
                     Compat.playClick();
                  }

                  hxx.action().run();
                  return true;
               }
            }

            if (inside(click.x(), click.y(), this.px, this.py, this.px + this.pw, this.py + 28)) {
               this.startMove(click.x(), click.y());
               return true;
            }
         }

         return super.mouseClickedScaled(click, doubled);
      }
   }

   @Override
   protected void onWindowMoved() {
      int ox = this.px;
      int oy = this.py;
      this.initScaled();
      this.popX = this.popX + (this.px - ox);
      this.popY = this.popY + (this.py - oy);
   }

   @Override
   protected boolean mouseDraggedScaled(MouseButtonEvent click, double dx, double dy) {
      if (this.dragSlider != 0 && this.editing != null) {
         if (this.dragSlider >= 10) {
            this.pickColor(click.x(), click.y());
         } else {
            this.setSliderFromMouse(click.x());
         }

         return true;
      } else if (this.dragging) {
         yaw = (yaw + (float)dx * 1.6F) % 360.0F;
         return true;
      } else {
         return super.mouseDraggedScaled(click, dx, dy);
      }
   }

   @Override
   protected boolean mouseReleasedScaled(MouseButtonEvent click) {
      this.dragging = false;
      this.dragSlider = 0;
      return super.mouseReleasedScaled(click);
   }

   @Override
   protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (this.editing != null && this.hatPick && this.insidePopup(mouseX, mouseY)) {
         this.hatScroll = this.hatScroll - (int)Math.round(vertical * 16.0);
         return true;
      } else {
         this.scrollTarget = this.scrollTarget - (float)vertical * (this.cardH + 6) * 0.6F;
         this.clampScroll();
         return true;
      }
   }

   public void onClose() {
      if (this.editing != null && this.hatPick) {
         this.hatPick = false;
      } else if (this.editing != null) {
         this.editing = null;
      } else if (!query.isEmpty()) {
         this.searchBox.setValue("");
      } else {
         if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
         }
      }
   }

   public void onFilesDrop(List<Path> paths) {
      List<Cosmetics.Def> added = CustomCapes.importFiles(paths);
      if (!added.isEmpty()) {
         tab = Cosmetics.Slot.BACK;
         Cosmetics.Def first = added.get(0);
         if (!first.id().equals(Cosmetics.selectedId(Cosmetics.Slot.BACK))) {
            Cosmetics.toggle(first);
         }

         this.scroll = this.scrollTarget = 0.0F;
         this.clampScroll();
      }
   }

   void filterForTest(String text, int group, boolean favorites) {
      filter = group;
      onlyFavorites = favorites;
      this.searchBox.setValue(text);
      this.scroll = this.scrollTarget = 0.0F;
      this.clampScroll();
   }

   int foundForTest() {
      return this.entries().size();
   }

   void typeNameForTest(String text) {
      this.nameBox.setFocused(true);
      this.setFocused(this.nameBox);
      this.nameBox.setValue(text);
   }

   void openSettingsForTest(String id) {
      Cosmetics.Def def = Cosmetics.byId(id);
      if (def != null) {
         this.openPopup(def, this.gx1, this.gx1 + this.cardW, this.gy1);
      }
   }

   void openSettingsLowForTest(String id) {
      Cosmetics.Def def = Cosmetics.byId(id);
      if (def != null) {
         this.openPopup(def, this.gx1, this.gx1 + this.cardW, this.gy2 - this.cardH);
      }
   }

   boolean rightClickCardForTest(int n) {
      if (this.cardSpots.size() <= n) {
         return false;
      } else {
         CosmeticsScreen.CardSpot c = this.cardSpots.get(n);
         this.mouseClickedScaled(new MouseButtonEvent((c.x1() + c.x2()) / 2.0, (c.y1() + c.y2()) / 2.0, new MouseButtonInfo(1, 0)), false);
         return this.editing == c.def();
      }
   }

   String editingForTest() {
      return this.editing == null ? "-" : this.editing.id();
   }

   void hatPickForTest(boolean on) {
      this.hatPick = on;
   }

   private record CardSpot(int x1, int y1, int x2, int y2, Cosmetics.Def def) {
   }

   private record HatCell(int kind, String id, String text) {
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }
}
