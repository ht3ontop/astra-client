package com.astra.gui;

import com.astra.AstraClient;
import com.astra.MenuTheme;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.lwjgl.glfw.GLFW;

/**
 * The escape menu, your way: "Edit menu" (top right) lets you drag every button where you want it and add buttons of
 * your own - a shortcut to any module's settings, a switch for a module, the Astra menu, the HUD editor. The layout is
 * saved in config/astra/pause_layout.json and put back every time the menu opens.
 */
public final class PauseEditor {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

   /** A button of your own. fx: pixels right of the screen's middle, fy: pixels from the top (the same anchors the vanilla buttons have, so they stay together at any window size). */
   record Custom(String id, String label, String kind, String target, int fx, int fy, int w) {
   }

   private static final Map<String, int[]> MOVES = new LinkedHashMap<>();
   private static final List<Custom> CUSTOM = new ArrayList<>();
   private static boolean loaded;
   /** Edit mode is on (stays on while the menu is rebuilt by an add / reset). */
   private static boolean editing;

   /** Opens the escape menu in edit mode (from Design › Pause menu). */
   public static void startEditing(Minecraft client) {
      if (client.level == null) {
         return;
      }

      editing = true;
      client.setScreen(new PauseScreen(true));
   }

   private PauseEditor() {
   }

   /** You are dragging buttons right now. */
   public static boolean isEditing() {
      return editing;
   }

   /** The editor owns the button positions (edit mode is on, or you have moved buttons): other mods leave them alone. */
   public static boolean hasLayout() {
      load();
      return editing || !MOVES.isEmpty();
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("pause_layout.json");
   }

   private static synchronized void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
            if (o.has("moves")) {
               for (var e : o.getAsJsonObject("moves").entrySet()) {
                  JsonArray a = e.getValue().getAsJsonArray();
                  MOVES.put(e.getKey(), new int[]{a.get(0).getAsInt(), a.get(1).getAsInt()});
               }
            }

