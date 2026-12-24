package com.astra;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.KeybindContents;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

/**
 * Servers check for mods with signs: they open the sign editor on a sign full of translation keys and key binds
 * ("key.meteor-client.open-gui", "key.astra.open", ...). The editor turns them into text with every mod's language
 * file and sends that text back when it closes - so the server sees which mods you have (and some then crash you).
 * Here the editor only uses Minecraft's own language and key binds, so the server gets what a vanilla game sends.
 */
public final class SignProbeGuard {
   private static final Pattern FORMAT = Pattern.compile("%(?:(\\d+)\\$)?([A-Za-z%])");
   private static final Map<String, Map<String, String>> VANILLA = new HashMap<>();
   /** Game test: how many lines were cleaned. */
   public static int cleanedForTest;
   private static long lastLog;
   private static int PROBES;

   private SignProbeGuard() {
   }

   /** Game test: how many check signs were answered in the background. */
   public static int answeredForTest;
   /** Game test: the lines of the last answer. */
   public static String[] lastAnswerForTest;

   /**
    * A server check sign: lines built from translation keys / key binds (what players never write on a sign).
    * Those are answered in the background like a vanilla game would, after a short, human-like pause - the editor
    * doesn't open. Returns true when it took care of it.
    */
   public static boolean answerInBackground(net.minecraft.world.level.block.entity.SignBlockEntity sign, boolean front) {
      Minecraft mc = Minecraft.getInstance();
      var connection = mc.getConnection();
      var text = sign.getText(front);
      if (connection == null || !isProbe(text)) {
         return false;
      }

      String[] lines = new String[4];
      Component[] msgs = text.getMessages(mc.isTextFilteringEnabled());
      for (int i = 0; i < 4; i++) {
         lines[i] = "";
      }

      clean(msgs, lines);
      var pos = sign.getBlockPos();
      // Some servers send hundreds of these at once: one log line every 30 s at most (writing each one froze the game).
      long now = System.currentTimeMillis();
      PROBES++;
      if (now - lastLog > 30000L) {
         lastLog = now;
         AstraClient.LOGGER.info("Astra: the server opened a sign editor at {} with hidden mod names (a mod check, {} so far) - answered like vanilla in the background: {}", pos.toShortString(), PROBES, String.join(" | ", lines));
      }
      long pause = 450L + (long)(Math.random() * 650.0);
      java.util.concurrent.CompletableFuture.delayedExecutor(pause, java.util.concurrent.TimeUnit.MILLISECONDS).execute(() -> mc.execute(() -> {
         if (mc.getConnection() == connection) {
            connection.send(new net.minecraft.network.protocol.game.ServerboundSignUpdatePacket(pos, front, lines[0], lines[1], lines[2], lines[3]));
            answeredForTest++;
            lastAnswerForTest = lines;
         }
      }));
      return true;
   }

   private static boolean isProbe(net.minecraft.world.level.block.entity.SignText text) {
      for (Component c : text.getMessages(false)) {
         if (hasKeys(c, 0)) {
            return true;
         }
      }

      return false;
   }

   private static boolean hasKeys(Component c, int depth) {
      if (c == null || depth > 16) {
         return false;
      }

      if (c.getContents() instanceof KeybindContents || c.getContents() instanceof TranslatableContents) {
         return true;
      }

      for (Component s : c.getSiblings()) {
         if (hasKeys(s, depth + 1)) {
            return true;
         }
      }

      return false;
   }

   /** The lines as a vanilla game would show (and send back) them. */
   public static void clean(Component[] lines, String[] messages) {
      Map<String, String> lang = vanillaLanguage();
      for (int i = 0; i < messages.length && i < lines.length; i++) {
         try {
            String vanilla = flatten(lines[i], lang, 0);
            if (!vanilla.equals(messages[i])) {
               cleanedForTest++;
            }

            messages[i] = vanilla;
         } catch (RuntimeException e) {
            messages[i] = "";
         }
      }
   }

   private static String flatten(Component c, Map<String, String> lang, int depth) {
      if (c == null || depth > 16) {
         return "";
      }

      StringBuilder out = new StringBuilder();
      var contents = c.getContents();
      if (contents instanceof TranslatableContents t) {
         String template = lang.get(t.getKey());
         if (template == null) {
            template = t.getFallback() != null ? t.getFallback() : t.getKey();
         }

         out.append(format(template, t.getArgs(), lang, depth));
      } else if (contents instanceof KeybindContents k) {
         out.append(keybind(k.getName(), lang));
      } else if (contents instanceof PlainTextContents p) {
         out.append(p.text());
      } else {
         out.append(MutableComponent.create(contents).getString());
      }

      for (Component sibling : c.getSiblings()) {
         out.append(flatten(sibling, lang, depth + 1));
      }

      return out.toString();
   }

   private static String format(String template, Object[] args, Map<String, String> lang, int depth) {
      try {
         Matcher m = FORMAT.matcher(template);
         StringBuilder out = new StringBuilder();
         int next = 0;
         int last = 0;
         while (m.find()) {
            out.append(template, last, m.start());
            last = m.end();
            if (m.group(2).equals("%")) {
               out.append('%');
               continue;
            }

            if (!m.group(2).equals("s")) {
               return template;
            }

            int index = m.group(1) != null ? Integer.parseInt(m.group(1)) - 1 : next++;
            if (index >= 0 && index < args.length) {
               Object arg = args[index];
               out.append(arg instanceof Component ac ? flatten(ac, lang, depth + 1) : arg == null ? "null" : String.valueOf(arg));
            }
         }

         return out.append(template.substring(last)).toString();
      } catch (RuntimeException e) {
         return template;
      }
   }

   /** Minecraft's own key binds show the key; mod key binds stay the raw name (like in a game without the mod). */
   private static String keybind(String name, Map<String, String> lang) {
      if (lang.containsKey(name)) {
         for (KeyMapping km : Minecraft.getInstance().options.keyMappings) {
            if (km.getName().equals(name)) {
               return km.getTranslatedKeyMessage().getString();
            }
         }
      }

      String t = lang.get(name);
      return t != null ? t : name;
   }

   /** English plus the chosen language, only from Minecraft itself (no mods, no resource packs). */
   private static synchronized Map<String, String> vanillaLanguage() {
      Minecraft mc = Minecraft.getInstance();
      String code = mc.getLanguageManager().getSelected();
      return VANILLA.computeIfAbsent(code, c -> {
         Map<String, String> map = new HashMap<>();
         for (String lc : c.equals("en_us") ? List.of("en_us") : List.of("en_us", c)) {
            try {
               var supplier = mc.getVanillaPackResources().getResource(PackType.CLIENT_RESOURCES, Identifier.withDefaultNamespace("lang/" + lc + ".json"));
               if (supplier != null) {
                  try (InputStream in = supplier.get()) {
                     Language.loadFromJson(in, map::put);
                  }
               }
            } catch (Exception e) {
               AstraClient.LOGGER.warn("Sign guard: couldn't read Minecraft's {} language: {}", lc, e.toString());
            }
         }

         if (map.isEmpty()) {
            try (InputStream in = Language.class.getResourceAsStream("/assets/minecraft/lang/en_us.json")) {
               if (in != null) {
                  Language.loadFromJson(in, map::put);
               }
            } catch (Exception ignored) {
            }
         }

         return map;
      });
   }
}
