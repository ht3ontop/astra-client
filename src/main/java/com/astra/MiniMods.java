package com.astra;

import java.util.UUID;

import com.google.common.collect.Ordering;
import com.astra.compat.Gui;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/**
 * Astra's own versions of small Modrinth mods (only the idea, none of their code): Food Info
 * (AppleSkin), Chat Heads, Status Effect Timer, No Reload Screen (RRLS), Clear Water & Lava (Clear
 * Water/Lava/Powder Snow), Chat Tools, No Pack Warnings, and Sprint on join (Join AutoSprint).
 * Sprint By Default and Simple Block Overlay are Astra's Sprint and Block Overlay modules.
 *
 * When the original mod is installed, Astra's module stays off (see {@link #REPLACED}).
 */
public final class MiniMods {
   /** Installed mods Astra can do itself: mod id → Astra module. */
   public static final Map<String, String> REPLACED = new LinkedHashMap<>();

   static {
      REPLACED.put("appleskin", "AppleSkin");
      REPLACED.put("chat_heads", "Chat Heads");
      REPLACED.put("statuseffecttimer", "Status Effect Timer");
      REPLACED.put("sprintbydefault", "Sprint (Sprint By Default)");
      REPLACED.put("clearwaterlava", "Clear Water/Lava/Powder Snow");
      REPLACED.put("joinautosprint", "Sprint (Join AutoSprint)");
      REPLACED.put("chattools", "Chat Tools");
      REPLACED.put("no-resource-pack-warnings", "No Resource Pack Warnings");
      REPLACED.put("simpleblockoverlay", "Block Overlay (Simple Block Overlay)");
      REPLACED.put("pack_folder", "Resource pack folders");
      REPLACED.put("tiers", "Tiers");
      REPLACED.put("tier-tagger", "Tier Tagger");
      REPLACED.put("simpleshulkerpreview", "Simple Shulker Preview");
      REPLACED.put("shulkerboxtooltip", "Shulker Box Tooltip");
      REPLACED.put("herosanchoroptimizer", "HerosAnchorOptimizer");
      REPLACED.put("itemborders", "Item Highlighter");
      REPLACED.put("item_drops_scale", "Item Scale");
      REPLACED.put("oldpotions", "Old Potions");
      REPLACED.put("crosshairaddons", "Crosshair Addons");
      REPLACED.put("clientkits", "Client Kits");
      REPLACED.put("keyoverlay", "Keystrokes Overlay");
      REPLACED.put("cps-counter", "CPS Counter");
      REPLACED.put("advanced_reach_display", "Advanced Reach Display");
      REPLACED.put("betterscreens", "Better Screens");
      REPLACED.put("fastquit", "FastQuit");
      REPLACED.put("shieldstatus", "Shield Status");
      REPLACED.put("shieldfixes", "Shield Fixes");
      REPLACED.put("shield_extensions", "Shield Fixes");
      REPLACED.put("nameskinchanger", "Name & Skin Changer");
      REPLACED.put("bossbartoggle", "BossBar Toggle");
      REPLACED.put("noitemswapanimation", "No Item Swap Animation");
   }

   private MiniMods() {
   }

   /** Is the original mod installed (then Astra's module stays off)? Game test: -Dastra.testReplaced=id,id. */
   public static boolean installed(String modId) {
      // mods can't come or go while the game runs: asked once per id (this is called per entity / item / frame);
      // the game-test property is still read every time
      Boolean loaded = LOADED.get(modId);
      if (loaded == null) {
         loaded = FabricLoader.getInstance().isModLoaded(modId);
         LOADED.put(modId, loaded);
      }

      if (loaded) {
         return true;
      }

      String test = System.getProperty("astra.testReplaced", "");
      return !test.isEmpty() && List.of(test.split(",")).contains(modId);
   }

   private static final Map<String, Boolean> LOADED = new java.util.concurrent.ConcurrentHashMap<>();

