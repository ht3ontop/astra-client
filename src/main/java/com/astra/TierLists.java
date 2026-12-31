package com.astra;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;

/**
 * Two PvP tier lists next to player names, rebuilt from how the mods behave (their code is GPL / MPL,
 * nothing taken):
 * <ul>
 * <li><b>Tier Tagger</b> (MCTiers, https://mctiers.net/api): "[icon]HT3 | Name" in front of the name.</li>
 * <li><b>Tiers</b> (PvPTiers, https://pvptiers.com/api): "Name | [icon]HT3" after the name.</li>
 * </ul>
 * Looked up once per player (online UUIDs only) and kept for the session.
 */
public final class TierLists {
   public record Ranking(int tier, int pos, Integer peakTier, Integer peakPos, boolean retired) {
      int score() {
         return this.tier * 2 + this.pos;
      }

      String label() {
         if (this.retired && this.peakTier != null && this.peakPos != null) {
            return "R" + (this.peakPos == 0 ? "HT" : "LT") + this.peakTier;
         }

         return (this.retired ? "R" : "") + (this.pos == 0 ? "HT" : "LT") + this.tier;
      }

      String peakLabel() {
         return this.peakTier == null ? null : (this.peakPos != null && this.peakPos == 0 ? "HT" : "LT") + this.peakTier;
      }
   }

   public record Profile(Map<String, Ranking> rankings, String region, int points, int overall) {
   }

   /** A list: where it lives and what came back. */
   public static final class Source {
      final String name;
      final String base;
      final boolean pvptiers;
      final Map<UUID, Profile> cache = new ConcurrentHashMap<>();
      final Map<UUID, Boolean> asked = new ConcurrentHashMap<>();

      /** Game test: a known profile without asking the web. */
      public void putForTest(UUID id, Profile p) {
         this.cache.put(id, p);
         this.asked.put(id, Boolean.TRUE);
      }

      Source(String name, String base, boolean pvptiers) {
         this.name = name;
         this.base = base;
         this.pvptiers = pvptiers;
      }
   }

   public static final Source MCTIERS = new Source("MCTiers", "https://mctiers.net/api", false);
   public static final Source PVPTIERS = new Source("PvPTiers", "https://pvptiers.com/api", true);
   /** Tier Tagger's second list (its "Tierlist" setting). */
   public static final Source SUBTIERS = new Source("SubTiers", "https://subtiers.net/api", false);
   public static final String[] TAGGER_LISTS = {"MCTiers", "SubTiers"};

   /** The list Tier Tagger shows (MCTiers or SubTiers). */
   public static Source taggerSource() {
      return Effects.tierTaggerList == 1 ? SUBTIERS : MCTIERS;
   }

   public static List<Mode> taggerModes() {
      return Effects.tierTaggerList == 1 ? SUBTIERS_MODES : MCTIERS_MODES;
   }

   /** A player's profile on a list: PvPTiers wants the UUID without dashes (with them it answers 400). */
   static String profileUrl(Source s, UUID id) {
      return s.pvptiers ? s.base + "/profile/" + id.toString().replace("-", "") : s.base + "/v2/profile/" + id;
   }

   public static String profileUrlForTest(Source s, UUID id) {
      return profileUrl(s, id);
   }

   /** Search by name on the list itself (like the mods) - no Mojang lookup. */
   static String byNameUrl(Source s, String name) {
      return s.pvptiers ? s.base + "/search_profile/" + name : s.base + "/v2/profile/by-name/" + name;
   }

   /** Game modes: id, title, icon slot (0 axe … 7 vanilla/crystal), colour. */
   public record Mode(String id, String title, int icon, int colour) {
      /** The icon in the chosen style (font astra:tiermodes: Classic E050, MCTiers E030, Minecraft items E040). */
      public String glyph() {
         int base = Effects.tierIconStyle == 1 ? 0xE030 : Effects.tierIconStyle == 2 ? 0xE040 : Effects.tierIconStyle == 3 ? 0xE060 : 0xE050;
         return String.valueOf((char)(base + this.icon));
      }

