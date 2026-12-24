package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

/**
 * Discord Rich Presence without any library: talks to the Discord app over its local pipe
 * (\\.\pipe\discord-ipc-N on Windows, $XDG_RUNTIME_DIR/discord-ipc-N elsewhere). Shows menu /
 * singleplayer / server, the player name and the play time. Reconnects when Discord starts later.
 * Big picture = the application icon (Discord accepts https image URLs here).
 */
public final class DiscordRpc {
   public static final String APP_ID = "1504406399114018886";
   /** The application icon from the Developer Portal (works without uploading Art Assets). */
   private static final String ICON = "https://cdn.discordapp.com/app-icons/" + APP_ID + "/671aa2f5619fb6374efa3680d97684e4.png?size=512";
   private static final long START = System.currentTimeMillis() / 1000L;
   private static volatile boolean enabled = true;
   private static volatile boolean connected;
   private static RandomAccessFile pipe;
   private static String lastSent;
   private static int nonce;

   private DiscordRpc() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("discord.json");
   }

   public static boolean enabled() {
      return enabled;
   }

   public static boolean connected() {
      return connected;
   }

   public static void setEnabled(boolean on) {
      enabled = on;
      try {
         Files.createDirectories(file().getParent());
         JsonObject o = new JsonObject();
         o.addProperty("enabled", on);
         com.astra.AtomicIo.writeString(file(), o.toString());
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save discord.json: {}", e.toString());
      }
   }

   public static void start() {
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            enabled = !o.has("enabled") || o.get("enabled").getAsBoolean();
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read discord.json: {}", e.toString());
      }

      Thread t = new Thread(DiscordRpc::loop, "Astra discord rpc");
      t.setDaemon(true);
      t.start();
   }

   private static void loop() {
      while (true) {
         try {
            if (!enabled) {
               if (connected) {
                  close();
               }
            } else {
               if (!connected) {
                  connect();
               }

               if (connected) {
                  String activity = activity();
                  if (!activity.equals(lastSent)) {
                     send(1, "{\"cmd\":\"SET_ACTIVITY\",\"args\":{\"pid\":" + ProcessHandle.current().pid() + ",\"activity\":" + activity + "},\"nonce\":\"" + nonce++ + "\"}");
                     lastSent = activity;
                     // Discord answers every command with exactly one frame.
                     String answer = read();
                     if (answer.contains("\"evt\":\"ERROR\"")) {
                        AstraClient.LOGGER.info("Discord Rich Presence: {}", answer);
                     }
                  }
               }
            }
         } catch (Exception e) {
            close();
         }

         try {
            Thread.sleep(connected ? 5000L : 20000L);
         } catch (InterruptedException e) {
            return;
         }
      }
   }

   private static void connect() {
      for (int i = 0; i < 10; i++) {
         String name = System.getProperty("os.name").toLowerCase().contains("win")
            ? "\\\\.\\pipe\\discord-ipc-" + i
            : System.getenv().getOrDefault("XDG_RUNTIME_DIR", System.getProperty("java.io.tmpdir")) + "/discord-ipc-" + i;
         try {
            RandomAccessFile f = new RandomAccessFile(name, "rw");
            pipe = f;
            send(0, "{\"v\":1,\"client_id\":\"" + APP_ID + "\"}");
            read(); // READY
            connected = true;
            lastSent = null;
            AstraClient.LOGGER.info("Discord Rich Presence connected ({})", name);
            return;
         } catch (Exception e) {
            close();
         }
      }
   }

   private static void close() {
      connected = false;
      lastSent = null;
      try {
         if (pipe != null) {
            pipe.close();
         }
      } catch (Exception ignored) {
      }

      pipe = null;
   }

   private static void send(int op, String json) throws Exception {
      byte[] body = json.getBytes(StandardCharsets.UTF_8);
      ByteBuffer b = ByteBuffer.allocate(8 + body.length).order(ByteOrder.LITTLE_ENDIAN);
      b.putInt(op).putInt(body.length).put(body);
      pipe.write(b.array());
   }

   private static String read() throws Exception {
      byte[] head = new byte[8];
      pipe.readFully(head);
      ByteBuffer b = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN);
      int op = b.getInt();
      int len = b.getInt();
      byte[] body = new byte[Math.max(0, Math.min(len, 1 << 20))];
      pipe.readFully(body);
      if (op == 2) {
         throw new IllegalStateException("Discord closed the connection: " + new String(body, StandardCharsets.UTF_8));
      }

      return new String(body, StandardCharsets.UTF_8);
   }

   private static String activity() {
      Minecraft mc = Minecraft.getInstance();
      String details;
      String state;
      if (mc.level == null) {
         details = "In the menus";
         state = "Astra " + version();
      } else if (mc.hasSingleplayerServer()) {
         // no account name in the status, just what you play
         details = "Playing Singleplayer";
         state = null;
      } else {
         ServerData server = mc.getCurrentServer();
         details = server == null ? "Playing Multiplayer" : "Playing " + server.ip;
         state = null;
      }

      JsonObject a = new JsonObject();
      a.addProperty("details", details);
      if (state != null) {
         a.addProperty("state", state);
      }
      JsonObject ts = new JsonObject();
      ts.addProperty("start", START);
      a.add("timestamps", ts);
      JsonObject assets = new JsonObject();
      assets.addProperty("large_image", ICON);
      assets.addProperty("large_text", "Astra " + version());
      a.add("assets", assets);
      JsonArray buttons = new JsonArray();
      // Friends who don't know Astra yet: one click to the download page.
      JsonObject site = new JsonObject();
      site.addProperty("label", "Play Astra Client");
      site.addProperty("url", Backend.URL);
      buttons.add(site);
      a.add("buttons", buttons);

      return a.toString();
   }

   private static String version() {
      return FabricLoader.getInstance().getModContainer("astra").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
   }
}
