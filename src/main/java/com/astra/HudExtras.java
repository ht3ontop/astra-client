package com.astra;

import com.astra.compat.Game;
import com.astra.compat.Gui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class HudExtras {
   private static final EquipmentSlot[] ARMOUR = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

   private HudExtras() {
   }

   /** This frame the totem counters were already drawn under the chat (renderUnderChat). */
   private static boolean underChatDone;

   /**
    * Just before the chat: the totem counter and the pop list, then a new layer - so chat messages, titles and the
    * action bar are drawn over them instead of mixing with them.
    */
   private static GuiGraphics underChatCtx;

   public static void renderUnderChat(GuiGraphics ctx) {
      Minecraft mc = Minecraft.getInstance();
      if (underChatDone && underChatCtx == ctx) {
         // Called a second time in the same frame (a screen like the inventory draws the HUD layer again): drawing the
         // totems and the Armor HUD twice made them flicker in two sizes and look doubled.
         return;
      }

      underChatCtx = ctx;
      HudLayout.SEEN.clear();
      underChatDone = true;
      if (mc.player != null && !mc.options.hideGui) {
         totemsAndPops(ctx, mc);
         armorLayer(ctx, mc);
      }

      ctx.nextStratum();
   }

   /** Armor HUD on the lowest layer too (see renderUnderChat). */
   private static void armorLayer(GuiGraphics ctx, Minecraft mc) {
      // The inventory (and other container screens) already show your armour; the HUD copy under the screen flickered and looked doubled there.
      if (Effects.armorHud && !(mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen)) {
         // Every style draws inside a pose that armorAt scales (Armor HUD size).
         Gui.push(ctx);
         try {
            armor(ctx, mc);
         } finally {
            Gui.pop(ctx);
         }

         HudLayout.done(ctx);
      }
   }

   private static void totemsAndPops(GuiGraphics ctx, Minecraft mc) {
      if (Effects.totemHud) {
         totems(ctx, mc);
         HudLayout.done(ctx);
      }

      if (Effects.popCounter && Effects.popHud) {
         popList(ctx, mc);
         HudLayout.done(ctx);
      }

      if (Effects.popCounter && Effects.popPanel) {
         popPanel(ctx, mc);
         HudLayout.done(ctx);
      }
   }

   public static void render(GuiGraphics ctx, float tickDelta) {
      Minecraft mc = Minecraft.getInstance();
      boolean early = underChatDone;
      underChatDone = false;
      if (!early) {
         HudLayout.SEEN.clear();
      }
      BackgroundReload.render(ctx);
      CrosshairAddons.render(ctx);
      if (mc.player != null && !mc.options.hideGui) {
         PvpFx.renderHud(ctx);
      }
      com.astra.shield.ShieldFixes.renderHud(ctx);
      HudLayout.done(ctx);
      HudMods.render(ctx, Minecraft.getInstance());
      HudLayout.done(ctx);
      if (mc.player != null && !mc.options.hideGui) {
         if (Effects.fpsDisplay) {
            fps(ctx, mc);
            HudLayout.done(ctx);
         }

         if (!early) {
            totemsAndPops(ctx, mc);
         }

         eatWarning(ctx, mc);
         if (Effects.frameMonitor) {
            FrameMonitor.frame(mc);
            FrameMonitor.render(ctx, mc);
            HudLayout.done(ctx);
         }

         if (Effects.directionHud && (mc.screen == null || mc.screen instanceof com.astra.gui.HudEditorScreen)) {
            DirectionHud.render(ctx, mc, tickDelta);
            HudLayout.done(ctx);
         }

         if (Effects.itemCounter && (mc.screen == null || mc.screen instanceof com.astra.gui.HudEditorScreen)) {
            ItemCounter.render(ctx, mc);
            HudLayout.done(ctx);
         }

         InvSee.renderHud(ctx, mc);
         HudLayout.done(ctx);
         SprintDisplay.render(ctx, mc);
         HudLayout.done(ctx);

         Modules.renderHud(ctx);
         HudLayout.done(ctx);
         ScreenshotTool.render(ctx);

         MaceGuard.render(ctx);
         StunSlamStreak.renderHud(ctx);
         HudLayout.done(ctx);
         Waypoints.renderHud(ctx, tickDelta);
         WatchTogether.renderHud(ctx);
         if (!early) {
            armorLayer(ctx, mc);
         }

         if (Effects.durabilityWarning) {
            durability(ctx, mc.player);
         }

         if (Effects.spearCharge) {
            lunge(ctx, mc.player, tickDelta);
         }
      }
   }

   /** ht3ontop: "EAT!" under the crosshair while you are below 4 hearts (8 health), pulsing red. */
   private static void eatWarning(GuiGraphics ctx, Minecraft mc) {
      if (!Effects.ht3ontop || mc.player.isCreative() || mc.player.isSpectator() || mc.player.isDeadOrDying() || mc.player.getHealth() >= 8.0F || mc.screen != null) {
         return;
      }

      float pulse = 0.85F + 0.15F * (float)Math.sin(System.currentTimeMillis() / 160.0);
      int g = (int)(70 * pulse);
      int color = 0xFF000000 | (int)(255 * pulse) << 16 | g << 8 | g;
      String text = "EAT!";
      int w = mc.font.width(text);
      ctx.drawString(mc.font, text, (ctx.guiWidth() - w) / 2, ctx.guiHeight() / 2 + 14, color, true);
   }

   private static void fps(GuiGraphics ctx, Minecraft mc) {
      String text = mc.getFps() + " FPS";
      int w = mc.font.width(text) + 8;
      int h = 13;
      boolean right = Effects.fpsCorner % 2 == 1;
      boolean bottom = Effects.fpsCorner >= 2;
      int x = right ? ctx.guiWidth() - w - 4 : 4;
      // Bottom corners sit above the chat line / beside the hotbar area.
      int y = bottom ? ctx.guiHeight() - h - 4 : 4;
      // Only the open F3 screen: showDebugScreen() is also true with just hitboxes (F3+B) on.
      if (!right && !bottom && mc.debugEntries.isOverlayVisible() && !HudLayout.moved("fps")) {
         return; // the F3 screen is open there
      }

      int[] at = HudLayout.place("fps", ctx, w, h, x, y);
      x = at[0];
      y = at[1];
      if (Effects.fpsBackground) {
         ctx.fill(x, y, x + w, y + h, 0x60000000);
      }

      ctx.drawString(mc.font, text, x + 4, y + 3, 0xFF000000 | Effects.fpsColor, true);
   }

   /**
    * A totem: the real one, or what a server makes of another item - one that saves you from dying (the
    * death_protection component) or that wears the totem's model (item_model), e.g. a renamed paper with a totem picture.
    */
   public static boolean isTotem(ItemStack s) {
      if (s.isEmpty()) {
         return false;
      }

      if (s.is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING) || s.has(net.minecraft.core.component.DataComponents.DEATH_PROTECTION)) {
         return true;
      }

      net.minecraft.resources.Identifier model = s.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
      return model != null && "totem_of_undying".equals(model.getPath()) && "minecraft".equals(model.getNamespace());
   }

   /** How many totems you carry (hotbar, inventory and offhand). */
   public static int totemCount(Player p) {
      int n = 0;
      net.minecraft.world.entity.player.Inventory inv = p.getInventory();
      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack s = inv.getItem(i);
         if (isTotem(s)) {
            n += s.getCount();
         }
      }

      return n;
   }

   /** Red with none left, orange, yellow, then green from 4 on. */
   public static int totemColour(int n) {
      // Same steps as the TotemCounter mod: red 0-2, orange 3-4, yellow 5-6, dark green 7-8, green 9+.
      return n <= 2 ? 0xFFFF5555 : n <= 4 ? 0xFFFFAA00 : n <= 6 ? 0xFFFFFF55 : n <= 8 ? 0xFF00AA00 : 0xFF55FF55;
   }

   /** Totem pop counter as a HUD list: totem, name and pops of everyone who popped, most pops first. */
   private static void popList(GuiGraphics ctx, Minecraft mc) {
      java.util.List<java.util.Map.Entry<java.util.UUID, Integer>> rows = new java.util.ArrayList<>(CombatTracker.allPops().entrySet());
      rows.removeIf(e -> e.getValue() <= 0);
      boolean editing = mc.screen instanceof com.astra.gui.HudEditorScreen;
      if (rows.isEmpty() && !editing) {
         return;
      }

      rows.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
      if (rows.size() > 10) {
         rows = rows.subList(0, 10);
      }

      java.util.List<String> names = new java.util.ArrayList<>();
      int w = 40;
      for (var e : rows) {
         String n = popName(mc, e.getKey());
         names.add(n);
         w = Math.max(w, 13 + mc.font.width(n) + 4 + mc.font.width(String.valueOf(e.getValue())));
      }

      if (rows.isEmpty()) {
         names.add("Player");
         w = 13 + mc.font.width("Player 3") ;
      }

      int lines = Math.max(1, rows.size());
      int[] at = HudLayout.place("pop_list", ctx, w, lines * 11, 4, 40);
      ItemStack totem = new ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING);
      for (int i = 0; i < lines; i++) {
         int y = at[1] + i * 11;
         int pops = rows.isEmpty() ? 3 : rows.get(i).getValue();
         Gui.push(ctx);
         Gui.translate(ctx, at[0], y);
         Gui.scale(ctx, 0.625F, 0.625F);
         ctx.renderItem(totem, 0, 0);
         Gui.pop(ctx);
         String n = names.get(i);
         ctx.drawString(mc.font, n, at[0] + 13, y + 1, 0xFFFFFFFF, true);
         ctx.drawString(mc.font, String.valueOf(pops), at[0] + 13 + mc.font.width(n) + 4, y + 1, Effects.popColorFor(pops) | 0xFF000000, true);
      }
   }

   /** The item drawn for the Totem Pop Counter icon (Effects.POP_ICONS), or null (None, Heart). */
   private static ItemStack popIconItem(int icon) {
      net.minecraft.world.item.Item item = switch (icon) {
         case 1 -> net.minecraft.world.item.Items.TOTEM_OF_UNDYING;
         case 2 -> net.minecraft.world.item.Items.GOLDEN_APPLE;
         case 3 -> net.minecraft.world.item.Items.END_CRYSTAL;
         case 4 -> net.minecraft.world.item.Items.DIAMOND_SWORD;
         case 5 -> net.minecraft.world.item.Items.NETHER_STAR;
         case 6 -> net.minecraft.world.item.Items.FIRE_CHARGE;
         case 7 -> net.minecraft.world.item.Items.SKELETON_SKULL;
         default -> null;
      };
      return item == null ? null : new ItemStack(item);
   }

   private static final net.minecraft.resources.Identifier POP_HEART = net.minecraft.resources.Identifier.withDefaultNamespace("hud/heart/full");

   /**
    * Totem Pop Counter HUD panel: a rounded panel with the icon and a big number in the pop colour. Shows the pops of
    * the player you hit last (or your own); move and size it in the HUD editor.
    */
   private static void popPanel(GuiGraphics ctx, Minecraft mc) {
      boolean editing = mc.screen instanceof com.astra.gui.HudEditorScreen;
      int pops;
      if (Effects.popPanelWho == 1) {
         pops = CombatTracker.pops(mc.player.getUUID());
      } else {
         java.util.UUID target = CombatTracker.lastTarget();
         if (target == null && !editing) {
            return; // nobody fought lately: nothing shown (the HUD editor still shows it so it can be moved)
         }

         pops = CombatTracker.pops(target);
      }

      if (editing && pops == 0) {
         pops = 3;
      }

      int icon = Math.floorMod(Effects.popIcon, Effects.POP_ICONS.length);
      boolean hasIcon = icon != 0;
      String n = String.valueOf(pops);
      int numW = mc.font.width(n) * 2;
      int h = 28;
      int w = 8 + (hasIcon ? 22 : 0) + numW + 8;
      int[] at = HudLayout.place("pop_panel", ctx, w, h, 4, 64);
      int x = at[0];
      int y = at[1];
      switch (Effects.popPanelStyle) {
         case 0 -> {
            // Glass: see-through with a light edge.
            com.astra.gui.AstraScreen.round(ctx, x, y, w, h, 0x70101018);
            com.astra.gui.AstraScreen.outline(ctx, x, y, w, h, 0x40FFFFFF);
         }
         case 1 -> com.astra.gui.AstraScreen.round(ctx, x, y, w, h, 0xE0101014);
         default -> {
         }
      }

      int tx = x + 8;
      if (hasIcon) {
         ItemStack stack = popIconItem(icon);
         if (stack != null) {
            ctx.renderItem(stack, x + 7, y + 6);
         } else if (icon == 8) {
            ctx.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, POP_HEART, x + 9, y + 8, 12, 12);
         }

         tx += 22;
      }

      Gui.push(ctx);
      Gui.translate(ctx, tx, y + 7);
      Gui.scale(ctx, 2.0F, 2.0F);
      ctx.drawString(mc.font, n, 0, 0, Effects.popColorFor(pops) | 0xFF000000, true);
      Gui.pop(ctx);
   }

   private static String popName(Minecraft mc, java.util.UUID id) {
      var conn = mc.getConnection();
      var info = conn == null ? null : conn.getPlayerInfo(id);
      if (info != null) {
         return info.getProfile().name();
      }

      Player p = mc.level == null ? null : mc.level.getPlayerByUUID(id);
      return p != null ? p.getGameProfile().name() : "?";
   }

   private static void totems(GuiGraphics ctx, Minecraft mc) {
      int n = totemCount(mc.player);
      if (n == 0 && !(mc.screen instanceof com.astra.gui.HudEditorScreen)) {
         return; // no totems: nothing shown (the HUD editor still shows it so it can be moved)
      }

      int pops = Effects.totemHudOwnPops ? CombatTracker.pops(mc.player.getUUID()) : 0;
      String count = String.valueOf(n);
      int sw = ctx.guiWidth();
      int sh = ctx.guiHeight();
      boolean compact = Effects.totemHudPos == 0;
      int num = Effects.totemHudNumber;
      // Compact (Hearts): the totem with its number inside, above or under it. Else the number beside it.
      int w = compact ? 16 : 20 + mc.font.width(count);
      int h = compact && num != 0 ? 26 : 16;
      int x;
      int y;
      switch (Effects.totemHudPos) {
         case 0 -> {
            // Between the hearts and the hunger bar.
            x = sw / 2 - 8;
            // Over the middle of the hotbar like the TotemCounter mod, a bit higher while an XP level shows.
            y = sh - 47 - (mc.player.experienceLevel > 0 ? 6 : 0) - (num == 1 ? 10 : 0);
         }
         case 2 -> {
            x = 4;
            y = 4 + (Effects.fpsDisplay && Effects.fpsCorner == 0 ? 16 : 0);
         }
         case 3 -> {
            x = sw - w - 4;
            y = 4 + (Effects.fpsDisplay && Effects.fpsCorner == 1 ? 16 : 0);
         }
         case 4 -> {
            x = 4;
            y = sh - 22;
         }
         default -> {
            // Left of the hotbar, past the offhand slot.
            x = sw / 2 - 91 - 30 - w;
            y = sh - 19;
         }
      }

      x += Effects.totemHudX;
      y += Effects.totemHudY;
      // Next to the hotbar it grows and moves with Precise GUI Scale's hotbar size.
      float f = PreciseScale.hotbar(mc);
      boolean scaled = !HudLayout.moved("totems") && Effects.totemHudPos <= 1 && Math.abs(f - 1.0F) > 0.001F;
      if (scaled) {
         HudLayout.seen("totems", Math.round(sw / 2.0F + (x - sw / 2.0F) * f), Math.round(sh + (y - sh) * f), Math.round(w * f), Math.round(h * f));
         Gui.push(ctx);
         Gui.translate(ctx, sw / 2.0F, sh);
         Gui.scale(ctx, f, f);
         Gui.translate(ctx, -sw / 2.0F, -sh);
      } else {
         int[] at = HudLayout.place("totems", ctx, w, h, x, y);
         x = at[0];
         y = at[1];
      }

      ItemStack totem = new ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING);
      int cw = mc.font.width(count);
      String p = "×" + pops;
      if (compact) {
         int iy = num == 1 ? y + 10 : y;
         ctx.renderItem(totem, x, iy);
         switch (num) {
            case 1 -> ctx.drawString(mc.font, count, x + 8 - cw / 2, y, totemColour(n), true);
            case 2 -> ctx.drawString(mc.font, count, x + 8 - cw / 2, y + 18, totemColour(n), true);
            // Inside: normal-size number centred over the lower half of the totem (like the TotemCounter mod).
            default -> ctx.drawString(mc.font, count, x + 8 - cw / 2 + 1, iy + 8, totemColour(n), true);
         }

         if (pops > 0) {
            ctx.drawString(mc.font, p, x + 8 - mc.font.width(p) / 2, y - 10, 0xFF000000 | Effects.popColorFor(pops), true);
         }
      } else {
         ctx.renderItem(totem, x, y);
         ctx.drawString(mc.font, count, x + 18, y + 5, totemColour(n), true);
         if (pops > 0) {
            ctx.drawString(mc.font, p, x + 18, y - 5, 0xFF000000 | Effects.popColorFor(pops), true);
         }
      }

      if (scaled) {
         Gui.pop(ctx);
      }
   }

   /** Armor HUD size (Effects.armorHudScale) applied to a length. */
   private static int sized(int v) {
      return Math.round(v * (float)Effects.armorHudScale);
   }

   /**
    * Places the Armor HUD (its scaled size counts for moving it in the HUD editor) and scales the pose
    * so the caller draws at the returned spot in normal (unscaled) units.
    */
   private static int[] armorAt(GuiGraphics ctx, int w, int h, int x, int y) {
      float k = (float)Effects.armorHudScale;
      int[] at = HudLayout.place("armor", ctx, sized(w), sized(h), x, y);
      Gui.translate(ctx, at[0], at[1]);
      Gui.scale(ctx, k, k);
      return new int[]{0, 0};
   }

   /** Armor HUD: worn armour (and held items) with durability as %, number or a bar. */
   private static void armor(GuiGraphics ctx, Minecraft mc) {
      Player p = mc.player;
      java.util.List<ItemStack> items = new java.util.ArrayList<>();
      for (EquipmentSlot slot : ARMOUR) {
         ItemStack s = p.getItemBySlot(slot);
         if (!s.isEmpty()) {
            items.add(s);
         }
      }

      if (Effects.armorHudHands) {
         for (ItemStack s : new ItemStack[]{p.getMainHandItem(), p.getOffhandItem()}) {
            if (!s.isEmpty()) {
               items.add(s);
            }
         }
      }

      if (items.isEmpty()) {
         return;
      }

      var font = mc.font;
      boolean vertical = Effects.armorHudVertical;
      if (Effects.armorHudMode == 3) {
         bars(ctx, items, vertical);
         return;
      }

      if (Effects.armorHudMode == 4) {
         hotbarStyle(ctx, mc, p);
         return;
      }

      if (Effects.armorHudMode == 5) {
         simpleStyle(ctx, mc, p);
         return;
      }

      int tw = Effects.armorHudMode == 2 ? 20 : font.width("100%");
      int w = vertical ? 18 + tw : items.size() * 20 - 2;
      int h = vertical ? items.size() * 17 - 1 : 28;
      int sw = ctx.guiWidth();
      int sh = ctx.guiHeight();
      int[] at = armorAt(ctx, w, h, vertical ? sw - sized(w) - 4 : sw / 2 + 96, vertical ? sh / 2 - sized(h) / 2 : sh - 50);
      for (int i = 0; i < items.size(); i++) {
         ItemStack s = items.get(i);
         int x = vertical ? at[0] : at[0] + i * 20;
         int y = vertical ? at[1] + i * 17 : at[1];
         ctx.renderItem(s, x, y);
         if (!vertical) {
            ctx.renderItemDecorations(font, s, x, y);
         }

         String text;
         int col = 0xFFFFFFFF;
         if (s.isDamageableItem()) {
            int left = s.getMaxDamage() - s.getDamageValue();
            float f = left / (float)Math.max(1, s.getMaxDamage());
            col = f > 0.5F ? 0xFF55FF7A : f > 0.2F ? 0xFFFFE04A : 0xFFFF5555;
            text = Effects.armorHudMode == 1 ? String.valueOf(left) : Math.round(f * 100.0F) + "%";
            if (Effects.armorHudMode == 2) {
               int bx = vertical ? x + 18 : x;
               int by = vertical ? y + 7 : y + 18;
               int bw = vertical ? 20 : 16;
               ctx.fill(bx, by, bx + bw, by + 2, 0xFF202020);
               ctx.fill(bx, by, bx + Math.round(bw * f), by + 2, col);
               continue;
            }
         } else {
            text = s.getCount() > 1 ? String.valueOf(s.getCount()) : "";
         }

         if (vertical) {
            ctx.drawString(font, text, x + 18, y + 4, col, true);
         } else if (s.isDamageableItem()) {
            ctx.drawString(font, text, x + 8 - font.width(text) / 2, y + 18, col, true);
         }
      }
   }

   private static final net.minecraft.resources.Identifier HOTBAR = net.minecraft.resources.Identifier.withDefaultNamespace("hud/hotbar");

   /**
    * Armor HUD "Hotbar": your armour in a small vanilla hotbar strip left of the
    * hotbar, with the durability bars on the items and a blinking "!" over a piece that is almost broken.
    */
   private static void hotbarStyle(GuiGraphics ctx, Minecraft mc, Player p) {
      java.util.List<ItemStack> worn = new java.util.ArrayList<>();
      for (EquipmentSlot slot : ARMOUR) {
         worn.add(p.getItemBySlot(slot));
      }

      if (worn.stream().allMatch(ItemStack::isEmpty)) {
         return;
      }

      int w = 1 + worn.size() * 20 + 1;
      int sw = ctx.guiWidth();
      int sh = ctx.guiHeight();
      // Left of the hotbar, past the off-hand slot.
      int[] at = armorAt(ctx, w, 22, sw / 2 - 91 - 29 - 4 - sized(w), sh - sized(22));
      ctx.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, HOTBAR, 182, 22, 0, 0, at[0], at[1], w - 1, 22);
      ctx.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, HOTBAR, 182, 22, 181, 0, at[0] + w - 1, at[1], 1, 22);
      boolean blink = Util.getMillis() / 400L % 2L == 0L;
      for (int i = 0; i < worn.size(); i++) {
         ItemStack s = worn.get(i);
         if (s.isEmpty()) {
            continue;
         }

         int x = at[0] + 3 + i * 20;
         int y = at[1] + 3;
         ctx.renderItem(s, x, y);
         ctx.renderItemDecorations(mc.font, s, x, y);
         if (Effects.armorHudText < 2) {
            durText(ctx, mc, s, x + 8, y - 13, 0.75F, blink);
         } else if (s.isDamageableItem() && (s.getMaxDamage() - s.getDamageValue()) * 10 < s.getMaxDamage() && blink) {
            ctx.drawString(mc.font, "!", x + 6, y - 12, 0xFFFF5555, true);
         }
      }
   }

   /**
    * Armor HUD "Simple": your four armour pieces as item icons with
    * their durability bars in a row above the hunger bar, helmet first. Like there it moves up with the air bubbles and
    * while you ride, and down when there is no food bar (creative / spectator).
    */
   private static void simpleStyle(GuiGraphics ctx, Minecraft mc, Player p) {
      boolean any = false;
      for (EquipmentSlot slot : ARMOUR) {
         any |= !p.getItemBySlot(slot).isEmpty();
      }

      if (!any) {
         return;
      }

      int w = 3 * 15 + 16;
      int sw = ctx.guiWidth();
      int sh = ctx.guiHeight();
      int y = sh - 55;
      boolean survival = mc.gameMode == null || mc.gameMode.canHurtPlayer();
      if (!survival) {
         y += 16;
      } else {
         if (p.getAirSupply() < p.getMaxAirSupply() || p.isUnderWater()) {
            y -= 10;
         }

         if (p.getVehicle() instanceof net.minecraft.world.entity.LivingEntity) {
            y -= 10;
         }
      }

      // x = just right of the middle, over the hunger bar (the hunger bar starts 10 pixels right of the middle)
      int[] at = armorAt(ctx, w, 16, sw / 2 + 17, y);
      for (int i = 0; i < ARMOUR.length; i++) {
         ItemStack s = p.getItemBySlot(ARMOUR[i]);
         if (!s.isEmpty()) {
            int x = at[0] + i * 15;
            ctx.renderItem(s, x, at[1]);
            ctx.renderItemDecorations(mc.font, s, x, at[1]);
            if (Effects.armorHudText < 2) {
               durText(ctx, mc, s, x + 8, at[1] - 7, 0.5F, Util.getMillis() / 400L % 2L == 0L);
            }
         }
      }
   }

   /** Durability above an armour piece (Hotbar / Simple): percent or the number left, coloured, small, centred on cx. */
   private static void durText(GuiGraphics ctx, Minecraft mc, ItemStack s, int cx, int y, float scale, boolean blink) {
      if (!s.isDamageableItem()) {
         return;
      }

      int left = s.getMaxDamage() - s.getDamageValue();
      float f = left / (float)Math.max(1, s.getMaxDamage());
      int col = f > 0.5F ? 0xFF55FF7A : f > 0.2F ? 0xFFFFE04A : (f < 0.1F && !blink ? 0xFFFFFFFF : 0xFFFF5555);
      String text = Effects.armorHudText == 1 ? String.valueOf(left) : Math.round(f * 100.0F) + "%";
      Gui.push(ctx);
      Gui.translate(ctx, cx, y);
      Gui.scale(ctx, scale, scale);
      ctx.drawString(mc.font, text, -mc.font.width(text) / 2, 0, col, true);
      Gui.pop(ctx);
   }

   /** Armor HUD "Bars": just durability bars (grey frame, black inside, filled in your colour), no icons. */
   private static void bars(GuiGraphics ctx, java.util.List<ItemStack> items, boolean vertical) {
      java.util.List<ItemStack> worn = items.stream().filter(ItemStack::isDamageableItem).toList();
      if (worn.isEmpty()) {
         return;
      }

      int bw = 44;
      int bh = 7;
      int gap = 3;
      int w = vertical ? bw : worn.size() * (bw + gap) - gap;
      int h = vertical ? worn.size() * (bh + gap) - gap : bh;
      int sw = ctx.guiWidth();
      int sh = ctx.guiHeight();
      int[] at = armorAt(ctx, w, h, vertical ? sw - sized(w) - 4 : sw / 2 + 96, vertical ? sh / 2 - sized(h) / 2 : sh - 30);
      for (int i = 0; i < worn.size(); i++) {
         ItemStack s = worn.get(i);
         int x = vertical ? at[0] : at[0] + i * (bw + gap);
         int y = vertical ? at[1] + i * (bh + gap) : at[1];
         float f = (s.getMaxDamage() - s.getDamageValue()) / (float)Math.max(1, s.getMaxDamage());
         ctx.fill(x, y, x + bw, y + bh, 0xFF5A5A5A);
         ctx.fill(x + 1, y + 1, x + bw - 1, y + bh - 1, 0xFF000000);
         int fill = Math.round((bw - 2) * Math.max(0.0F, Math.min(1.0F, f)));
         if (fill > 0) {
            ctx.fill(x + 1, y + 1, x + 1 + fill, y + bh - 1, 0xFF000000 | Effects.armorHudBarColor);
         }
      }
   }

   private static void durability(GuiGraphics ctx, Player p) {
      boolean lit = Util.getMillis() / 400L % 2L == 0L;
      int x = ctx.guiWidth() / 2 + 96;
      int y = ctx.guiHeight() - 20;

      for (EquipmentSlot slot : ARMOUR) {
         ItemStack s = p.getItemBySlot(slot);
         if (!s.isEmpty() && s.isDamageableItem()) {
            int left = s.getMaxDamage() - s.getDamageValue();
            if (left * 10 < s.getMaxDamage()) {
               ctx.fill(x - 1, y - 1, x + 17, y + 17, lit ? -1593892832 : 1614807040);
               ctx.renderItem(s, x, y);
               String pct = Math.max(0, left * 100 / s.getMaxDamage()) + "%";
               ctx.drawString(mc().font, pct, x + 8 - mc().font.width(pct) / 2, y - 10, lit ? -43691 : -1, true);
               x += 22;
            }
         }
      }
   }

   private static void lunge(GuiGraphics ctx, Player p, float tickDelta) {
      float t = Game.lungeCharge(p, tickDelta);
      if (!(t < 0.0F)) {
         float gui = Minecraft.getInstance().getWindow().getGuiScale();
         float cx = ctx.guiWidth() / 2.0F;
         float cy = ctx.guiHeight() / 2.0F + 19.0F;
         Gui.push(ctx);
         Gui.translate(ctx, cx, cy);
         Gui.scale(ctx, 1.0F / gui, 1.0F / gui);
         float r = 5.5F * gui;
         int points = Math.max(32, Math.round(r * 7.0F));

         for (int i = 0; i < points; i++) {
            double a = (Math.PI * 2) * i / points;
            boolean filled = t >= 1.0F || (float)i / points < t;
            int c = t >= 1.0F ? -251658241 : (filled ? (int)(112.0F + 128.0F * t) << 24 | 16777215 : 956301311);

            for (float rr = r - Math.max(1.0F, gui * 0.6F); rr <= r; rr++) {
               int x = Math.round((float)Math.sin(a) * rr);
               int y = Math.round((float)(-Math.cos(a)) * rr);
               ctx.fill(x, y, x + 1, y + 1, c);
            }
         }

         if (t >= 1.0F) {
            int d = Math.max(1, Math.round(gui * 0.75F));
            ctx.fill(-d, -d, d, d, -251658241);
         }

         Gui.pop(ctx);
      }
   }

   private static Minecraft mc() {
      return Minecraft.getInstance();
   }
}
