package com.astra;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import com.astra.compat.Gui;
import net.minecraft.resources.Identifier;

/**
 * Astra ranks with their own icon and colour: next to the name (nametag, tab list, chat) and as a
 * coloured "icon + rank name" on profiles and in Social. The highest rank can also tint the menu.
 */
public final class PlayerRanks {
   /** Highest first. */
   public enum Rank {
      OWNER("Owner", "", 0xFF5A64, ""),
      ADMIN("Administrator", "", 0x4CC3FF, ""),
      BUG_HUNTER("Bug Hunter", "", 0x48D860, ""),
      MEDIA("Media", "", 0xFF6FB5, "");

      public final String label;
      private final String glyph;
      public final int colour;
      private final String a;

      Rank(String label, String glyph, int colour, String a) {
         this.label = label;
         this.glyph = glyph;
         this.colour = colour;
         this.a = a;
      }

      /** The rank's coloured "A" badge (font astra:badge) in front of names. */
      public Component badge() {
         return Component.literal(this.a).setStyle(Gui.font(Style.EMPTY, Identifier.fromNamespaceAndPath("astra", "badge")));
      }

      /** The icon glyph (a small coloured picture from font/ranks.png). */
      public Component icon() {
         return Component.literal(this.glyph).setStyle(Gui.font(Style.EMPTY, FONT).withColor(0xFFFFFF));
      }

      /** Icon and rank name in the rank's colour, e.g. "💎 Owner". */
      public MutableComponent named() {
         return Component.empty().append(this.icon()).append(Component.literal(" " + this.label).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(this.colour))));
      }
   }

   private static final Identifier FONT = Identifier.fromNamespaceAndPath("astra", "ranks");
   /** The owner of Astra (also given by the backend "owner" role). */
   private static final UUID OWNER = UUID.fromString("2b636163-421b-45b5-ac70-8e0cbc1c8c71");

   /** Roles of friends from Social (friends are often not near you, so the badge lookup misses them). */
   private static final java.util.Map<UUID, java.util.Set<String>> FRIENDS = new java.util.concurrent.ConcurrentHashMap<>();

   private PlayerRanks() {
   }

   static void setFriend(UUID id, com.google.gson.JsonArray arr) {
      java.util.Set<String> s = new java.util.HashSet<>();
      arr.forEach(e -> s.add(e.getAsString()));
      FRIENDS.put(id, s);
   }

   private static boolean friendHas(UUID id, String role) {
      java.util.Set<String> s = FRIENDS.get(id);
      return s != null && s.contains(role);
   }

   /** Rank icons next to names (Settings › Rank icons). */
   public static boolean shown() {
      return Effects.rankIcons;
   }

   /** Every rank this player has, highest first. */
   public static List<Rank> of(UUID id) {
      List<Rank> out = new ArrayList<>();
      if (id == null) {
         return out;
      }

      String test = System.getProperty("astra.testRank");
      boolean me = Cosmetics.isMe(id);
      if (me && test != null) {
         for (String r : test.split(",")) {
            try {
               out.add(Rank.valueOf(r.trim().toUpperCase(java.util.Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
            }
         }

         return out;
      }

      if (OWNER.equals(id) || (me ? Vip.owner : Badges.owner(id) || friendHas(id, "owner"))) {
         out.add(Rank.OWNER);
      } else if (Badges.admin(id) || !me && friendHas(id, "admin")) {
         out.add(Rank.ADMIN);
      }

      if (Tags.of(id).contains("Bug Hunter")) {
         out.add(Rank.BUG_HUNTER);
      }

      if (me ? Vip.mediaRole : Badges.media(id) || friendHas(id, "media")) {
         out.add(Rank.MEDIA);
      }

      return out;
   }

   /** The highest rank, or null. */
   public static Rank top(UUID id) {
      List<Rank> all = of(id);
      return all.isEmpty() ? null : all.get(0);
   }

   /**
    * Owner or Admin as the backend confirmed it, else null: only this one is written out as text next to the
    * nametag and in chat. No built-in account and no friends list here, just the backend's own answer.
    */
   public static Rank staff(UUID id) {
      if (id == null || !Badges.has(id)) {
         return null;
      }

      boolean me = Cosmetics.isMe(id);
      if (me && System.getProperty("astra.testRank") != null) {
         Rank r = top(id);
         return r == Rank.OWNER || r == Rank.ADMIN ? r : null;
      }

      if (me ? Vip.owner() : Badges.owner(id)) {
         return Rank.OWNER;
      }

      return Badges.admin(id) ? Rank.ADMIN : null;
   }

   /** "Owner" / "Admin" in the rank's colour, with text in front of it. */
   static MutableComponent staffText(String before, Rank rank) {
      return Component.literal(before + (rank == Rank.OWNER ? "Owner" : "Admin")).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(rank.colour)));
   }

   /** Your own highest rank (for the menu colour). */
   public static Rank mine() {
      net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
      return top(mc.getUser().getProfileId());
   }
}