   /** The replaceable mods that are installed, as "Mod id → Astra module". */
   public static Map<String, String> found() {
      Map<String, String> out = new LinkedHashMap<>();
      REPLACED.forEach((id, module) -> {
         if (installed(id)) {
            out.put(FabricLoader.getInstance().getModContainer(id).map(c -> c.getMetadata().getName()).orElse(id), module);
         }
      });
      return out;
   }

   public static boolean foodInfo() {
      return Effects.foodInfo && !installed("appleskin");
   }

   public static boolean chatHeads() {
      return Effects.chatHeads && !installed("chat_heads");
   }

   public static boolean effectTimer() {
      return Effects.effectTimer && !installed("statuseffecttimer");
   }

   public static boolean noReloadScreen() {
      return Effects.noReloadScreen && !installed("rrls");
   }

   /** No Item Swap Animation: the module is on and the mod itself isn't there. */
   public static boolean noSwapOn() {
      return Effects.noSwapAnim && !installed("noitemswapanimation");
   }

   /** BossBar Toggle: boss bars hidden right now. */
   public static boolean bossBarHidden() {
      return Effects.bossBarToggle && !Effects.bossBarVisible && !installed("bossbartoggle");
   }

   /** /bossbar toggle | on | off | status (client side, like the mod; other /bossbar commands still go to the server). */
   public static void registerBossBarCommand() {
      net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
         if (installed("bossbartoggle")) {
            return;
         }

         var L = (java.util.function.Function<String, com.mojang.brigadier.builder.LiteralArgumentBuilder<net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource>>)net.fabricmc.fabric.api.client.command.v2.ClientCommandManager::literal;
         dispatcher.register(L.apply("bossbar")
            .then(L.apply("toggle").executes(c -> bossBar(c.getSource(), !Effects.bossBarVisible)))
            .then(L.apply("on").executes(c -> bossBar(c.getSource(), true)))
            .then(L.apply("off").executes(c -> bossBar(c.getSource(), false)))
            .then(L.apply("status").executes(c -> {
               c.getSource().sendFeedback(bossBarLine("Boss bar is " , Effects.bossBarVisible));
               return 1;
            })));
      });
   }

   private static int bossBar(net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource src, boolean visible) {
      Effects.bossBarVisible = visible;
      Effects.bossBarToggle = true;
      Effects.save();
      src.sendFeedback(bossBarLine("Boss bar ", visible));
      return 1;
   }

   private static Component bossBarLine(String text, boolean visible) {
      return Component.literal("[BossBar Toggle] ").withStyle(ChatFormatting.GOLD).append(Component.literal(text).withStyle(ChatFormatting.WHITE))
         .append(Component.literal(visible ? "shown" : "hidden").withStyle(visible ? ChatFormatting.GREEN : ChatFormatting.RED)).append(Component.literal(".").withStyle(ChatFormatting.WHITE));
   }

   public static boolean clearFluids() {
      return Effects.clearFluids && !installed("clearwaterlava");
   }

   public static boolean chatTools() {
      return Effects.chatTools && !installed("chattools");
   }

   public static boolean noPackWarnings() {
      return Effects.noPackWarnings && !installed("no-resource-pack-warnings");
   }

   public static boolean sprintAlways() {
      return Effects.sprintAlways && !installed("sprintbydefault");
   }

   public static boolean blockOverlay() {
      return Effects.blockOverlay && !installed("simpleblockoverlay");
   }

   // --- Sprint on join ----------------------------------------------------------------------------

   private static boolean joinPending;

   /** Joined a world or server: switch sprinting on at the first tick with a player. */
   public static void joined() {
      joinPending = Effects.joinSprint && !installed("joinautosprint");
   }

   public static void tick(Minecraft mc) {
      if (joinPending && mc.player != null) {
         joinPending = false;
         if (!mc.options.keySprint.isDown()) {
            // Toggle sprint: switches it on; hold sprint: counts as held until you press the key.
            mc.options.keySprint.setDown(true);
         }
      }
   }

   // --- AppleSkin: see AppleSkin / AppleSkinTooltip ---------------------------------------------------

   // --- Status Effect Timer -------------------------------------------------------------------------

   /** Time left inside each effect icon (bottom), the level (II, III…) at its top right. */
   public static void effectTimers(GuiGraphics ctx, Minecraft mc) {
      if (!effectTimer() || mc.player == null) {
         return;
      }

      var effects = mc.player.getActiveEffects();
      if (effects.isEmpty() || mc.screen != null && mc.screen.showsActiveEffects()) {
         return;
      }

      Font font = mc.font;
      int good = 0;
      int bad = 0;
      for (MobEffectInstance e : Ordering.natural().reverse().sortedCopy(effects)) {
         if (!e.showIcon()) {
            continue;
         }

         int x = ctx.guiWidth();
         int y = mc.isDemo() ? 16 : 1;
         if (e.getEffect().value().isBeneficial()) {
            good++;
            x -= 25 * good;
         } else {
            bad++;
            x -= 25 * bad;
            y += 26;
         }

         String time = duration(e);
         small(ctx, font, time, x + 12 - Math.round(font.width(time) * 0.375F), y + 17, 0xFFFFFFFF);
         if (e.getAmplifier() > 0) {
            String lvl = roman(e.getAmplifier() + 1);
            small(ctx, font, lvl, x + 22 - Math.round(font.width(lvl) * 0.75F), y + 2, 0xFFFFD23F);
         }
      }
   }

   private static void small(GuiGraphics ctx, Font font, String s, int x, int y, int colour) {
      Gui.push(ctx);
      Gui.translate(ctx, x, y);
      Gui.scale(ctx, 0.75F, 0.75F);
      ctx.drawString(font, s, 0, 0, colour, true);
      Gui.pop(ctx);
   }

   public static String duration(MobEffectInstance e) {
      if (e.isInfiniteDuration()) {
         return "∞";
      }

      int s = Math.max(0, e.getDuration() / 20);
      return s >= 3600 ? s / 3600 + "h" + String.format(Locale.ROOT, "%02d", s / 60 % 60) : s / 60 + ":" + String.format(Locale.ROOT, "%02d", s % 60);
   }

   public static String roman(int n) {
      String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
      return n >= 0 && n < r.length ? r[n] : String.valueOf(n);
   }

   // --- Chat Heads and Chat Tools -------------------------------------------------------------------

   private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
   /** Chat Tools: the text of the newest message and how often it came in a row. */
   private static String lastPlain;
   private static int repeats;
   /** What is typed in the chat search box ("" = show all). */
   public static String chatQuery = "";

   /** Chat Tools › longer history: how many messages the chat keeps (normally 100). */
   public static int historyLimit(int vanilla) {
      return chatTools() && Effects.chatLonger ? 1000 : vanilla;
   }

   /**
    * A new chat line: the sender's head in front (Chat Heads), the time (Chat Tools). Returns the
    * message to show; {@code repeatOfLast} tells the chat to drop the line before (stacked "x2").
    */
   public static Component decorate(Component msg, boolean[] repeatOfLast) {
      if (ChatToolsX.restoring) {
         return msg;
      }

      // Name & Skin Changer: disguised players' names in chat and death messages
      msg = com.astra.disguise.Disguises.rewrite(msg);
      String plain = msg.getString();
      MutableComponent out = Component.empty();
      String from = chatTools() || chatHeads() ? sender(plain) : null;
      if (chatTools()) {
         int id = ChatToolsX.store(msg);
         if (Effects.chatTime) {
            out.append(ChatToolsX.timestamp(id));
         }

         ChatToolsX.bubble(plain, from);
         if (ChatToolsX.pings(plain, from)) {
            ChatToolsX.ping();
            out.append(ChatToolsX.highlight());
         }
      }

      if (chatHeads()) {
         String sender = from;
         // Like the Chat Heads mod: only players in the tab list, with the skin the game already has.
         // Never ask Mojang by name - on busy servers (kill messages) that's hundreds of requests and
         // Mojang then blocks the IP for a while (429), which also breaks logging in to servers.
         var profile = sender == null ? null : onlineProfile(sender);
         if (profile != null) {
            out.append(Component.object(new net.minecraft.network.chat.contents.objects.PlayerSprite(profile, true))).append(Component.literal(" "));
         }
      }

      // Tier Tagger / Tiers: the sender's tiers in front of the line (only players in the tab list).
      if (from != null || TierLists.taggerOn() || TierLists.tiersOn()) {
         String who = from != null ? from : sender(plain);
         UUID id = who == null ? null : TierLists.onlineUuid(who);
         Component tiers = TierLists.chatBadges(id);
         if (tiers != null) {
            out.append(tiers);
         }
      }

      out.append(msg);
      if (chatTools() && Effects.chatStack) {
         if (plain.equals(lastPlain)) {
            repeats++;
            repeatOfLast[0] = true;
            out.append(Component.literal(repeats > 100 ? " (100+)" : " (" + repeats + ")").withStyle(ChatFormatting.GRAY));
         } else {
            repeats = 1;
         }
      }

      lastPlain = plain;
      return out.getSiblings().size() == 1 ? msg : out;
   }

   /** The profile of an online player (tab list), already resolved - no web request. Null if not online. */
   public static net.minecraft.world.item.component.ResolvableProfile onlineProfile(String name) {
      var conn = net.minecraft.client.Minecraft.getInstance().getConnection();
      var info = conn == null ? null : conn.getPlayerInfo(name);
      return info == null ? null : net.minecraft.world.item.component.ResolvableProfile.createResolved(info.getProfile());
   }

   /** An online player's profile, else one looked up by name (only for single, rare heads). */
   public static net.minecraft.world.item.component.ResolvableProfile headProfile(String name) {
      var p = onlineProfile(name);
      return p != null ? p : net.minecraft.world.item.component.ResolvableProfile.createUnresolved(name);
   }

   /** The player whose name comes first near the start of the line (the sender in "<Name> hi" or "Name: hi"). */
   static String sender(String plain) {
      Minecraft mc = Minecraft.getInstance();
      List<String> names = new ArrayList<>();
      if (mc.getConnection() != null) {
         for (PlayerInfo p : mc.getConnection().getOnlinePlayers()) {
            names.add(p.getProfile().name());
         }
      }

      if (mc.player != null) {
         names.add(mc.player.getGameProfile().name());
      }

      // An Owner / Admin's written rank stands before the name: look that much further.
      int reach = plain.contains(Badges.STAFF_CHAT) ? 64 : 40;
      String head = plain.length() > reach ? plain.substring(0, reach) : plain;
      String best = null;
      int at = Integer.MAX_VALUE;
      for (String n : names) {
         if (n == null || n.length() < 3) {
            continue;
         }

         int i = head.indexOf(n);
         // A whole word: not part of a longer name.
         while (i >= 0) {
            boolean left = i == 0 || !Character.isLetterOrDigit(head.charAt(i - 1)) && head.charAt(i - 1) != '_';
            int end = i + n.length();
            boolean rightOk = end >= head.length() || !Character.isLetterOrDigit(head.charAt(end)) && head.charAt(end) != '_';
            if (left && rightOk) {
               break;
            }

            i = head.indexOf(n, i + 1);
         }

         if (i >= 0 && (i < at || i == at && best != null && n.length() > best.length())) {
            at = i;
            best = n;
         }
      }

      return best;
   }

   /** Chat search: does this message stay in the chat while searching? */
   public static boolean shownBySearch(GuiMessage m) {
      String q = chatQuery.trim().toLowerCase(Locale.ROOT);
      return q.isEmpty() || !chatTools() || !Effects.chatSearch || m.content().getString().toLowerCase(Locale.ROOT).contains(q);
   }

   /** Chat search typed: show only the matching messages (or all again). */
   public static void searchChat(String q) {
      chatQuery = q == null ? "" : q;
      net.minecraft.client.gui.components.ChatComponent chat = Minecraft.getInstance().gui.getChat();
      ((com.astra.mixin.ChatComponentAccessor)chat).astra$refresh();
      chat.resetChatScroll();
   }

   /** Chat open: the search box at the bottom right, above the text field. */
   public static void chatScreen(net.minecraft.client.gui.screens.Screen screen) {
      if (!chatTools() || !Effects.chatSearch) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      net.minecraft.client.gui.components.EditBox box = new net.minecraft.client.gui.components.EditBox(mc.font, screen.width - 154, screen.height - 32, 150, 14, Component.literal("Search chat"));
      box.setMaxLength(60);
      box.setHint(Component.literal("Search chat…").withStyle(ChatFormatting.DARK_GRAY));
      box.setValue(chatQuery);
      box.setResponder(MiniMods::searchChat);
      net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(box);
   }

   /** Chat closed: the search ends, every message is back. */
   public static void chatClosed() {
      if (!chatQuery.isEmpty()) {
         searchChat("");
      }
   }

   /** Chat Tools › copy: a right-click on a chat line copies its whole message. Returns whether it copied. */
   public static boolean copyAt(double mx, double my) {
      if (!chatTools() || !Effects.chatCopy) {
         return false;
      }

      Minecraft mc = Minecraft.getInstance();
      net.minecraft.client.gui.components.ChatComponent chat = mc.gui.getChat();
      com.astra.mixin.ChatComponentAccessor acc = (com.astra.mixin.ChatComponentAccessor)chat;
      double scale = acc.astra$scale();
      int lh = Math.max(1, acc.astra$lineHeight());
      double bottom = Math.floor((mc.getWindow().getGuiScaledHeight() - 40) / scale);
      double x = mx / scale;
      double y = my / scale;
      int width = net.minecraft.client.gui.components.ChatComponent.getWidth(mc.options.chatWidth().get());
      if (x < 0.0 || x > width / scale + 8.0 || y > bottom) {
         return false;
      }

      int row = (int)Math.floor((bottom - y) / lh);
      List<GuiMessage.Line> lines = acc.astra$trimmedMessages();
      int idx = row + acc.astra$scrollPos();
      if (row < 0 || row >= chat.getLinesPerPage() || idx >= lines.size()) {
         return false;
      }

      // A message's lines: its last line (endOfEntry) has the lowest index, the lines above follow.
      int end = idx;
      while (end > 0 && !lines.get(end).endOfEntry()) {
         end--;
      }

      if (!lines.get(end).endOfEntry()) {
         end = idx;
      }

      int start = end;
      while (start + 1 < lines.size() && !lines.get(start + 1).endOfEntry()) {
         start++;
      }

      StringBuilder sb = new StringBuilder();
      for (int i = start; i >= end; i--) {
         lines.get(i).content().accept((pos, style, cp) -> {
            sb.appendCodePoint(cp);
            return true;
         });
      }

      String text = sb.toString().replaceFirst("^\\[\\d\\d:\\d\\d(:\\d\\d)?\\] ", "").replaceFirst("^\\[!\\] ", "").trim();
      if (text.isEmpty()) {
         return false;
      }

      mc.keyboardHandler.setClipboard(text);
      lastCopied = text;
      mc.gui.setOverlayMessage(Component.literal("✔ Copied: " + (text.length() > 40 ? text.substring(0, 40) + "…" : text)).withStyle(ChatFormatting.GREEN), false);
      return true;
   }

   /** The last text copied from the chat (game test). */
   public static String lastCopied = "";

   /** For the game test. */
   public static void resetChatForTest() {
      lastPlain = null;
      repeats = 0;
   }
}