      /** The icon as text; the Minecraft-style potion is the red liquid with the bottle drawn over it. */
      public MutableComponent iconText() {
         Style font = com.astra.compat.Gui.font(Style.EMPTY, ICON_FONT);
         if (this.icon < 0) {
            return Component.empty();
         }

         if (Effects.tierIconStyle == 2 && this.icon == 3) {
            return Component.empty().append(Component.literal("").setStyle(font.withColor(0xF82423)))
               .append(Component.literal("").setStyle(font.withColor(0xFFFFFF)));
         }

         return Component.literal(this.glyph()).setStyle(font.withColor(0xFFFFFF));
      }
   }

   public static final String[] ICON_STYLES = {"Classic", "MCTiers", "Minecraft", "PvPTiers"};
   public static final List<Mode> MCTIERS_MODES = List.of(
      new Mode("vanilla", "Vanilla", 7, 0xFF55FF), new Mode("uhc", "UHC", 6, 0xFF5555), new Mode("pot", "Pot", 3, 0xFF0000),
      new Mode("nethop", "Netherite OP", 2, 0x7D4A40), new Mode("smp", "SMP", 4, 0xECCB45), new Mode("sword", "Sword", 5, 0xA4FDF0),
      new Mode("axe", "Axe", 0, 0x55FF55), new Mode("mace", "Mace", 1, 0xAAAAAA));
   public static final List<Mode> PVPTIERS_MODES = List.of(
      new Mode("crystal", "Crystal", 7, 0xD38CFF), new Mode("sword", "Sword", 5, 0xA4FDF0), new Mode("uhc", "UHC", 6, 0xFF5555),
      new Mode("pot", "Pot", 3, 0xFF0000), new Mode("neth_pot", "Neth Pot", 2, 0x7D4A40), new Mode("smp", "SMP", 4, 0xECCB45),
      new Mode("axe", "Axe", 0, 0x55FF55), new Mode("mace", "Mace", 1, 0xAAAAAA));
   /** SubTiers' modes (no icons in Astra's icon font). */
   public static final List<Mode> SUBTIERS_MODES = List.of(
      new Mode("minecart", "Minecart", -1, 0xDB441A), new Mode("diamond_survival", "Dia SMP", -1, 0x8E8A8C), new Mode("og_vanilla", "OG Vanilla", -1, 0xEAB650),
      new Mode("bed", "Bed", -1, 0xB22E29), new Mode("bow", "Bow", -1, 0x92735D), new Mode("creeper", "Creeper", -1, 0x68BF86),
      new Mode("debuff", "Debuff", -1, 0xECCB45), new Mode("dia_crystal", "Dia Crystal", -1, 0xFC54FC), new Mode("elytra", "Elytra", -1, 0x7474B4),
      new Mode("manhunt", "Manhunt", -1, 0x9E9E9E), new Mode("speed", "Speed", -1, 0x6DC4CD), new Mode("trident", "Trident", -1, 0x42957E));
   public static final String[] TAGGER_HIGHEST = {"Never", "If not ranked", "Always"};
   public static final String[] TIERS_DISPLAY = {"Highest", "Selected", "Adaptive highest"};

   private static final Identifier ICON_FONT = Identifier.fromNamespaceAndPath("astra", "tiermodes");

   private TierLists() {
   }

   public static boolean taggerOn() {
      return Effects.tierTagger && !MiniMods.installed("tier-tagger");
   }

   public static boolean tiersOn() {
      return Effects.tiers && !MiniMods.installed("tiers");
   }

   // --- colours (as the mods use them) ----------------------------------------------------------------

   /** Tier Tagger's colours. */
   static int taggerColour(Ranking r) {
      if (r.retired()) {
         return 0xA2D6FF;
      }

      return switch (r.label()) {
         case "HT1" -> 0xE8BA3A;
         case "LT1" -> 0xD5B355;
         case "HT2" -> 0xC4D3E7;
         case "LT2" -> 0xA0A7B2;
         case "HT3" -> 0xF89F5A;
         case "LT3" -> 0xC67B42;
         case "HT4" -> 0x81749A;
         case "LT4", "LT5" -> 0x655B79;
         case "HT5" -> 0x8F82A8;
         default -> 0xD3D3D3;
      };
   }

