package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;

/**
 * Chat: lines that mention you (or your own words) get a mark and a ding, every line gets a
 * small [T] that translates it into the game's language (opt-in: the text goes to Google
 * Translate), and a key hides / shows the chat.
 */
public final class ChatExtras {
   /** Lines astra writes itself start with this, so they get no mark and no [T]. */
   private static final String OWN = "⇄ ";
   private static final Map<Integer, String> LINES = new LinkedHashMap<>(256, 0.75F, false) {
      @Override
      protected boolean removeEldestEntry(Map.Entry<Integer, String> e) {
         return this.size() > 200;
      }
   };
   private static int nextId;
   private static KeyMapping hideKey;
   private static long lastDing;

   private ChatExtras() {
   }

   public static void register() {
      hideKey = KeyBindingHelper.registerKeyBinding(com.astra.compat.Gui.keyBinding("key.astra.hide_chat", -1));
      // Chat Tools: a click on a time stamp opens the copy menu for that message.
      ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
         ClientCommandManager.literal("astracopy").then(ClientCommandManager.argument("id", IntegerArgumentType.integer()).executes(c -> {
            ChatToolsX.Stored s = ChatToolsX.stored(IntegerArgumentType.getInteger(c, "id"));
            if (s != null) {
               Minecraft mc = Minecraft.getInstance();
               mc.schedule(() -> mc.setScreen(new com.astra.gui.CopyMenuScreen(s)));
            }

            return 1;
         }))
      ));
      com.astra.SafeTick.join((handler, sender, client) -> client.execute(ChatToolsX::restore));
      net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents.CHAT.register(msg -> ChatToolsX.sent());
      ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
         ClientCommandManager.literal("astratr").then(ClientCommandManager.argument("id", IntegerArgumentType.integer()).executes(c -> {
            translate(IntegerArgumentType.getInteger(c, "id"));
            return 1;
         }))
      ));
   }

   /** Every client tick: the hide-chat key. */
   public static void tick(Minecraft mc) {
      while (hideKey != null && com.astra.KeyCombo.consumeClick(hideKey)) {
         // Like Better Chat Hide: hidden chat stays hidden in game, but opening it (T) shows it as usual.
         Effects.chatHidden = !Effects.chatHidden;
         Effects.save();
         Social.toastOnce(new net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId(1500L), "Chat", Effects.chatHidden ? "Hidden (open it with T to read)" : "Shown");
      }
   }

   public static String hideKeyName() {
      return hideKey == null ? "—" : hideKey.getTranslatedKeyMessage().getString();
   }

   private static boolean mentions(String flat) {
      String low = flat.toLowerCase(Locale.ROOT);
      String me = Minecraft.getInstance().getUser().getName();
      if (me != null && !me.isEmpty() && low.contains(me.toLowerCase(Locale.ROOT))
         && !low.contains("<" + me.toLowerCase(Locale.ROOT) + ">")) {
         return true;
      }

      for (String w : Effects.chatMarkWords.split(",")) {
         String k = w.trim().toLowerCase(Locale.ROOT);
         if (k.length() >= 2 && low.contains(k)) {
            return true;
         }
      }

      return false;
   }

   /** Every chat line on its way in. */
   public static Component onLine(Component msg) {
      if (msg == null) {
         return null;
      }

      String flat = msg.getString();
      if (flat.startsWith(OWN) || flat.isBlank()) {
         return msg;
      }

      Component out = msg;
      if (Effects.chatMarks && mentions(flat)) {
         out = Component.literal("▍").setStyle(Style.EMPTY.withColor(MenuTheme.accent() & 0xFFFFFF)).append(out);
         long now = System.currentTimeMillis();
         if (Effects.chatMarkSound && now - lastDing > 400L) {
            lastDing = now;
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 1.6F)));
         }
      }

      if (Effects.chatTranslate) {
         int id = nextId++;
         synchronized (LINES) {
            LINES.put(id, flat);
         }

         MutableComponent t = Component.literal(" [T]").setStyle(Style.EMPTY.withColor(ChatFormatting.DARK_GRAY)
            .withClickEvent(new ClickEvent.RunCommand("astratr " + id))
            .withHoverEvent(new HoverEvent.ShowText(Component.literal("Translate into your language"))));
         out = out.copy().append(t);
      }

      return out;
   }

   private static void say(Component text) {
      Minecraft mc = Minecraft.getInstance();
      mc.execute(() -> mc.gui.getChat().addMessage(Component.literal(OWN).withStyle(ChatFormatting.DARK_GRAY).append(text)));
   }

   private static String get(String url) throws Exception {
      HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8L))
         .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Safari/537.36").build();
      var r = Stats.HTTP.send(req, BodyHandlers.ofString());
      if (r.statusCode() != 200) {
         throw new IllegalStateException("HTTP " + r.statusCode());
      }

      return r.body();
   }

   /** Gametest: translates a line as if its [T] was clicked. */
   public static void translateForTest(String line) {
      int id = nextId++;
      synchronized (LINES) {
         LINES.put(id, line);
      }

      translate(id);
   }

   private static void translate(int id) {
      String line;
      synchronized (LINES) {
         line = LINES.get(id);
      }

      if (line == null) {
         say(Component.literal("That line is too old to translate").withStyle(ChatFormatting.GRAY));
         return;
      }

      String lang = Minecraft.getInstance().options.languageCode;
      String target = lang == null || lang.length() < 2 ? "en" : lang.substring(0, 2);
      Thread th = new Thread(() -> {
         String q = URLEncoder.encode(line, StandardCharsets.UTF_8);
         String result = null;
         try {
            // Google's extension endpoint answers [["translation","source language"]].
            String body = get("https://clients5.google.com/translate_a/t?client=dict-chrome-ex&sl=auto&tl=" + target + "&q=" + q);
            var first = JsonParser.parseString(body).getAsJsonArray().get(0);
            result = first.isJsonArray() ? first.getAsJsonArray().get(0).getAsString() : first.getAsString();
         } catch (Exception e) {
            try {
               // The older endpoint as a fallback: [[["translation","original",...],...],...].
               String body = get("https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&dt=t&tl=" + target + "&q=" + q);
               JsonArray parts = JsonParser.parseString(body).getAsJsonArray().get(0).getAsJsonArray();
               StringBuilder sb = new StringBuilder();
               for (var p : parts) {
                  sb.append(p.getAsJsonArray().get(0).getAsString());
               }

               result = sb.toString();
            } catch (Exception e2) {
               say(Component.literal("Couldn't translate right now (the translator didn't answer)").withStyle(ChatFormatting.RED));
               return;
            }
         }

         say(Component.literal(result).withStyle(ChatFormatting.WHITE));
      }, "Astra translate");
      th.setDaemon(true);
      th.start();
   }
}
