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
}
