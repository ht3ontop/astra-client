package com.astra.studio.online;

import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import com.astra.studio.ui.Theme;
import com.astra.studio.view.RoleSign;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.client.renderer.PlayerSkinRenderCache.RenderInfo;

public final class OnlineList {
   private static final long REFRESH = 15000L;
   private static final boolean TEST = System.getProperty("astrax.devshot") != null;
   private static final Map<UUID, OnlineList.Lookup> LOOKUPS = new HashMap<>();
   private static final Map<UUID, String> TEST_NAMES = new HashMap<>();
   private static volatile List<UUID> world = List.of();
   private static volatile Map<UUID, String> names = Map.of();
   private static volatile Map<UUID, OnlineList.Role> roles;
   private static volatile OnlineList.Role member;
   private static volatile Map<UUID, Integer> tiers = Map.of();
   private static volatile boolean busy;
   private static volatile boolean failed;
   private static volatile boolean loaded;
   private static long askedAt;
   private static long nextLookup;
   private static final Comparator<OnlineList.Person> ORDER = Comparator.<OnlineList.Person, Boolean>comparing(p -> !p.you())
      .thenComparing(p -> p.role() == null ? 99 : p.role().rank())
      .thenComparing(p -> p.name() == null || p.name().isEmpty())
      .thenComparing(p -> p.name() == null ? "" : p.name(), String.CASE_INSENSITIVE_ORDER);

   private OnlineList() {
   }

   public static void refresh() {
      long now = Util.getMillis();
      if (!TEST && !busy && (askedAt == 0L || now - askedAt >= 15000L)) {
         askedAt = now;
         busy = true;
         OnlineCosmetics.fetchOnline(o -> {
            if (o != null) {
               take(o);
               loaded = true;
            }

            failed = o == null;
            busy = false;
         });
      }
   }

   private static void take(OnlineCosmetics.Online o) {
      Map<UUID, OnlineList.Role> map = null;
      if (o.roles() != null) {
         map = new HashMap<>();

         for (Entry<UUID, DiscordLink.Role> e : o.roles().entrySet()) {
            int rank = o.order().indexOf(e.getValue().name());
            OnlineList.Role r = role(e.getValue(), rank < 0 ? 98 : rank);
            if (r != null) {
               map.put(e.getKey(), r);
            }
         }
      }

      member = o.member() == null ? null : role(o.member(), 99);
      roles = map;
      names = o.names();
      tiers = o.tiers();
      world = o.ids();
   }

   static OnlineList.Role role(DiscordLink.Role r, int rank) {
      String name = RoleSign.clean(r.name());
      if (name.isEmpty()) {
         return null;
      } else {
         int c = r.color() < 0 ? -5590336 : readable(r.color());
         return new OnlineList.Role(name, c, r.color2() < 0 ? c : readable(r.color2()), rank);
      }
   }

   private static int readable(int c) {
      int out = 0xFF000000 | c;

      for (int i = 0; i < 6 && 0.299 * (out >> 16 & 0xFF) + 0.587 * (out >> 8 & 0xFF) + 0.114 * (out & 0xFF) < 95.0; i++) {
         out = Theme.lerpColor(out, -1, 0.15F);
      }

      return out;
   }

   private static OnlineList.Role roleOf(UUID id) {
      Map<UUID, OnlineList.Role> map = roles;
      return map == null ? null : map.getOrDefault(id, member);
   }

   public static int tier(OnlineList.Person p) {
      if (p.you() && DiscordLink.has(32)) {
         return DiscordLink.has(16) ? 1 : 2;
      } else {
         return tiers.getOrDefault(p.id(), 0);
      }
   }

   public static boolean loading() {
      return !loaded && !failed;
   }

   public static boolean failed() {
      return failed;
   }

   public static List<OnlineList.Person> here() {
      Minecraft mc = Minecraft.getInstance();
      List<OnlineList.Person> out = new ArrayList<>();
      if (mc.getConnection() != null && mc.player != null) {
         Set<UUID> known = new HashSet<>(world);
         UUID me = mc.player.getUUID();
         if (OnlineCosmetics.connected()) {
            out.add(new OnlineList.Person(me, mc.getUser().getName(), mc.player.getSkin(), true, true, roleOf(me)));
         }

         for (PlayerInfo i : mc.getConnection().getOnlinePlayers()) {
            UUID id = i.getProfile().id();
            if (id != null && !id.equals(me) && (OnlineCosmetics.of(id) != null || known.contains(id))) {
               out.add(new OnlineList.Person(id, i.getProfile().name(), i.getSkin(), true, false, roleOf(id)));
            }
         }

         out.sort(ORDER);
         return out;
      } else {
         return out;
      }
   }