   /** Tiers' "classic" colours. */
   static int tiersColour(Ranking r) {
      if (r.retired()) {
         return 0x1E2634;
      }

      return switch (r.label()) {
         case "HT1" -> 0xFF0000;
         case "LT1" -> 0xFFB6C1;
         case "HT2" -> 0xFFA500;
         case "LT2" -> 0xFFE4B5;
         case "HT3" -> 0xDAA520;
         case "LT3" -> 0xEEE8AA;
         case "HT4" -> 0x006400;
         case "LT4" -> 0x90EE90;
         case "HT5" -> 0x808080;
         default -> 0xD3D3D3;
      };
   }

   // --- looking players up ----------------------------------------------------------------------------

   private static boolean online(UUID id) {
      return id != null && id.version() == 4;
   }

   private static HttpRequest get(String url) {
      return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10L)).header("User-Agent", "Astra Client (tiers)").GET().build();
   }

   /** The cached profile, or null (then a lookup starts in the background). */
   public static Profile profile(Source s, UUID id) {
      // the admin panel's tier spoofs are laid over the real list
      return TierSpoofs.apply(s, id, realProfile(s, id));
   }

   private static Profile realProfile(Source s, UUID id) {
      Profile p = id == null ? null : s.cache.get(id);
      if (p != null || !online(id)) {
         return p;
      }

      if (p == null && s.asked.putIfAbsent(id, Boolean.TRUE) == null) {
         String url = profileUrl(s, id);
         Stats.HTTP.sendAsync(get(url), HttpResponse.BodyHandlers.ofString()).thenAccept(r -> {
            if (r.statusCode() == 200) {
               s.cache.put(id, parse(r.body()));
            } else if (r.statusCode() == 404) {
               s.cache.put(id, new Profile(Map.of(), null, 0, 0));
            } else {
               s.asked.remove(id);
            }
         }).exceptionally(e -> {
            s.asked.remove(id);
            return null;
         });
      }

      return p;
   }

   public static Profile parseForTest(String body) {
      return parse(body);
   }

   static Profile parse(String body) {
      JsonObject o = JsonParser.parseString(body).getAsJsonObject();
      JsonObject rk = o.has("rankings") && o.get("rankings").isJsonObject() ? o.getAsJsonObject("rankings") : o;
      Map<String, Ranking> map = new LinkedHashMap<>();
      for (Map.Entry<String, JsonElement> e : rk.entrySet()) {
         if (!e.getValue().isJsonObject()) {
            continue;
         }

         JsonObject r = e.getValue().getAsJsonObject();
         if (!r.has("tier") || !r.has("pos")) {
            continue;
         }

         map.put(e.getKey(), new Ranking(r.get("tier").getAsInt(), r.get("pos").getAsInt(),
            r.has("peak_tier") && !r.get("peak_tier").isJsonNull() ? r.get("peak_tier").getAsInt() : null,
            r.has("peak_pos") && !r.get("peak_pos").isJsonNull() ? r.get("peak_pos").getAsInt() : null,
            r.has("retired") && r.get("retired").getAsBoolean()));
      }

      return new Profile(map, o.has("region") && !o.get("region").isJsonNull() ? o.get("region").getAsString() : null,
         o.has("points") ? o.get("points").getAsInt() : 0, o.has("overall") ? o.get("overall").getAsInt() : 0);
   }

   /** The ranking to show: the chosen mode, or the best one (rules of each mod). */
   static Map.Entry<String, Ranking> pick(Profile p, String mode, int rule) {
      return pick(p, mode, rule, true);
   }

   static Map.Entry<String, Ranking> pick(Profile p, String mode, int rule, boolean retired) {
      if (p == null || p.rankings().isEmpty()) {
         return null;
      }

      Map.Entry<String, Ranking> best = null;
      for (Map.Entry<String, Ranking> e : p.rankings().entrySet()) {
         if (!retired && e.getValue().retired()) {
            continue;
         }

         if (best == null || e.getValue().score() < best.getValue().score()) {
            best = e;
         }
      }

      Ranking chosen = p.rankings().get(mode);
      if (chosen != null && !retired && chosen.retired()) {
         chosen = null;
      }

      // rule: 0 = only the chosen mode, 1 = chosen, else the best, 2 = always the best
      if (rule == 2) {
         return best;
      }

      if (chosen != null) {
         return Map.entry(mode, chosen);
      }

      return rule == 1 ? best : null;
   }

   /** A mode of any list (Tier Tagger, Tiers, SubTiers), or null. */
   public static Mode anyMode(String id) {
      if (id == null || id.isEmpty()) {
         return null;
      }

      Mode m = mode(MCTIERS_MODES, id);
      if (m == null) {
         m = mode(PVPTIERS_MODES, id);
      }

      return m != null ? m : mode(SUBTIERS_MODES, id);
   }

   private static Mode mode(List<Mode> modes, String id) {
      for (Mode m : modes) {
         if (m.id().equals(id)) {
            return m;
         }
      }

      return null;
   }

   private static MutableComponent badge(Mode m, Ranking r, int colour, boolean icons) {
      MutableComponent out = Component.empty();
      if (icons && m != null) {
         out.append(m.iconText());
      }

      return out.append(Component.literal(r.label()).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(colour))));
   }

   /** Player name with the tiers of both lists (Tier Tagger in front, Tiers behind). */
   public static Component decorate(UUID id, Component name, boolean tab) {
      if (name == null || id == null) {
         return name;
      }

      Component out = name;
      if (taggerOn() && (!tab || Effects.tierTaggerTab)) {
         Map.Entry<String, Ranking> e = pick(profile(taggerSource(), id), Effects.tierTaggerMode, Effects.tierTaggerHighest, Effects.tierTaggerRetired);
         if (e != null) {
            out = Component.empty().append(badge(mode(taggerModes(), e.getKey()), e.getValue(), taggerColour(e.getValue()), Effects.tierTaggerIcons))
               .append(Component.literal(" | ").withStyle(ChatFormatting.GRAY)).append(out);
         }
      }

      if (tiersOn() && (!tab || Effects.tiersTab)) {
         int rule = Effects.tiersDisplay == 0 ? 2 : Effects.tiersDisplay == 1 ? 0 : 1;
         Map.Entry<String, Ranking> e = pick(profile(PVPTIERS, id), Effects.tiersMode, rule);
         if (e != null) {
            int c = tiersColour(e.getValue());
            out = Component.empty().append(out).append(Component.literal(" | ").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(Effects.tiersAdaptiveSeparator ? c : 0xAAAAAA))))
               .append(badge(mode(PVPTIERS_MODES, e.getKey()), e.getValue(), c, Effects.tiersIcons));
         }
      }

      return out;
   }

   /** Chat: the sender's tiers in front of the line (Tier Tagger's "HT3 |", Tiers' "LT2 |"). Null when none. */
   public static Component chatBadges(UUID id) {
      if (id == null) {
         return null;
      }

      MutableComponent out = Component.empty();
      boolean any = false;
      if (taggerOn() && Effects.tierTaggerChat) {
         Map.Entry<String, Ranking> e = pick(profile(taggerSource(), id), Effects.tierTaggerMode, Effects.tierTaggerHighest, Effects.tierTaggerRetired);
         if (e != null) {
            out.append(badge(mode(taggerModes(), e.getKey()), e.getValue(), taggerColour(e.getValue()), Effects.tierTaggerIcons))
               .append(Component.literal(" | ").withStyle(ChatFormatting.GRAY));
            any = true;
         }
      }

      if (tiersOn() && Effects.tiersChat) {
         int rule = Effects.tiersDisplay == 0 ? 2 : Effects.tiersDisplay == 1 ? 0 : 1;
         Map.Entry<String, Ranking> e = pick(profile(PVPTIERS, id), Effects.tiersMode, rule);
         if (e != null) {
            int c = tiersColour(e.getValue());
            out.append(badge(mode(PVPTIERS_MODES, e.getKey()), e.getValue(), c, Effects.tiersIcons))
               .append(Component.literal(" | ").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(Effects.tiersAdaptiveSeparator ? c : 0xAAAAAA))));
            any = true;
         }
      }

      return any ? out : null;
   }

   // --- mode keys (like Tier Tagger's "cycle game mode" key) --------------------------------------------

   private static net.minecraft.client.KeyMapping taggerKey;
   private static net.minecraft.client.KeyMapping tiersKey;

   private static void keys() {
      net.minecraft.client.KeyMapping.Category cat = net.minecraft.client.KeyMapping.Category.register(Identifier.fromNamespaceAndPath("astra", "tiers"));
      taggerKey = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(
         new net.minecraft.client.KeyMapping("key.astra.tiertagger_mode", com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM, com.astra.compat.Keys.NONE, cat));
      tiersKey = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(
         new net.minecraft.client.KeyMapping("key.astra.tiers_mode", com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM, com.astra.compat.Keys.NONE, cat));
      com.astra.SafeTick.end(mc -> {
         while (com.astra.KeyCombo.consumeClick(taggerKey)) {
            if (taggerOn()) {
               Effects.tierTaggerMode = nextMode(taggerModes(), Effects.tierTaggerMode);
               Effects.save();
               shownMode(mc, taggerModes(), Effects.tierTaggerMode);
            }
         }

         while (com.astra.KeyCombo.consumeClick(tiersKey)) {
            if (tiersOn()) {
               Effects.tiersMode = nextMode(PVPTIERS_MODES, Effects.tiersMode);
               Effects.save();
               shownMode(mc, PVPTIERS_MODES, Effects.tiersMode);
            }
         }
      });
   }

   private static void shownMode(Minecraft mc, List<Mode> modes, String id) {
      if (mc.player != null) {
         Mode m = mode(modes, id);
         MutableComponent name = Component.empty();
         if (m != null) {
            name.append(m.iconText()).append(Component.literal(" " + m.title()).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(m.colour()))));
         } else {
            name.append(id);
         }

         mc.player.displayClientMessage(Component.literal("Displayed gamemode: ").append(name), true);
      }
   }

   // --- the chat commands (/tiertagger <player>, /tiers <player>) ---------------------------------------

   static UUID parseUuid(String raw) {
      try {
         return UUID.fromString(raw.contains("-") ? raw : raw.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
      } catch (Exception e) {
         return null;
      }
   }

   /** UUID of a player in the tab list, or null. */
   static UUID onlineUuid(String name) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.getConnection() != null) {
         for (net.minecraft.client.multiplayer.PlayerInfo p : mc.getConnection().getOnlinePlayers()) {
            if (p.getProfile().name().equalsIgnoreCase(name)) {
               return com.astra.compat.Gui.profileId(p);
            }
         }
      }

      return null;
   }

   /** UUID of a name: from the tab list, else the web (Mojang, the same way the mods do it). */
   static java.util.concurrent.CompletableFuture<UUID> uuidOf(String name) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.getConnection() != null) {
         for (net.minecraft.client.multiplayer.PlayerInfo p : mc.getConnection().getOnlinePlayers()) {
            if (p.getProfile().name().equalsIgnoreCase(name)) {
               return java.util.concurrent.CompletableFuture.completedFuture(com.astra.compat.Gui.profileId(p));
            }
         }
      }

      if (!name.matches("^[a-zA-Z0-9_]{3,16}$")) {
         return java.util.concurrent.CompletableFuture.completedFuture(null);
      }

      return Stats.HTTP.sendAsync(get("https://api.mojang.com/users/profiles/minecraft/" + name), HttpResponse.BodyHandlers.ofString()).thenApply(r -> {
         if (r.statusCode() != 200) {
            return null;
         }

         String raw = JsonParser.parseString(r.body()).getAsJsonObject().get("id").getAsString();
         return UUID.fromString(raw.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
      }).exceptionally(e -> null);
   }

   /** Result of a lookup: the player's UUID (null = not found), the profile, or an error text. */
   public interface Lookup {
      void done(UUID id, Profile profile, String error);
   }

   /** /tiers and /tiertagger: the profile screen. */
   public static void print(Source s, String name) {
      com.astra.gui.TierProfileScreen.open(s, name);
   }

   /** Looks a player up by name (fresh, not from the cache); the callback runs on the client thread. */
   public static void lookup(Source s, String name, Lookup cb) {
      Minecraft mc = Minecraft.getInstance();
      UUID online = onlineUuid(name);
      if (online == null) {
         // Not on this server: ask the list by name (like the mods), not Mojang.
         if (!name.matches("^[a-zA-Z0-9_]{1,16}$")) {
            cb.done(null, null, "Could not find player " + name);
            return;
         }

         Stats.HTTP.sendAsync(get(byNameUrl(s, name)), HttpResponse.BodyHandlers.ofString()).thenAccept(r -> mc.execute(() -> {
            if (r.statusCode() != 200) {
               cb.done(null, null, "Could not find player " + name);
               return;
            }

            JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
            UUID id = o.has("uuid") ? parseUuid(o.get("uuid").getAsString()) : null;
            Profile p = parse(r.body());
            if (id != null) {
               s.cache.put(id, p);
               s.asked.put(id, Boolean.TRUE);
            }

            cb.done(id, TierSpoofs.applyByName(s, name, p), id == null ? "Could not find player " + name : null);
         })).exceptionally(e -> {
            mc.execute(() -> cb.done(null, null, "Could not reach " + s.name));
            return null;
         });
         return;
      }

      java.util.concurrent.CompletableFuture.completedFuture(online).thenAccept(id -> {
         String url = profileUrl(s, id);
         Stats.HTTP.sendAsync(get(url), HttpResponse.BodyHandlers.ofString()).thenAccept(r -> mc.execute(() -> {
            Profile p = r.statusCode() == 200 ? parse(r.body()) : new Profile(Map.of(), null, 0, 0);
            s.cache.put(id, p);
            s.asked.put(id, Boolean.TRUE);
            cb.done(id, TierSpoofs.applyByName(s, name, p), null);
         })).exceptionally(e -> {
            mc.execute(() -> cb.done(id, null, "Could not reach " + s.name));
            return null;
         });
      });
   }

   /** Rankings best first. */
   public static List<Map.Entry<String, Ranking>> sorted(Profile p) {
      List<Map.Entry<String, Ranking>> list = new ArrayList<>(p.rankings().entrySet());
      list.sort((x, y) -> Integer.compare(x.getValue().score() + (x.getValue().retired() ? 100 : 0), y.getValue().score() + (y.getValue().retired() ? 100 : 0)));
      return list;
   }

   /** "[icon] Vanilla: HT1" like the tier mods' profile. */
   public static Component rankingLine(Source s, String modeId, Ranking rk) {
      Mode m = mode(s.pvptiers ? PVPTIERS_MODES : MCTIERS_MODES, modeId);
      MutableComponent line = Component.empty();
      if (m != null) {
         line.append(m.iconText()).append(" ");
      }

      line.append(Component.literal(m != null ? m.title() : modeId).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(m != null ? m.colour() : 0xFFFFFF))))
         .append(Component.literal(": ").withStyle(ChatFormatting.WHITE))
         .append(Component.literal(rk.label()).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(s.pvptiers ? tiersColour(rk) : taggerColour(rk)))));
      String peak = rk.peakLabel();
      if (peak != null && rk.peakTier() * 2 + (rk.peakPos() == null ? 1 : rk.peakPos()) < rk.score()) {
         line.append(Component.literal(" (peak " + peak + ")").withStyle(ChatFormatting.GRAY));
      }

      return line;
   }

   private static void say(Component c) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         mc.player.displayClientMessage(c, false);
      }
   }

   /** Chat commands /tiertagger <player> and /tiers <player> (like the mods), and the mode-cycle keys. */
   public static void register() {
      keys();
      net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
         dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("tiertagger")
            .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument("player", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(c -> {
               if (MiniMods.installed("tier-tagger")) {
                  return 0;
               }

               print(taggerSource(), com.mojang.brigadier.arguments.StringArgumentType.getString(c, "player"));
               return 1;
            })));
         dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("tiers")
            .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument("player", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(c -> {
               if (MiniMods.installed("tiers")) {
                  return 0;
               }

               print(PVPTIERS, com.mojang.brigadier.arguments.StringArgumentType.getString(c, "player"));
               return 1;
            })));
      });
   }

   public static String[] titles(List<Mode> modes) {
      return modes.stream().map(Mode::title).toArray(String[]::new);
   }

   public static int index(List<Mode> modes, String id) {
      for (int i = 0; i < modes.size(); i++) {
         if (modes.get(i).id().equals(id)) {
            return i;
         }
      }

      return 0;
   }

   /** Next game mode in the list (the settings' "Mode" button). */
   public static String nextMode(List<Mode> modes, String id) {
      for (int i = 0; i < modes.size(); i++) {
         if (modes.get(i).id().equals(id)) {
            return modes.get((i + 1) % modes.size()).id();
         }
      }

      return modes.get(0).id();
   }

   public static String modeTitle(List<Mode> modes, String id) {
      Mode m = mode(modes, id);
      return m == null ? id.toUpperCase(Locale.ROOT) : m.title();
   }
}
