package com.astra;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

/**
 * Chat Tools, the parts that work like the Chat Tools mod (GPL - its behaviour rebuilt, no code
 * taken): timestamps with the full date on hover and a copy menu on click, the notifier (your name in
 * a message: a ping, "Received messages!" and a gold [!]), chat bubbles above players and the chat
 * coming back after a disconnect.
 */
public final class ChatToolsX {
   private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
   private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("yyyy/M/d HH:mm:ss");

   /** A received message, for the copy menu (kept for the last 500). */
   public record Stored(Component message, long time) {
   }

   private static final Map<Integer, Stored> STORED = new LinkedHashMap<>(16, 0.75F, false) {
      @Override
      protected boolean removeEldestEntry(Map.Entry<Integer, Stored> eldest) {
         return this.size() > 500;
      }
   };
   private static int nextId;
   private static long lastSent;

   /** Chat bubble above a player: its lines and until when it shows. */
   public record Bubble(List<FormattedCharSequence> lines, long until) {
   }

   private static final Map<UUID, Bubble> BUBBLES = new ConcurrentHashMap<>();
   /** The chat as it was before a disconnect (restored on the next join). */
   private static List<Component> saved = List.of();

   private ChatToolsX() {
   }

   public static boolean on() {
      return MiniMods.chatTools();
   }

   // --- timestamp + copy menu ---------------------------------------------------------------------

   /** Keeps a message for the copy menu; its id. */
   public static synchronized int store(Component msg) {
      int id = ++nextId;
      STORED.put(id, new Stored(msg, System.currentTimeMillis()));
      return id;
   }

   public static synchronized Stored stored(int id) {
      return STORED.get(id);
   }

   /** "[12:30:05] " in yellow: hover shows the whole date, a click opens the copy menu. */
   public static Component timestamp(int id) {
      ZonedDateTime now = ZonedDateTime.now();
      String offset = now.getOffset().getId().equals("Z") ? "UTC" : "UTC" + now.getOffset().getId();
      Component hover = Component.literal(now.format(FULL) + " (" + offset + ")").withStyle(ChatFormatting.YELLOW)
         .append(Component.literal("\nClick to copy this message").withStyle(ChatFormatting.GRAY));
      return Component.literal("[" + now.format(TIME) + "] ").setStyle(Style.EMPTY.withColor(ChatFormatting.YELLOW)
         .withHoverEvent(new HoverEvent.ShowText(hover)).withClickEvent(new ClickEvent.RunCommand("astracopy " + id)));
   }

   public static String fullTime(long millis) {
      return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(FULL);
   }

   /** Called when you send a chat message: your own messages for half a second never ping you. */
   public static void sent() {
      lastSent = System.currentTimeMillis();
   }

   // --- notifier ------------------------------------------------------------------------------------

   /** Your name in someone's message: ping sound, "Received messages!" and the gold [!] in front. */
   public static boolean pings(String plain, String sender) {
      if (!on() || !Effects.chatNotify || System.currentTimeMillis() - lastSent < 500L) {
         return false;
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return false;
      }

      String me = mc.player.getGameProfile().name();
      if (me == null) {
         return false;
      }

      // Your own message starts with your name ("<Name> hi", "Name: hi", "[Rank] Name » hi").
      String start = plain.replaceFirst("^[^A-Za-z0-9_]*(\\[[^\\]]*\\][^A-Za-z0-9_]*)*", "");
      if (start.regionMatches(true, 0, me, 0, me.length())
         && (start.length() == me.length() || !Character.isLetterOrDigit(start.charAt(me.length())) && start.charAt(me.length()) != '_')) {
         return false;
      }

      String low = plain.toLowerCase(Locale.ROOT);
      String name = me.toLowerCase(Locale.ROOT);
      int i = low.indexOf(name);
      while (i >= 0) {
         boolean left = i == 0 || !Character.isLetterOrDigit(low.charAt(i - 1)) && low.charAt(i - 1) != '_';
         int end = i + name.length();
         boolean right = end >= low.length() || !Character.isLetterOrDigit(low.charAt(end)) && low.charAt(end) != '_';
         if (left && right) {
            return true;
         }

         i = low.indexOf(name, i + 1);
      }

      return false;
   }