   public static List<OnlineList.Person> everyone(List<OnlineList.Person> here) {
      Map<UUID, OnlineList.Person> all = new LinkedHashMap<>();

      for (OnlineList.Person p : here) {
         all.put(p.id(), p);
      }

      for (UUID id : world) {
         if (!all.containsKey(id)) {
            all.put(id, look(id));
         }
      }

      List<OnlineList.Person> out = new ArrayList<>(all.values());
      out.sort(ORDER);
      return out;
   }

   public static OnlineList.Person person(UUID id) {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && id.equals(mc.getUser().getProfileId())
         ? new OnlineList.Person(id, mc.getUser().getName(), mc.player.getSkin(), true, true, roleOf(id))
         : resolve(id);
   }

   private static OnlineList.Person resolve(UUID id) {
      if (!TEST && !LOOKUPS.containsKey(id)) {
         start(id);
      }

      return look(id);
   }

   public static void load(List<OnlineList.Person> shown, List<OnlineList.Person> all) {
      if (!TEST && Util.getMillis() >= nextLookup) {
         for (List<OnlineList.Person> part : List.of(shown, all)) {
            for (OnlineList.Person p : part) {
               if (!p.here() && !LOOKUPS.containsKey(p.id())) {
                  start(p.id());
                  return;
               }
            }
         }
      }
   }

   private static void start(UUID id) {
      long now = Util.getMillis();
      if (now >= nextLookup) {
         nextLookup = now + (LOOKUPS.size() < 90 ? 40 : 500);

         CompletableFuture<Optional<RenderInfo>> f;
         try {
            f = Minecraft.getInstance().playerSkinRenderCache().lookup(ResolvableProfile.createUnresolved(id));
         } catch (Throwable var5) {
            f = CompletableFuture.completedFuture(Optional.empty());
         }

         LOOKUPS.put(id, new OnlineList.Lookup(f, now));
      }
   }

   private static OnlineList.Person look(UUID id) {
      PlayerSkin fallback = DefaultPlayerSkin.get(id);
      String name = names.get(id);
      if (TEST) {
         return new OnlineList.Person(id, TEST_NAMES.getOrDefault(id, name), fallback, false, false, roleOf(id));
      } else {
         OnlineList.Lookup l = LOOKUPS.get(id);
         if (l != null && l.result().isDone()) {
            Optional<RenderInfo> info = l.result().isCompletedExceptionally() ? Optional.empty() : l.result().getNow(Optional.empty());
            String fresh = info.<String>map(i -> i.gameProfile().name()).orElse("");
            if (fresh != null && !fresh.isEmpty()) {
               return new OnlineList.Person(id, fresh, info.get().playerSkin(), false, false, roleOf(id));
            } else {
               if (Util.getMillis() - l.at() > 60000L) {
                  LOOKUPS.remove(id);
               }

               return new OnlineList.Person(id, name == null ? "" : name, fallback, false, false, roleOf(id));
            }
         } else {
            return new OnlineList.Person(id, name, fallback, false, false, roleOf(id));
         }
      }
   }

   public static void forTest(Map<UUID, String> people) {
      TEST_NAMES.clear();
      TEST_NAMES.putAll(people);
      world = List.copyOf(people.keySet());
      loaded = !people.isEmpty();
      roles = null;
   }

   public static void serverForTest(String json) {
      TEST_NAMES.clear();
      take(OnlineCosmetics.readOnline(JsonParser.parseString(json).getAsJsonObject()));
      loaded = true;
   }

   public static void rolesForTest(Map<UUID, DiscordLink.Role> given, int memberColor, String... order) {
      take(new OnlineCosmetics.Online(world, names, given, new DiscordLink.Role("", "Member", memberColor, -1), List.of(order), Map.of()));
   }

   private record Lookup(CompletableFuture<Optional<RenderInfo>> result, long at) {
   }

   public record Person(UUID id, String name, PlayerSkin skin, boolean here, boolean you, OnlineList.Role role) {
   }

   public record Role(String name, int color, int color2, int rank) {
   }
}
