package com.astra.studio.online;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.astra.studio.SetupCode;
import com.astra.studio.glow.GlintColor;
import com.astra.studio.ui.Lang;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;

public final class CreatorSetups {
   public static final int NAME_MAX = 24;
   private static final long REFRESH = 30000L;
   private static final boolean TEST = System.getProperty("astrax.devshot") != null;
   private static volatile List<CreatorSetups.Setup> list = List.of();
   private static volatile boolean busy;
   private static volatile boolean sending;
   private static volatile boolean loaded;
   private static volatile String problem = "";
   private static volatile long askedAt;

   private CreatorSetups() {
   }

   public static void refresh() {
      long now = Util.getMillis();
      if (!TEST && !busy && !sending && (askedAt == 0L || now - askedAt >= 30000L)) {
         askedAt = now;
         busy = true;
         OnlineCosmetics.ask("GET", "/v1/setups", (res, err) -> {
            busy = false;
            if (res == null) {
               if (!loaded) {
                  problem = DiscordLink.sorry(err);
               }
            } else {
               problem = "";
               list = read(res);
               loaded = true;
            }
         });
      }
   }

   private static List<CreatorSetups.Setup> read(JsonObject res) {
      List<CreatorSetups.Setup> out = new ArrayList<>();
      if (res.has("setups") && res.get("setups").isJsonArray()) {
         for (JsonElement e : res.getAsJsonArray("setups")) {
            try {
               JsonObject o = e.getAsJsonObject();
               String u = o.get("u").getAsString();
               String code = o.get("code").getAsString();
               if (u.matches("[0-9a-f]{32}")) {
                  SetupCode.Imported in = SetupCode.decode(code);
                  if (in != null && !in.packIds().isEmpty()) {
                     DiscordLink.Role r = DiscordLink.readRole(o.get("role"));
                     out.add(
                        new CreatorSetups.Setup(
                           OnlineCosmetics.fromHex(u),
                           TextFilter.clean(o.get("n").getAsString(), 24),
                           code,
                           r == null ? null : OnlineList.role(r, 0),
                           GlintColor.strip(in.packIds()).size()
                        )
                     );
                  }
               }
            } catch (RuntimeException var9) {
            }
         }

         return List.copyOf(out);
      } else {
         return out;
      }
   }

   public static List<CreatorSetups.Setup> all() {
      return list;
   }

   public static boolean loading() {
      return !loaded && problem.isEmpty();
   }

   public static String problem() {
      return problem;
   }

   public static boolean sending() {
      return sending;
   }

   public static CreatorSetups.Setup mine() {
      UUID me = Minecraft.getInstance().getUser().getProfileId();

      for (CreatorSetups.Setup s : list) {
         if (s.id().equals(me)) {
            return s;
         }
      }

      return null;
   }

   public static void show(String name, String code) {
      JsonObject o = new JsonObject();
      o.addProperty("name", name);
      o.addProperty("code", code);
      send("PUT", o.toString());
   }

   public static void hide() {
      send("DELETE", null);
   }

   private static void send(String method, String json) {
      if (!sending) {
         sending = true;
         problem = "";
         OnlineCosmetics.ask(
            method,
            "/v1/setup",
            json,
            (res, err) -> {
               sending = false;
               if (res == null) {
                  problem = err != null && err.startsWith("input")
                     ? Lang.t("The server does not accept this name.", "Der Server nimmt diesen Namen nicht an.")
                     : DiscordLink.sorry(err);
               } else {
                  askedAt = 0L;
               }
            }
         );
      }
   }

   public static void forTest(String json) {
      list = read(JsonParser.parseString(json).getAsJsonObject());
      loaded = true;
      problem = "";
   }

   public record Setup(UUID id, String name, String code, OnlineList.Role role, int styles) {
   }
}
