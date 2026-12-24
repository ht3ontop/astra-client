package com.astra;

import com.google.gson.JsonObject;
import java.util.concurrent.CompletableFuture;

/**
 * Daily reward (250 tokens a day, a streak bonus every 7th day in a row), invites (who brought you
 * to Astra; with 8 invited players you can apply for your own creator code) and bug reports /
 * suggestions that the admins read in the admin panel. All of it lives on the backend.
 */
public final class Rewards {
   public static final int INVITES_FOR_CREATOR = 8;
   private static volatile int streak;
   private static volatile boolean canClaim;
   private static volatile int invites;
   private static volatile String invitedBy = "";
   private static volatile String application = "";
   private static volatile boolean loaded;
   private static volatile long lastRefresh;
   /** Counts account switches: an answer that was asked for by the previous account is dropped. */
   private static volatile int account;

   private Rewards() {
   }

   /** Another account is signed in: its daily reward state is asked for again. */
   public static void reloadForAccount() {
      account++;
      streak = 0;
      canClaim = false;
      invites = 0;
      invitedBy = "";
      application = "";
      loaded = false;
      lastRefresh = 0L;
      refresh(true);
   }

   public static int streak() {
      return streak;
   }

   public static boolean canClaim() {
      return loaded && canClaim;
   }

   public static int invites() {
      return invites;
   }

   public static String invitedBy() {
      return invitedBy;
   }

   /** "" = none, else "pending", "approved" or "rejected" (with the code). */
   public static String application() {
      return application;
   }

   public static boolean loaded() {
      return loaded;
   }

   public static void refresh(boolean force) {
      long now = System.currentTimeMillis();
      if (!force && now - lastRefresh < 15000L) {
         return;
      }

      lastRefresh = now;
      int asked = account;
      Shop.call("/api/rewards/state", new JsonObject()).thenAccept(o -> {
         if (asked == account) {
            apply(o);
         }
      }).exceptionally(e -> null);
   }

   private static void apply(JsonObject o) {
      streak = o.has("streak") ? o.get("streak").getAsInt() : 0;
      canClaim = o.has("can_claim") && o.get("can_claim").getAsBoolean();
      invites = o.has("invites") ? o.get("invites").getAsInt() : 0;
      invitedBy = o.has("invited_by") ? o.get("invited_by").getAsString() : "";
      application = o.has("application") ? o.get("application").getAsString() : "";
      loaded = true;
   }

   /** Claims today's tokens; completes with a message for the player. */
   public static CompletableFuture<String> claim() {
      return Shop.call("/api/rewards/claim", new JsonObject()).thenApply(o -> {
         apply(o);
         Shop.refresh(true);
         int got = o.has("got") ? o.get("got").getAsInt() : 0;
         return "✔ +" + got + " tokens  ·  streak " + streak + (streak > 0 && streak % 7 == 0 ? " (bonus!)" : "");
      }).exceptionally(e -> "✖ " + reason(e));
   }

   public static CompletableFuture<String> setInvitedBy(String name) {
      JsonObject b = new JsonObject();
      b.addProperty("name", name.trim());
      return Shop.call("/api/rewards/invited_by", b).thenApply(o -> {
         apply(o);
         return "✔ Thanks — " + invitedBy + " gets the invite";
      }).exceptionally(e -> "✖ " + reason(e));
   }

   public static CompletableFuture<String> applyForCreator(String code) {
      JsonObject b = new JsonObject();
      b.addProperty("code", code.trim().toLowerCase());
      return Shop.call("/api/rewards/creator_apply", b).thenApply(o -> {
         apply(o);
         return "✔ Sent — the admins look at it";
      }).exceptionally(e -> "✖ " + reason(e));
   }

   /** kind = "bug" or "idea". */
   public static CompletableFuture<String> report(String kind, String text) {
      JsonObject b = new JsonObject();
      b.addProperty("kind", kind);
      b.addProperty("text", text);
      b.addProperty("version", Announcements.installedVersion());
      return Shop.call("/api/report", b).thenApply(o -> "✔ Thanks, the admins got it").exceptionally(e -> "✖ " + reason(e));
   }

   private static String reason(Throwable e) {
      Throwable t = e instanceof java.util.concurrent.CompletionException && e.getCause() != null ? e.getCause() : e;
      return t.getMessage() == null ? "can't reach the Astra website" : t.getMessage();
   }
}
