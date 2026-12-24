package com.astra;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;

/**
 * Friend groups (Social › Groups): a named group of friends with its own chat. Anyone in a group can
 * invite their friends; the invited player has to accept. The backend checks membership for every
 * call, so a client can't read or post in a group it isn't in.
 *
 * Live updates arrive through {@link Social}'s event poll ("groups", "group_invite", "group_joined",
 * "group_message"), which hands them to {@link #handle}.
 */
public final class SocialGroups {
   public record Member(UUID uuid, String name, boolean online, String status) {
   }

   public record Invited(UUID uuid, String name) {
   }

   public record GroupInfo(String id, String name, UUID owner, List<Member> members, List<Invited> invited) {
      public long onlineCount() {
         return this.members.stream().filter(Member::online).count();
      }

      public boolean has(UUID who) {
         return this.members.stream().anyMatch(m -> m.uuid().equals(who)) || this.invited.stream().anyMatch(m -> m.uuid().equals(who));
      }
   }

   /** An invite to a group you're not in yet. */
   public record Invite(String id, String name, String fromName, int members) {
   }

   private static volatile List<GroupInfo> groups = List.of();
   private static volatile List<Invite> invites = List.of();
   private static volatile boolean loaded;
   private static volatile String problem;
   private static final Map<String, List<Social.Msg>> CHATS = new ConcurrentHashMap<>();
   private static final Map<String, Integer> UNREAD = new ConcurrentHashMap<>();
   /** The group whose chat is open in the menu (its messages don't pop up as toasts). */
   public static volatile String viewing;

   private SocialGroups() {
   }

   public static List<GroupInfo> groups() {
      return groups;
   }

   public static List<Invite> invites() {
      return invites;
   }

   public static boolean loaded() {
      return loaded;
   }

   /** Null when the last refresh worked, otherwise why it didn't. */
   public static String problem() {
      return problem;
   }

   public static GroupInfo find(String id) {
      return id == null ? null : groups.stream().filter(g -> g.id().equals(id)).findFirst().orElse(null);
   }

   public static List<Social.Msg> chat(String group) {
      return CHATS.getOrDefault(group, List.of());
   }

   public static int unread(String group) {
      return UNREAD.getOrDefault(group, 0);
   }

   public static int unreadTotal() {
      return UNREAD.values().stream().mapToInt(Integer::intValue).sum() + invites.size();
   }

   public static void read(String group) {
      UNREAD.remove(group);
   }

   /** Another account signed in: forget everything of the old one. */
   public static void clear() {
      groups = List.of();
      invites = List.of();
      loaded = false;
      CHATS.clear();
      UNREAD.clear();
      viewing = null;
   }

   // --- backend calls -----------------------------------------------------------------------------

