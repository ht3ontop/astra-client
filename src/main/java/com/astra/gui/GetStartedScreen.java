package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.compat.Gui;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** "Get started": a short tour through Astra on the first start (and any time from Settings › About). */
public class GetStartedScreen extends Screen {
   private record Page(String title, String text) {
   }

   private static final Identifier ICON = Identifier.fromNamespaceAndPath("astra", "icon.png");
   private final Screen parent;
   private int page;

   public GetStartedScreen(Screen parent) {
      super(Component.literal("Get started"));
      this.parent = parent;
   }

   private static Path doneFile() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("tour_done.txt");
   }

   /** True only on the very first start with Astra. */
   public static boolean firstTime() {
      if (Files.exists(doneFile()) || FabricLoader.getInstance().isDevelopmentEnvironment()) {
         return false;
      }

      done();
      return true;
   }

   private static void done() {
      try {
         Files.createDirectories(doneFile().getParent());
         com.astra.AtomicIo.writeString(doneFile(), "1", StandardCharsets.UTF_8);
      } catch (Exception ignored) {
      }
   }

   private static List<Page> pages() {
      String key = com.astra.AstraClient.openKeyName();
      return List.of(
         new Page("Welcome to Astra Client", "Cosmetics, emotes, PvP modules and your own HUD in one mod. This tour takes half a minute — or skip it, it's under Settings › About any time."),
         new Page("The menu", "Press " + key + " anywhere (also on the title screen). On the left: Modules, Looks (textures), Settings, Social (friends and accounts), Wardrobe (cosmetics) and Profiles (saved setups)."),
         new Page("Modules", "Each card has a switch. Click a card and its settings open on the right while the other modules stay in view. Search at the top finds any module or setting."),
         new Page("Your HUD", "Keystrokes, FPS, ping, the totem counter and the armor HUD can go anywhere: Settings › HUD Editor, then drag them. Right-click puts one back."),
         new Page("Wardrobe and tokens", "Capes, wings, hats, auras, pets and emotes cost tokens. Claim 250 free tokens every day in the Wardrobe (more on every 7th day in a row). Key B opens the emote wheel."),
         new Page("Friends", "Social › Friends: add friends, chat, send pictures and join each other's worlds. Invite people to Astra — with 8 invites you can ask for your own creator code."),
         new Page("All set!", "Have fun. Found a bug or have an idea? Settings › About › Report a bug / Suggest something.")
      );
   }

   @Override
   protected void init() {
      int cx = this.width / 2;
      int y = this.height / 2 + 50;
      boolean last = this.page == pages().size() - 1;
      if (this.page > 0) {
         this.addRenderableWidget(Button.builder(Component.literal("‹ Back"), b -> this.go(this.page - 1)).bounds(cx - 154, y, 100, 20).build());
      } else {
         this.addRenderableWidget(Button.builder(Component.literal("Skip"), b -> this.onClose()).bounds(cx - 154, y, 100, 20).build());
      }

      this.addRenderableWidget(Button.builder(Component.literal(last ? "Open the menu" : this.page == 0 ? "Start the tour ›" : "Next ›"),
         b -> {
            if (last) {
               this.minecraft.setScreen(new AstraScreen(this.parent));
            } else {
               this.go(this.page + 1);
            }
         }).bounds(cx + 54, y, 100, 20).build());
      if (last) {
         this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose()).bounds(cx - 50, y, 100, 20).build());
      }
   }

   private void go(int p) {
      this.dir = p >= this.page ? 1 : -1;
      this.changedAt = System.currentTimeMillis();
      this.page = Math.max(0, Math.min(pages().size() - 1, p));
      this.rebuildWidgets();
   }

   @Override
   public void onClose() {
      done();
      this.minecraft.setScreen(this.parent);
   }

   /** The card and its text go under the buttons (drawn with the background). */
   @Override
   public void renderBackground(GuiGraphics ctx, int mx, int my, float delta) {
      super.renderBackground(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         this.renderLab(ctx);
         return;
      }

      Page p = pages().get(this.page);
      int w = Math.min(320, this.width - 40);
      int x = (this.width - w) / 2;
      int top = this.height / 2 - 80;
      int cardH = this.height / 2 + 80 - (top - 10);
      MenuTheme.roundR(ctx, x - 10, top - 10, w + 20, cardH, 8, 0xE0101016);
      MenuTheme.outlineR(ctx, x - 10, top - 10, w + 20, cardH, 8, MenuTheme.edgeSoft());
      Gui.texture(ctx, ICON, this.width / 2 - 14, top, 28, 28, 128, 128, -1);
      ctx.drawCenteredString(this.font, Component.literal(p.title()), this.width / 2, top + 36, 0xFF000000 | MenuTheme.accent());
      int y = top + 52;
      for (var line : this.font.split(Component.literal(p.text()), w)) {
         ctx.drawCenteredString(this.font, line, this.width / 2, y, MenuTheme.text());
         y += 11;
      }

      // Page dots.
      int n = pages().size();
      int dx = this.width / 2 - n * 5;
      for (int i = 0; i < n; i++) {
         ctx.fill(dx + i * 10, top + 122, dx + i * 10 + 6, top + 124, i == this.page ? 0xFF000000 | MenuTheme.accent() : 0x50FFFFFF);
      }
   }

   private static final com.astra.gui.lab.Icon[] ICONS = {
      com.astra.gui.lab.Icon.LOGO, com.astra.gui.lab.Icon.GRID, com.astra.gui.lab.Icon.SLIDERS, com.astra.gui.lab.Icon.MONITOR,
      com.astra.gui.lab.Icon.SHIRT, com.astra.gui.lab.Icon.USERS, com.astra.gui.lab.Icon.CHECK
   };
   private final long openedAt = System.currentTimeMillis();
   private long changedAt;
   private int dir = 1;

   /** Glass / Graphite: one window, an icon well per page, the text sliding in when the page changes. */
   private void renderLab(GuiGraphics ctx) {
      LabUi.frame();
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      Page p = pages().get(this.page);
      long now = System.currentTimeMillis();
      float open = LabUi.ease((now - this.openedAt) / 320.0F);
      float turn = LabUi.ease((now - this.changedAt) / 300.0F);
      float w = Math.min(330.0F, this.width - 30.0F);
      float x = (this.width - w) / 2.0F;
      float top = this.height / 2.0F - 100.0F;
      float h = this.height / 2.0F + 50.0F + 32.0F - top;
      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.alpha(open);
      LabUi.window(x, top + (1.0F - open) * 8.0F, w, h);
      float cx = this.width / 2.0F;
      float shift = (1.0F - turn) * 14.0F * this.dir;
      com.astra.gui.lab.Lab.alpha(open * turn);
      float well = 34.0F;
      com.astra.gui.lab.Icon icon = ICONS[Math.min(this.page, ICONS.length - 1)];
      float wr = Math.min(d.wellRadius * 0.5F, well / 2.0F);
      com.astra.gui.lab.Lab.rect(cx - well / 2.0F + shift, top + 16.0F, well, well, wr, d.wellOn);
      com.astra.gui.lab.Lab.border(cx - well / 2.0F + shift, top + 16.0F, well, well, wr, 1.0F, d.wellLine, d.wellLine);
      if (this.page == 0) {
         com.astra.gui.lab.Lab.logo(cx + shift, top + 16.0F + well / 2.0F, 18.0F, d.accent);
      } else {
         com.astra.gui.lab.Lab.icon(icon, cx + shift, top + 16.0F + well / 2.0F, 16.0F, d.iconStroke, d.wellOnIcon);
      }

      LabUi.centered(com.astra.gui.lab.Lab.BOLD, 12.0F, p.title(), cx + shift, top + 66.0F, d.text);
      float y = top + 84.0F;
      for (String line : LabUi.wrap(com.astra.gui.lab.Lab.MEDIUM, 7.8F, p.text(), w - 40.0F)) {
         LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 7.8F, line, cx + shift, y, d.muted);
         y += 11.0F;
      }

      com.astra.gui.lab.Lab.alpha(open);
      int n = pages().size();
      float dotsY = this.height / 2.0F + 50.0F - 12.0F;
      float total = 0.0F;
      float[] ws = new float[n];
      for (int i = 0; i < n; i++) {
         ws[i] = 4.0F + 10.0F * com.astra.gui.lab.Lab.anim("tour:dot" + i, i == this.page ? 1.0F : 0.0F, 14.0F);
         total += ws[i] + (i > 0 ? 4.0F : 0.0F);
      }

      float dx = cx - total / 2.0F;
      for (int i = 0; i < n; i++) {
         float on = (ws[i] - 4.0F) / 10.0F;
         com.astra.gui.lab.Lab.rect(dx, dotsY - 2.0F, ws[i], 4.0F, 2.0F, com.astra.gui.lab.Lab.mix(d.trackOff, d.accent, on));
         dx += ws[i] + 4.0F;
      }

      com.astra.gui.lab.Lab.end();
   }
}
