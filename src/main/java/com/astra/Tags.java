package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;

/**
 * Tags from the backend: Beta and 100 Hours come by themselves, Bug Hunter (and any other) is given
 * in the admin panel. Shown on profiles (friends) and in the Social tab.
 *
 * Only the two clan tags are drawn over the player's head - the Discord bot of the clan
 * sets them. The other tags stayed out of the world on purpose since 1.46: with every player
 * carrying Beta plus 100 Hours, the heads got unreadable.
 */
public final class Tags {
   private static final Map<UUID, List<String>> OTHERS = new ConcurrentHashMap<>();
   private static volatile List<String> mine = List.of();

   private Tags() {
   }

   static void set(UUID player, JsonArray arr) {
      List<String> list = read(arr);
      if (list.isEmpty()) {
         OTHERS.remove(player);
      } else {
         OTHERS.put(player, list);
      }

   }

   static void setMine(JsonArray arr) {
      mine = read(arr);
   }

   private static List<String> read(JsonArray arr) {
      List<String> out = new ArrayList<>();
      if (arr != null) {
         for (JsonElement e : arr) {
            String t = e.getAsString().trim();
            if (!t.isEmpty() && out.size() < 4) {
               out.add(t.length() > 20 ? t.substring(0, 20) : t);
            }
         }
      }

      return List.copyOf(out);
   }

   /** Gametest: your tags without the backend. */
   public static void setMineForTest(String... tags) {
      mine = List.of(tags);
   }

   public static List<String> of(UUID player) {
      List<String> all = Cosmetics.isMe(player) ? mine : OTHERS.getOrDefault(player, List.of());
      return SHOW_CLAN_LINE || !all.contains(CLAN_LINE) ? all : all.stream().filter(x -> !CLAN_LINE.equals(x)).toList();
   }

   /**
    * Some servers write the clan into the name itself, like "032x [VTL4] Name". Reading it
    * from there beats asking the backend: it works for every player on the server right
    * away, with no Discord link and without them ever having started Astra.
    */
   private static final java.util.regex.Pattern CLAN_IN_NAME =
      java.util.regex.Pattern.compile("\\[\\s*(VTL\\s?[1-5]?)\\s*\\]", java.util.regex.Pattern.CASE_INSENSITIVE);

   /** The clan out of a rendered name, or null. */
   public static String clanInName(Component name) {
      if (name == null) {
         return null;
      }
      java.util.regex.Matcher m = CLAN_IN_NAME.matcher(name.getString());
      return m.find() ? m.group(1).toUpperCase(java.util.Locale.ROOT).replace(" ", "") : null;
   }

   /**
    * The clan of a player, from wherever the server put it.
    *
    * Servers hang the clan on in different places: in the name over the head, in the
    * tab list only, or as a scoreboard team prefix. Checking all of them means the
    * rows show up even when the name over the head carries nothing.
    */
   public static String clanFor(Component nameTag, UUID player) {
      String c = clanInName(nameTag);
      if (c != null) {
         return c;
      }
      net.minecraft.client.multiplayer.ClientPacketListener conn =
         net.minecraft.client.Minecraft.getInstance().getConnection();
      if (conn == null || player == null) {
         return null;
      }
      net.minecraft.client.multiplayer.PlayerInfo info = conn.getPlayerInfo(player);
      if (info == null) {
         return null;
      }
      c = clanInName(info.getTabListDisplayName());
      if (c != null) {
         return c;
      }
      net.minecraft.world.scores.PlayerTeam team = info.getTeam();
      if (team == null) {
         return null;
      }
      c = clanInName(team.getPlayerPrefix());
      if (c != null) {
         return c;
      }
      c = clanInName(team.getDisplayName());
      return c != null ? c : clanInName(Component.literal(team.getName()));
   }

   /** The rows for a player, server first: the clan line plus the rank. */
   public static List<String> rowsFor(Component name, UUID player) {
      if (!SHOW_CLAN_RANK) {
         return List.of();            // clan rows over the head are hidden for now (data stays)
      }
      String fromServer = clanFor(name, player);
      if (fromServer != null) {
         return SHOW_CLAN_LINE ? List.of(CLAN_LINE, fromServer) : List.of(fromServer);
      }
      return clanOf(player);          // fallback: tags the Discord bot set
   }

   /** What /astra clan prints, so a server that hides the clan can be spotted. */
   public static String debugFor(UUID player) {
      StringBuilder out = new StringBuilder();
      net.minecraft.client.multiplayer.ClientPacketListener conn =
         net.minecraft.client.Minecraft.getInstance().getConnection();
      net.minecraft.client.multiplayer.PlayerInfo info =
         conn == null || player == null ? null : conn.getPlayerInfo(player);
      out.append("tab=").append(info == null ? "-" :
         (info.getTabListDisplayName() == null ? "null" : "\"" + info.getTabListDisplayName().getString() + "\""));
      net.minecraft.world.scores.PlayerTeam team = info == null ? null : info.getTeam();
      out.append(" team=").append(team == null ? "-" : team.getName());
      out.append(" prefix=").append(team == null ? "-" : "\"" + team.getPlayerPrefix().getString() + "\"");
      out.append(" -> ").append(clanFor(null, player));
      return out.toString();
   }

   /** The clan line and the clan rank, in that order; empty for everyone else. */
   public static List<String> clanOf(UUID player) {
      List<String> all = of(player);
      if (all.isEmpty()) {
         return List.of();
      }
      List<String> out = new ArrayList<>(2);
      for (String t : all) {
         if (CLAN_LINE.equals(t)) {
            out.add(t);
         }
      }
      for (String t : all) {
         if (isClanRank(t)) {
            out.add(t);
            break;                       // one rank is enough
         }
      }
      return List.copyOf(out);
   }