   public static void ping() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return;
      }

      if (Effects.chatNotifySound) {
         mc.player.playSound(SoundEvents.NOTE_BLOCK_BIT.value(), 0.8F, 1.0F);
      }

      mc.gui.setOverlayMessage(Component.literal("Received messages!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), false);
   }

   public static Component highlight() {
      return Component.literal("[!] ").withStyle(ChatFormatting.GOLD);
   }

   // --- chat bubbles --------------------------------------------------------------------------------

   /** A chat message from a player near you: shown above their head for 8 seconds. */
   public static void bubble(String plain, String sender) {
      if (!on() || !Effects.chatBubbles || sender == null) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.getConnection() == null) {
         return;
      }

      PlayerInfo info = mc.getConnection().getPlayerInfo(sender);
      if (info == null) {
         return;
      }

      int at = plain.indexOf(sender);
      String text = at < 0 ? plain : plain.substring(at + sender.length());
      text = text.replaceFirst("^[\\s>:»\\]\\)\\-|]+", "").trim();
      if (text.isEmpty() || text.length() > 256) {
         return;
      }

      List<FormattedCharSequence> lines = mc.font.split(Component.literal(text), 190);
      if (lines.size() > 4) {
         lines = new ArrayList<>(lines.subList(0, 4));
      }

      BUBBLES.put(com.astra.compat.Gui.profileId(info), new Bubble(lines, System.currentTimeMillis() + 8000L));
   }

   /** The bubble lines above this player now (empty when none). */
   public static List<FormattedCharSequence> bubbleOf(UUID who) {
      if (who == null || !on() || !Effects.chatBubbles) {
         return List.of();
      }

      Bubble b = BUBBLES.get(who);
      if (b == null) {
         return List.of();
      }

      if (System.currentTimeMillis() > b.until()) {
         BUBBLES.remove(who);
         return List.of();
      }

      return b.lines();
   }

   /** As components for the name-tag renderer (it takes a Component per line). */
   public static List<Component> bubbleText(UUID who) {
      List<Component> out = new ArrayList<>();
      for (FormattedCharSequence line : bubbleOf(who)) {
         StringBuilder sb = new StringBuilder();
         line.accept((pos, style, cp) -> {
            sb.appendCodePoint(cp);
            return true;
         });
         out.add(Component.literal(sb.toString()).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0xFFFFFF))));
      }

      return out;
   }

   // --- restore chat after a disconnect -------------------------------------------------------------

   private static final int RESTORE_MAX = 100;
   private static final String MARK = "———— Restored Messages ————";

   /** The chat is being cleared on leaving a world/server: keep its messages. */
   public static void saveBeforeClear(List<net.minecraft.client.GuiMessage> all) {
      if (!on() || !Effects.chatRestore || all.isEmpty()) {
         return;
      }

      // Only the newest 100 and never the old "Restored Messages" lines: before, every server switch brought the whole
      // (ever growing) history back, thousands of lines written to the log at once - the game froze for seconds.
      List<Component> keep = new ArrayList<>();
      for (int i = Math.min(all.size(), RESTORE_MAX) - 1; i >= 0; i--) {
         Component c = all.get(i).content();
         if (!c.getString().equals(MARK)) {
            keep.add(c);
         }
      }

      saved = keep;
   }

   /** Joined again: the old messages come back above a "Restored Messages" line. */
   public static void restore() {
      if (!on() || !Effects.chatRestore || saved.isEmpty()) {
         return;
      }

      List<Component> old = saved;
      saved = List.of();
      Minecraft mc = Minecraft.getInstance();
      restoring = true;
      try {
         for (Component c : old) {
            mc.gui.getChat().addMessage(c);
         }

         mc.gui.getChat().addMessage(Component.literal(MARK).withStyle(ChatFormatting.GRAY));
      } finally {
         restoring = false;
      }
   }

   /** While restoring: the messages are shown as they were (no new time, ping or bubble). */
   public static boolean restoring;

   // --- copy menu texts -----------------------------------------------------------------------------

   /** The message with & colour codes (like the mod's "Text with & codes"). */
   public static String withCodes(Component c) {
      StringBuilder sb = new StringBuilder();
      c.visit((style, text) -> {
         if (text.isEmpty()) {
            return java.util.Optional.empty();
         }

         sb.append("&r");
         if (style.getColor() != null) {
            ChatFormatting f = com.astra.compat.Fmt.byName(style.getColor().serialize());
            sb.append(f != null && com.astra.compat.Fmt.isColor(f) ? "&" + com.astra.compat.Fmt.code(f) : "&#" + String.format("%06X", style.getColor().getValue()));
         }

         if (style.isBold()) {
            sb.append("&l");
         }

         if (style.isItalic()) {
            sb.append("&o");
         }

         if (style.isUnderlined()) {
            sb.append("&n");
         }

         if (style.isStrikethrough()) {
            sb.append("&m");
         }

         if (style.isObfuscated()) {
            sb.append("&k");
         }

         sb.append(text);
         return java.util.Optional.empty();
      }, Style.EMPTY);
      return sb.toString().replaceFirst("^&r", "");
   }

   public static String json(Component c) {
      Minecraft mc = Minecraft.getInstance();
      try {
         com.mojang.serialization.DynamicOps<com.google.gson.JsonElement> ops = mc.level != null
            ? mc.level.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE)
            : com.mojang.serialization.JsonOps.INSTANCE;
         return net.minecraft.network.chat.ComponentSerialization.CODEC.encodeStart(ops, c).getOrThrow().toString();
      } catch (Exception e) {
         return "{\"text\":" + com.google.gson.JsonParser.parseString("\"" + c.getString().replace("\\", "\\\\").replace("\"", "\\\"") + "\"") + "}";
      }
   }

   public static MutableComponent title(String s) {
      return Component.literal(s);
   }
}