   private static CompletableFuture<JsonObject> call(String path, JsonObject extra) {
      JsonObject body = new JsonObject();
      UUID me = Minecraft.getInstance().getUser().getProfileId();
      body.addProperty("uuid", me == null ? "" : me.toString());
      body.addProperty("secret", Stats.badgeSecret());
      extra.entrySet().forEach(e -> body.add(e.getKey(), e.getValue()));
      HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + path))
         .timeout(Duration.ofSeconds(15L))
         .header("content-type", "application/json")
         .POST(BodyPublishers.ofString(body.toString()))
         .build();
      return Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).thenApply(r -> {
         JsonObject o = r.body().isEmpty() ? new JsonObject() : JsonParser.parseString(r.body()).getAsJsonObject();
         if (r.statusCode() != 200) {
            throw new IllegalStateException(o.has("error") ? o.get("error").getAsString() : "the backend said " + r.statusCode());
         }

         return o;
      });
   }

   private static String reason(Throwable e) {
      Throwable t = e instanceof java.util.concurrent.CompletionException && e.getCause() != null ? e.getCause() : e;
      if (t instanceof IllegalStateException && "not found".equals(t.getMessage())) {
         return "The Astra website is still on an old version (upload the new medc_backend.py)";
      }

      return t instanceof IllegalStateException ? t.getMessage() : "can't reach the Astra website";
   }

   private static JsonObject group(String id) {
      JsonObject o = new JsonObject();
      o.addProperty("group", id);
      return o;
   }

   /** Completes with null on success, otherwise the reason; refreshes the list either way. */
   private static CompletableFuture<String> act(String path, JsonObject body) {
      if (Backend.URL.isEmpty()) {
         return CompletableFuture.completedFuture("no Astra website set");
      }

      return call(path, body).handle((r, e) -> {
         refresh();
         return e == null ? null : reason(e);
      });
   }

   public static void refresh() {
      if (Backend.URL.isEmpty()) {
         return;
      }

      call("/api/groups/state", new JsonObject()).thenAccept(SocialGroups::takeState).exceptionally(e -> {
         problem = reason(e);
         changed();
         return null;
      });
   }

   /** Creates a group; completes with its id, or throws with the reason (already in the list when it completes). */
   public static CompletableFuture<String> create(String name) {
      if (Backend.URL.isEmpty()) {
         return CompletableFuture.failedFuture(new IllegalStateException("no Astra website set"));
      }

      JsonObject o = new JsonObject();
      o.addProperty("name", name.trim());
      return call("/api/groups/create", o).handle((r, e) -> {
         if (e != null) {
            throw new IllegalStateException(reason(e));
         }

         GroupInfo g = parseGroup(r.getAsJsonObject("group"));
         if (find(g.id()) == null) {
            List<GroupInfo> now = new ArrayList<>(groups);
            now.add(g);
            groups = List.copyOf(now);
         }

         refresh();
         return g.id();
      });
   }

   public static CompletableFuture<String> rename(String id, String name) {
      JsonObject o = group(id);
      o.addProperty("name", name.trim());
      return act("/api/groups/rename", o);
   }

   public static CompletableFuture<String> invite(String id, UUID who) {
      JsonObject o = group(id);
      o.addProperty("who", who.toString());
      return act("/api/groups/invite", o);
   }

   public static CompletableFuture<String> uninvite(String id, UUID who) {
      JsonObject o = group(id);
      o.addProperty("who", who.toString());
      return act("/api/groups/uninvite", o);
   }

   public static CompletableFuture<String> answer(String id, boolean yes) {
      return act(yes ? "/api/groups/accept" : "/api/groups/decline", group(id));
   }

   public static CompletableFuture<String> leave(String id) {
      CHATS.remove(id);
      UNREAD.remove(id);
      return act("/api/groups/leave", group(id));
   }

   public static CompletableFuture<String> send(String id, String text) {
      JsonObject o = group(id);
      o.addProperty("text", text);
      return call("/api/groups/send", o).handle((r, e) -> {
         if (e == null && r.has("msg")) {
            add(id, msg(r.getAsJsonObject("msg")));
            changed();
         }

         return e == null ? null : reason(e);
      });
   }

   public static void loadHistory(String id) {
      call("/api/groups/history", group(id)).thenAccept(r -> {
         List<Social.Msg> list = new ArrayList<>();
         for (JsonElement e : r.getAsJsonArray("messages")) {
            list.add(msg(e.getAsJsonObject()));
         }

         CHATS.put(id, new CopyOnWriteArrayList<>(list));
         changed();
      }).exceptionally(e -> null);
   }

   private static Social.Msg msg(JsonObject m) {
      return new Social.Msg(
         m.get("id").getAsString(), UUID.fromString(m.get("from").getAsString()), m.get("at").getAsLong(), m.has("text") ? m.get("text").getAsString() : "", null
      );
   }

   private static void add(String group, Social.Msg m) {
      List<Social.Msg> list = CHATS.computeIfAbsent(group, k -> new CopyOnWriteArrayList<>());
      if (list.stream().noneMatch(x -> x.id().equals(m.id()))) {
         list.add(m);
      }
   }

   private static GroupInfo parseGroup(JsonObject g) {
      List<Member> members = new ArrayList<>();
      for (JsonElement me : g.getAsJsonArray("members")) {
         JsonObject m = me.getAsJsonObject();
         members.add(new Member(
            UUID.fromString(m.get("uuid").getAsString()), m.get("name").getAsString(), m.get("online").getAsBoolean(), m.has("status") ? m.get("status").getAsString() : ""
         ));
      }

      List<Invited> invited = new ArrayList<>();
      if (g.has("invited")) {
         for (JsonElement ie : g.getAsJsonArray("invited")) {
            JsonObject m = ie.getAsJsonObject();
            invited.add(new Invited(UUID.fromString(m.get("uuid").getAsString()), m.get("name").getAsString()));
         }
      }

      return new GroupInfo(g.get("id").getAsString(), g.get("name").getAsString(), UUID.fromString(g.get("owner").getAsString()), List.copyOf(members), List.copyOf(invited));
   }

   private static void takeState(JsonObject r) {
      List<GroupInfo> gs = new ArrayList<>();
      for (JsonElement e : r.getAsJsonArray("groups")) {
         gs.add(parseGroup(e.getAsJsonObject()));
      }

      List<Invite> is = new ArrayList<>();
      for (JsonElement e : r.getAsJsonArray("invites")) {
         JsonObject i = e.getAsJsonObject();
         is.add(new Invite(i.get("id").getAsString(), i.get("name").getAsString(), i.has("from_name") ? i.get("from_name").getAsString() : "", i.has("members") ? i.get("members").getAsInt() : 0));
      }

      // Chats of groups you left are dropped.
      CHATS.keySet().removeIf(id -> gs.stream().noneMatch(g -> g.id().equals(id)));
      UNREAD.keySet().removeIf(id -> gs.stream().noneMatch(g -> g.id().equals(id)));
      groups = List.copyOf(gs);
      invites = List.copyOf(is);
      loaded = true;
      problem = null;
      changed();
   }

   private static void changed() {
      // The menu draws these lists every frame; nothing else listens yet.
   }

   /** A group event from Social's poll. */
   static void handle(JsonObject e) {
      String type = e.get("type").getAsString();
      switch (type) {
         case "group_message" -> {
            String id = e.get("group").getAsString();
            Social.Msg m = msg(e.getAsJsonObject("msg"));
            add(id, m);
            UUID me = Minecraft.getInstance().getUser().getProfileId();
            if (!m.from().equals(me) && !id.equals(viewing)) {
               UNREAD.merge(id, 1, Integer::sum);
               String group = e.has("group_name") ? e.get("group_name").getAsString() : "Group";
               Social.notify(e.get("name").getAsString() + " · " + group, m.text(), true);
            }

            changed();
         }
         case "group_invite" -> {
            Social.notify(
               "Group invite",
               e.get("name").getAsString() + " invites you to \"" + e.get("group_name").getAsString() + "\" — open Astra (" + AstraClient.openKeyName() + ") → Social → Groups",
               Effects.notifyRequests
            );
            refresh();
         }
         case "group_joined" -> {
            Social.notify(e.get("group_name").getAsString(), e.get("name").getAsString() + " joined the group", Effects.notifyRequests);
            refresh();
         }
         default -> refresh();
      }
   }
}