   /** The line the Discord bot gives every clan member. */
   public static final String CLAN_LINE = "Offizielles Clan-Mitglied";

   /**
    * Off until the clan is known: the clan line is hidden everywhere (nametag, profile, friends), the
    * clan rank (VTL..) stays. The backend data is untouched; set this to true to bring the line back.
    */
   public static final boolean SHOW_CLAN_LINE = false;

   /** Off for now: no clan rank (VTL..) over the nametag either. Set to true to show the clan rows again. */
   public static final boolean SHOW_CLAN_RANK = false;

   private static boolean isClanRank(String tag) {
      return switch (tag) {
         case "VTL", "VTL1", "VTL2", "VTL3", "VTL4", "VTL5" -> true;
         default -> false;
      };
   }

   /** Colour of a tag: Beta blue, 100 Hours gold, Bug Hunter green, anything else violet. */
   public static int colour(String tag) {
      return switch (tag) {
         case "Beta" -> 0x5CC8FF;
         case "100 Hours" -> 0xFFC24A;
         case "Bug Hunter" -> 0x6EE06E;
         case CLAN_LINE -> 0x55FF55;
         default -> isClanRank(tag) ? VTL_END : 0xC79BFF;
      };
   }

   // The clan's own logo runs dark red -> pink -> magenta from left to right.
   // The rank is drawn letter by letter along that gradient instead of in one
   // flat colour, so it reads as the clan's mark.
   private static final int VTL_START = 0xC41230;
   private static final int VTL_MID = 0xC7006D;
   private static final int VTL_END = 0xC000CB;

   /** Colour at position t (0..1) along the logo gradient. */
   private static int gradient(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      int from = t < 0.5F ? VTL_START : VTL_MID;
      int to = t < 0.5F ? VTL_MID : VTL_END;
      float k = t < 0.5F ? t * 2.0F : (t - 0.5F) * 2.0F;
      int r = Math.round((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * k);
      int g = Math.round((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * k);
      int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * k);
      return r << 16 | g << 8 | b;
   }

   /**
    * The row as a component: a clan rank gets the logo gradient letter by letter,
    * everything else stays one colour.
    */
   private static Component row(String tag) {
      if (!isClanRank(tag)) {
         return Component.literal(tag);
      }
      net.minecraft.network.chat.MutableComponent out = Component.empty();
      // The gradient belongs to the three letters of the logo. A rank number
      // after them keeps the end colour, so "VTL" always looks the same no
      // matter which rank follows.
      int letters = 0;
      while (letters < tag.length() && Character.isLetter(tag.charAt(letters))) {
         letters++;
      }
      for (int i = 0; i < tag.length(); i++) {
         float t = i >= letters || letters <= 1 ? 1.0F : (float)i / (float)(letters - 1);
         out.append(Component.literal(String.valueOf(tag.charAt(i)))
            .withStyle(st -> st.withColor(gradient(t))));
      }
      return out;
   }

   /** Text size of a clan row - the same scale Minecraft uses for a nametag. */
   private static final float SCALE = 0.025F;
   /** Height of one row in font pixels. */
   private static final int LINE = 10;
   /** How much world height the name itself takes, so the rows clear it. */
   private static final float NAME_H = 0.26F;

   /** World height the clan rows take over the name (0 without a clan). */
   public static float rowHeight(Component name, UUID owner) {
      if (!Effects.showTags || owner == null) {
         return 0.0F;
      }
      int n = rowsFor(name, owner).size();
      return n == 0 ? 0.0F : NAME_H + n * LINE * SCALE;
   }

   /**
    * The clan rows over the player's head: plain text with a shadow, no panel behind it.
    * The clan line goes on top, the rank sits directly over the name.
    *
    * above = how far up the rows start (the Spotify panel is under them).
    */
   public static void draw(net.minecraft.client.renderer.entity.state.AvatarRenderState state, UUID owner, float above, com.mojang.blaze3d.vertex.PoseStack matrices,
      net.minecraft.client.renderer.SubmitNodeCollector queue, net.minecraft.client.renderer.state.CameraRenderState camera) {
      List<String> tags = rowsFor(state.nameTag, owner);
      if (tags.isEmpty() || state.nameTagAttachment == null) {
         return;
      }

      net.minecraft.client.gui.Font font = net.minecraft.client.Minecraft.getInstance().font;
      var a = state.nameTagAttachment;
      int light = 0xF000F0;

      matrices.pushPose();
      // 0.29 is where Minecraft puts the name; NAME_H clears the name itself.
      matrices.translate(a.x, a.y + 0.29 + above + NAME_H, a.z);
      matrices.mulPose(camera.orientation);
      matrices.scale(SCALE, -SCALE, SCALE);

      int n = tags.size();
      for (int i = 0; i < n; i++) {
         String t = tags.get(i);
         // Y grows downwards after the flip, so the last row ends up lowest -
         // right over the name - and the first one on top.
         float y = -(float)(n - i) * LINE;
         queue.submitText(matrices, -font.width(t) / 2.0F, y, row(t).getVisualOrderText(), true,
            net.minecraft.client.gui.Font.DisplayMode.POLYGON_OFFSET, light, 0xFF000000 | colour(t), 0, 0);
      }

      matrices.popPose();
   }
}