            if (o.has("custom")) {
               // Version 1 stored 1/1000 of the screen; those become pixels (for a 427 x 240 gui, the common size).
               boolean old = !o.has("v") || o.get("v").getAsInt() < 2;
               for (var e : o.getAsJsonArray("custom")) {
                  JsonObject c = e.getAsJsonObject();
                  int fx = c.get("fx").getAsInt();
                  int fy = c.get("fy").getAsInt();
                  if (old) {
                     fx = fx * 427 / 1000 - 427 / 2;
                     fy = fy * 240 / 1000;
                  }

                  CUSTOM.add(new Custom(c.get("id").getAsString(), c.get("label").getAsString(), c.get("kind").getAsString(), c.get("target").getAsString(),
                     fx, fy, c.has("w") ? c.get("w").getAsInt() : 98));
               }
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read the pause menu layout: {}", e.toString());
      }
   }

   private static synchronized void save() {
      JsonObject o = new JsonObject();
      JsonObject moves = new JsonObject();
      for (var e : MOVES.entrySet()) {
         JsonArray a = new JsonArray();
         a.add(e.getValue()[0]);
         a.add(e.getValue()[1]);
         moves.add(e.getKey(), a);
      }

      o.addProperty("v", 2);
      o.add("moves", moves);
      JsonArray custom = new JsonArray();
      for (Custom c : CUSTOM) {
         JsonObject j = new JsonObject();
         j.addProperty("id", c.id());
         j.addProperty("label", c.label());
         j.addProperty("kind", c.kind());
         j.addProperty("target", c.target());
         j.addProperty("fx", c.fx());
         j.addProperty("fy", c.fy());
         j.addProperty("w", c.w());
         custom.add(j);
      }

      o.add("custom", custom);
      try {
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), GSON.toJson(o), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save the pause menu layout: {}", e.toString());
      }
   }

   /** What a button is called in the layout file: its translation key, else its text. */
   private static String key(AbstractWidget b) {
      return b.getMessage().getContents() instanceof TranslatableContents t ? t.getKey() : b.getMessage().getString();
   }

   // --- the pause menu -------------------------------------------------------------------------------------------------

   /** Called after the pause menu was laid out: puts your buttons and moves in, and adds the edit tools. */
   public static void init(Minecraft client, PauseScreen screen) {
      load();
      // "Disconnect on top" first, so the positions you move are measured from the swapped menu.
      com.astra.LeaveConfirm.swapNow(screen);
      Map<AbstractWidget, int[]> home = new java.util.IdentityHashMap<>();
      for (AbstractWidget b : new ArrayList<>(Screens.getButtons(screen))) {
         // The first position a button ever had is remembered, so running this twice on the same button
         // (the screen is set up again) never adds the move a second time.
         int[] origin = ORIGIN.computeIfAbsent(b, w -> new int[]{w.getX(), w.getY()});
         home.put(b, origin);
         int[] mv = MOVES.get(key(b));
         b.setX(origin[0] + (mv == null ? 0 : mv[0]));
         b.setY(origin[1] + (mv == null ? 0 : mv[1]));
      }

      Map<AbstractWidget, Custom> mine = new java.util.IdentityHashMap<>();
      for (Custom c : CUSTOM) {
         Button button = Button.builder(Component.literal(c.label()), b -> press(client, screen, c))
            .bounds(Math.max(0, Math.min(screen.width - c.w(), screen.width / 2 + c.fx())), Math.max(0, Math.min(screen.height - 20, c.fy())), c.w(), 20)
            .tooltip(Tooltip.create(Component.literal("Your own button (Edit menu: drag it, right-click to remove)")))
            .build();
         Screens.getButtons(screen).add(button);
         mine.put(button, c);
         if (c.kind().equals("toggle")) {
            refreshToggle(button, c);
         }
      }

      ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> clicked(client, screen, home, mine, click.x(), click.y(), click.button()));
      // The drag is followed by the mouse events themselves (not by asking the window every frame).
      ScreenMouseEvents.allowMouseDrag(screen).register((s, click, dx, dy) -> {
         if (editing && DRAG.target != null) {
            moveTo(screen, click.x(), click.y());
            return false;
         }

         return true;
      });
      ScreenMouseEvents.allowMouseRelease(screen).register((s, click) -> {
         if (editing && DRAG.target != null) {
            AbstractWidget t = DRAG.target;
            DRAG.target = null;
            moveTo(screen, click.x(), click.y(), t);
            finishMove(screen, t, home, mine);
            return false;
         }

         return true;
      });
      ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> render(client, screen, ctx, mx, my, home, mine));
   }

   /** The drag in progress. */
   private static final class State {
      AbstractWidget target;
      int grabX;
      int grabY;
      int startX;
      int startY;
   }

   // The edit tools sit at the left edge, in the middle (the top and the bottom belong to Astra's info bar and the hotbar).
   private static final int TOOL_W = 54;

   private static int toolY(Screen s, int i) {
      return s.height / 2 - 26 + i * 20;
   }

   /** The "Edit menu" button (shown when not editing). */
   private static boolean inEdit(Screen s, double x, double y) {
      return false && x >= 4 && x < 4 + TOOL_W && y >= toolY(s, 0) && y < toolY(s, 0) + 16;
   }

   /** 0 = + Add, 1 = Reset, 2 = Done */
   private static int barHit(Screen s, double x, double y) {
      for (int i = 0; i < 3; i++) {
         if (x >= 4 && x < 4 + TOOL_W && y >= toolY(s, i) && y < toolY(s, i) + 16) {
            return i;
         }
      }

      return -1;
   }

   private static boolean clicked(Minecraft client, PauseScreen screen, Map<AbstractWidget, int[]> home, Map<AbstractWidget, Custom> mine, double x, double y, int button) {
      if (!editing) {
         if (button == 0 && inEdit(screen, x, y)) {
            editing = true;
            return false;
         }

         return true;
      }

      int bar = barHit(screen, x, y);
      if (bar == 0) {
         client.setScreen(new PauseAddScreen(screen));
      } else if (bar == 1) {
         MOVES.clear();
         CUSTOM.clear();
         save();
         client.setScreen(new PauseScreen(true));
      } else if (bar == 2) {
         editing = false;
      }

      if (bar >= 0) {
         return false;
      }

      // a right click on a button of your own removes it
      for (var e : mine.entrySet()) {
         if (button == 1 && e.getKey().isMouseOver(x, y)) {
            CUSTOM.remove(e.getValue());
            save();
            client.setScreen(new PauseScreen(true));
            return false;
         }
      }

      // a left click on a button starts moving it (the drag itself is followed in render)
      List<AbstractWidget> topFirst = new ArrayList<>(Screens.getButtons(screen));
      java.util.Collections.reverse(topFirst);
      for (AbstractWidget b : topFirst) {
         if (button == 0 && b.visible && b.isMouseOver(x, y)) {
            DRAG.target = b;
            DRAG.grabX = (int)x - b.getX();
            DRAG.grabY = (int)y - b.getY();
            DRAG.startX = b.getX();
            DRAG.startY = b.getY();
            return false;
         }
      }

      return false;
   }

   private static final State DRAG = new State();

   private static void moveTo(PauseScreen screen, double x, double y) {
      moveTo(screen, x, y, DRAG.target);
   }

   /** The button follows the mouse (kept inside the screen). */
   private static void moveTo(PauseScreen screen, double x, double y, AbstractWidget t) {
      t.setX(Math.max(0, Math.min(screen.width - t.getWidth(), (int)x - DRAG.grabX)));
      t.setY(Math.max(0, Math.min(screen.height - t.getHeight(), (int)y - DRAG.grabY)));
   }
   private static final Map<AbstractWidget, int[]> ORIGIN = new java.util.WeakHashMap<>();

   private static void render(Minecraft client, PauseScreen screen, GuiGraphics ctx, int mx, int my, Map<AbstractWidget, int[]> home, Map<AbstractWidget, Custom> mine) {
      var font = client.font;
      if (!editing) {
         // no "Edit" button in the escape menu any more: Design › Pause menu › Edit layout starts it
         return;
      }


      if (com.astra.gui.lab.Lab.on() && !com.astra.gui.lab.Lab.drawing()) {
         renderLab(screen, ctx, mx, my, mine);
         return;
      }

      // everything draggable gets a frame; the one you hold is lit
      for (AbstractWidget b : Screens.getButtons(screen)) {
         if (b.visible) {
            boolean own = mine.containsKey(b);
            MenuShell.line(ctx, b.getX() - 1, b.getY() - 1, b.getWidth() + 2, b.getHeight() + 2, b == DRAG.target ? 0xFFFFFFFF : own ? 0xFF7CE38B : 0xA0FFD25C);
         }
      }

      String[] names = {"+ Add", "Reset", "Done"};
      for (int i = 0; i < 3; i++) {
         boolean hover = barHit(screen, mx, my) == i;
         int ty = toolY(screen, i);
         MenuShell.rnd(ctx, 4, ty, TOOL_W, 16, hover ? 0xE0303040 : i == 2 ? 0xC0245A3A : 0xC0202028);
         MenuShell.line(ctx, 4, ty, TOOL_W, 16, 0x70FFFFFF);
         ctx.drawCenteredString(font, names[i], 4 + TOOL_W / 2, ty + 4, 0xFFFFFFFF);
      }

      int hy = toolY(screen, 3) + 4;
      for (String line : new String[]{"Drag = move", "Right-click =", "remove yours"}) {
         ctx.drawString(font, line, 6, hy, 0xFFFFE9A8, true);
         hy += 10;
      }
   }

   /** Glass / Graphite: rounded frames around the buttons and a small tool window on the left. */
   private static void renderLab(PauseScreen screen, GuiGraphics ctx, int mx, int my, Map<AbstractWidget, Custom> mine) {
      LabUi.frame();
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      com.astra.gui.lab.Lab.begin(ctx);
      for (AbstractWidget b : Screens.getButtons(screen)) {
         if (b.visible) {
            boolean own = mine.containsKey(b);
            int c = b == DRAG.target ? 0xFFFFFFFF : own ? 0xFF7CE38B : 0xC0FFD25C;
            float r = (b.getHeight() + 4) / 2.0F;
            com.astra.gui.lab.Lab.border(b.getX() - 2, b.getY() - 2, b.getWidth() + 4, b.getHeight() + 4, Math.min(r, 8.0F), 1.5F, c, com.astra.gui.lab.Lab.fade(c, 0.6F));
         }
      }

      float wy = toolY(screen, 0) - 6.0F;
      float wh = toolY(screen, 3) + 36.0F - wy;
      float r = Math.min(d.panelRadius * 0.5F, 10.0F);
      com.astra.gui.lab.Lab.shadow(1.0F, wy, TOOL_W + 6.0F, wh, r, 10.0F, d.shadow, d.seeThrough);
      com.astra.gui.lab.Lab.rect(1.0F, wy, TOOL_W + 6.0F, wh, r, d.window, d.windowLow);
      com.astra.gui.lab.Lab.border(1.0F, wy, TOOL_W + 6.0F, wh, r, 1.0F, d.windowLine, d.windowLineLow);
      String[] names = {"Add", "Reset", "Done"};
      com.astra.gui.lab.Icon[] icons = {com.astra.gui.lab.Icon.PLUS, com.astra.gui.lab.Icon.REFRESH, com.astra.gui.lab.Icon.CHECK};
      for (int i = 0; i < 3; i++) {
         int ty = toolY(screen, i);
         boolean hover = barHit(screen, mx, my) == i;
         float hv = com.astra.gui.lab.Lab.anim("pauseedit:" + i, hover ? 1.0F : 0.0F, 14.0F);
         if (i == 2) {
            com.astra.gui.lab.Lab.rect(4.0F, ty, TOOL_W, 16.0F, 8.0F, com.astra.gui.lab.Lab.mix(d.accent, 0xFFFFFFFF, 0.15F * hv), com.astra.gui.lab.Lab.mix(d.accent, 0xFF000000, 0.1F));
         } else {
            com.astra.gui.lab.Lab.rect(4.0F, ty, TOOL_W, 16.0F, 8.0F, com.astra.gui.lab.Lab.mix(d.control, d.cardHover, hv));
            com.astra.gui.lab.Lab.border(4.0F, ty, TOOL_W, 16.0F, 8.0F, 1.0F, d.controlLine, d.controlLine);
         }

         int fg = i == 2 ? d.knobOn : d.text;
         float tw = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.SEMIBOLD, 7.0F, names[i]) + 10.0F;
         float tx = 4.0F + (TOOL_W - tw) / 2.0F;
         com.astra.gui.lab.Lab.icon(icons[i], tx + 3.5F, ty + 8.0F, 7.0F, d.iconStroke, fg);
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 7.0F, names[i], tx + 10.0F, ty + 8.0F, fg);
      }

      float hy = toolY(screen, 3) + 6.0F;
      for (String line : new String[]{"Drag = move", "Right-click =", "remove yours"}) {
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 6.2F, line, 7.0F, hy, d.muted);
         hy += 9.0F;
      }

      com.astra.gui.lab.Lab.end();
   }

   /** A drag ended: remember where the button is now. */
   private static void finishMove(PauseScreen screen, AbstractWidget b, Map<AbstractWidget, int[]> home, Map<AbstractWidget, Custom> mine) {
      Custom c = mine.get(b);
      if (c != null) {
         // replace it in place (and in this screen's map), so the next drag of the same button finds it again
         Custom moved = new Custom(c.id(), c.label(), c.kind(), c.target(), b.getX() - screen.width / 2, b.getY(), c.w());
         int at = CUSTOM.indexOf(c);
         if (at >= 0) {
            CUSTOM.set(at, moved);
         } else {
            CUSTOM.add(moved);
         }

         mine.put(b, moved);
      } else {
         int[] h = home.get(b);
         if (h != null) {
            MOVES.put(key(b), new int[]{b.getX() - h[0], b.getY() - h[1]});
         }
      }

      save();
   }

   // --- what your buttons do -------------------------------------------------------------------------------------------

   private static void press(Minecraft client, PauseScreen screen, Custom c) {
      switch (c.kind()) {
         case "settings" -> {
            AstraScreen menu = new AstraScreen(screen);
            client.setScreen(menu);
            menu.showModuleForTest(c.target());
         }
         case "toggle" -> {
            MenuShell.modules().stream().filter(m -> m.name().equals(c.target()) && m.set() != null).findFirst().ifPresent(m -> {
               m.set().accept(!m.on().getAsBoolean());
               com.astra.Effects.save();
            });
            for (AbstractWidget b : Screens.getButtons(screen)) {
               if (b instanceof Button && b.getMessage().getString().startsWith(c.label())) {
                  refreshToggle(b, c);
               }
            }
         }
         case "hud" -> client.setScreen(new HudEditorScreen(screen));
         default -> client.setScreen(new AstraScreen(screen));
      }
   }

   private static void refreshToggle(AbstractWidget b, Custom c) {
      boolean on = MenuShell.modules().stream().filter(m -> m.name().equals(c.target()) && m.on() != null).findFirst().map(m -> m.on().getAsBoolean()).orElse(false);
      b.setMessage(Component.literal(c.label() + ": " + (on ? "On" : "Off")));
   }

   /** Adds a button of your own in the middle, then the menu opens again in edit mode so you can put it where you want. */
   static void add(Minecraft client, String label, String kind, String target) {
      load();
      // The same button twice would sit on top of itself and look like a duplicate.
      for (Custom c : CUSTOM) {
         if (c.kind().equals(kind) && c.target().equals(target)) {
            editing = true;
            client.setScreen(new PauseScreen(true));
            return;
         }
      }

      String id = Long.toString(System.nanoTime(), 36);
      int h = Math.max(1, client.screen == null ? 240 : client.screen.height);
      // every new button starts one row higher so they never pile up on one spot
      int fy = h * 78 / 100 - CUSTOM.size() * 24;
      CUSTOM.add(new Custom(id, label, kind, target, -49, Math.max(40, fy), 98));
      save();
      editing = true;
      client.setScreen(new PauseScreen(true));
   }

   // --- game test ---------------------------------------------------------------------------------------------------

   public static void editForTest(boolean on) {
      editing = on;
   }

   public static void addForTest(String label, String kind, String target) {
      add(Minecraft.getInstance(), label, kind, target);
   }

   public static List<String> customLabelsForTest() {
      load();
      List<String> out = new ArrayList<>();
      for (Custom c : CUSTOM) {
         out.add(c.label());
      }

      return out;
   }

   /** Moves a button by the key / text it has in the layout, as a drag would. */
   public static boolean moveForTest(Screen screen, String key, int dx, int dy) {
      for (AbstractWidget b : Screens.getButtons(screen)) {
         if (key(b).equals(key) || b.getMessage().getString().equals(key)) {
            b.setX(b.getX() + dx);
            b.setY(b.getY() + dy);
            int[] cur = MOVES.getOrDefault(key(b), new int[]{0, 0});
            MOVES.put(key(b), new int[]{cur[0] + dx, cur[1] + dy});
            save();
            return true;
         }
      }

      return false;
   }

   /** Presses the custom button with this label (what a click on it does). */
   public static boolean pressForTest(Minecraft client, PauseScreen screen, String label) {
      load();
      for (Custom c : CUSTOM) {
         if (c.label().equals(label)) {
            press(client, screen, c);
            return true;
         }
      }

      return false;
   }

   public static void resetForTest() {
      load();
      MOVES.clear();
      CUSTOM.clear();
      save();
      editing = false;
   }
}
