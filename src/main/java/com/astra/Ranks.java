package com.astra;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Who gets which module. Every module has a default (most: everyone; some tools: friend role; media
 * tools: media role); the admin panel can give any module or sub-module another rank, which the client
 * gets with the VIP status (Vip.rankOf).
 */
public final class Ranks {
   /** The names of all modules (filled in by the menu, sent to the backend for the admin panel). */
   public static Supplier<List<String>> names = List::of;

   private Ranks() {
   }

   public static List<String> moduleNames() {
      try {
         return names.get();
      } catch (Exception e) {
         return List.of();
      }
   }

   /** Whether this account has a rank: all, vip, friend, media or none. */
   public static boolean has(String rank) {
      if (Vip.admin() && !rank.equals("none")) {
         return true;
      }

      return switch (rank) {
         case "all" -> true;
         case "vip" -> Vip.active() || Vip.friend();
         case "friend" -> Vip.friend();
         case "media" -> Vip.media();
         default -> false;
      };
   }

   /** A module: the admin panel's rank for it if there is one, otherwise its default. */
   public static boolean allowed(String module, BooleanSupplier byDefault) {
      String rank = Vip.rankOf(module);
      return rank == null || rank.isEmpty() ? byDefault.getAsBoolean() : has(rank);
   }

   /** A module for the friend role (unless the admin panel says otherwise). */
   public static boolean friend(String module) {
      return allowed(module, Vip::friend);
   }

   /** Game test: pretend to be owner/admin (true) or nobody (false); null = the real rank. */
   public static volatile Boolean ownerOrAdminForTest;

   /** Owner or Administrator (the backend's roles). */
   public static boolean ownerOrAdmin() {
      Boolean t = ownerOrAdminForTest;
      return t != null ? t : Vip.admin() || Vip.owner();
   }

   /** Mouse Tweaks: only for the Owner and Administrators (fixed - the admin panel can't open it to others). */
   public static boolean mouseTweaks() {
      return ownerOrAdmin();
   }

   /** A media tool (media role unless the admin panel says otherwise). */
   public static boolean media(String module) {
      return allowed(module, Vip::media);
   }
}
