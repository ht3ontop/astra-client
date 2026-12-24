package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** The Astra Advent calendar: 24 doors with tokens, Astra+ days, emotes and cosmetics. The backend decides everything. */
public final class Advent {
   public record Door(int day, boolean opened, boolean canOpen, List<String> rewards) {
   }

   private static volatile List<Door> doors = List.of();
   private static volatile int today;
   private static volatile boolean loaded;
   private static volatile String error = "";

   private Advent() {
   }

   public static List<Door> doors() {
      return doors;
   }

   public static int today() {
      return today;
   }

   public static boolean loaded() {
      return loaded;
   }

   public static String error() {
      return error;
   }

   /** Doors you can open right now (shown as a number on the menu button). */
   public static int openable() {
      int n = 0;
      for (Door d : doors) {
         if (d.canOpen) {
            n++;
         }
      }

      return n;
   }

   /** Another account is signed in: forget the doors of the old one. */
   public static void reset() {
      doors = List.of();
      today = 0;
      loaded = false;
      error = "";
      refresh();
   }

   public static void refresh() {
      Shop.call("/api/advent/state", new JsonObject()).thenAccept(Advent::apply).exceptionally(e -> {
         error = e.getMessage() == null ? "can't reach the Astra website" : e.getMessage();
         return null;
      });
   }

   /** Opens one door; completes with a message for the player. */
   public static CompletableFuture<String> open(int day) {
      JsonObject b = new JsonObject();
      b.addProperty("day", day);
      return Shop.call("/api/advent/open", b).thenApply(o -> {
         apply(o);
         Shop.refresh(true);
         Vip.refresh();
         StringBuilder sb = new StringBuilder("✔ Door " + day + ": ");
         if (o.has("got")) {
            List<String> got = new ArrayList<>();
            for (JsonElement e : o.getAsJsonArray("got")) {
               got.add(e.getAsString());
            }

            sb.append(String.join(", ", got));
         }

         return sb.toString();
      }).exceptionally(e -> {
         Throwable t = e instanceof java.util.concurrent.CompletionException && e.getCause() != null ? e.getCause() : e;
         return "✖ " + (t.getMessage() == null ? "can't reach the Astra website" : t.getMessage());
      });
   }

   public static void apply(JsonObject o) {
      List<Door> out = new ArrayList<>();
      if (o.has("days") && o.get("days").isJsonArray()) {
         for (JsonElement e : o.getAsJsonArray("days")) {
            JsonObject d = e.getAsJsonObject();
            List<String> rewards = new ArrayList<>();
            JsonArray r = d.has("rewards") ? d.getAsJsonArray("rewards") : new JsonArray();
            for (JsonElement x : r) {
               rewards.add(x.getAsString());
            }

            out.add(new Door(d.get("day").getAsInt(), d.get("opened").getAsBoolean(), d.get("can_open").getAsBoolean(), rewards));
         }
      }

      doors = List.copyOf(out);
      today = o.has("today") ? o.get("today").getAsInt() : 0;
      loaded = true;
      error = "";
   }
}
