package com.astra.disguise;

import com.astra.AstraClient;
import com.astra.Effects;
import com.astra.MiniMods;
import com.astra.TierLists;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

/**
 * Name &amp; Skin Changer module: on your screen only, give another player (or yourself) a different name,
 * skin, armour trims and a made-up tier - for videos and screenshots. Rebuilt from how the
 * NameSkinChanger mod behaves (its code is All Rights Reserved, nothing taken): saved profiles, applied to the
 * nearest player by key / command, or to a picked player in the editor.
 */
public final class Disguises {
   public static final String[] TIERS = {"None", "HT1", "LT1", "HT2", "LT2", "HT3", "LT3", "HT4", "LT4", "HT5", "LT5"};
   public static final String[] TAGGER_STYLES = {"Tagger", "PvPTiers"};
   public static final String[] COLOUR_STYLES = {"Tagger", "PvPTiers", "McPvP"};
   public static final String[] DIVIDERS = {"Tier Tagger ( | )", "McPvP Club ( ● )"};

   /** A saved profile (what the editor shows). */
   public static final class Profile {
      public String id = UUID.randomUUID().toString();
      public String saveName = "";
      /** The new name, &amp;-colour codes allowed ("&6Robot"). Empty: keep the name. */
      public String name = "";
      /** Whose skin to wear (a Minecraft name). Empty: keep the skin. */
      public String skin = "";
      public String tier = "";
      public String mode = "";
      public boolean showIcon = true;
      public boolean colourIcon = true;
      /** 0 Tier Tagger ("[icon]HT1 | Name"), 1 PvPTiers ("[icon] HT1 | Name"). */
      public int taggerStyle;
      public int colourStyle;
      public int divider;
      public String trimMaterial = "";
      public String trimPattern = "";
      /** Key slot 1-24 (Controls › Name & Skin Changer), 0 = none. */
      public int slot;

      public String title() {
         if (!this.saveName.isBlank()) {
            return this.saveName;
         }

         return !this.name.isBlank() ? Component.literal(this.name.replaceAll("&[0-9a-fk-orA-FK-OR]", "")).getString() : "Profile";
      }

      public Profile copy() {
         Profile p = GSON.fromJson(GSON.toJson(this), Profile.class);
         p.id = UUID.randomUUID().toString();
         return p;
      }
   }

   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final List<Profile> PROFILES = new ArrayList<>();
   private static boolean loaded;
   /** Player -> the profile on them (only on this screen). */
   private static final Map<UUID, Profile> ON = new ConcurrentHashMap<>();

   private Disguises() {
   }

   public static boolean enabled() {
      return Effects.nameSkinChanger && !MiniMods.installed("nameskinchanger");
   }

   // --- profiles ---------------------------------------------------------------------------------------

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("name_skin_profiles.json");
   }

   public static synchronized List<Profile> profiles() {
      if (!loaded) {
         loaded = true;
         try {
            if (Files.isRegularFile(file())) {
               List<Profile> list = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), new TypeToken<List<Profile>>() {}.getType());
               if (list != null) {
                  PROFILES.addAll(list);
               }
            }
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't read the Name & Skin Changer profiles: {}", e.toString());
         }
      }

      return PROFILES;
   }

   /** Saved in the background (never on the game thread - slow disks froze the game). */
   public static synchronized void save() {
      String json = GSON.toJson(profiles());
      Thread t = new Thread(() -> {
         try {
            Files.createDirectories(file().getParent());
            com.astra.AtomicIo.writeString(file(), json, StandardCharsets.UTF_8);
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't save the Name & Skin Changer profiles: {}", e.toString());
         }
      }, "Astra name & skin save");
      t.start();
   }

   public static Profile bySlot(int slot) {
      for (Profile p : profiles()) {
         if (p.slot == slot) {
            return p;
         }
      }

      return null;
   }

   // --- who wears what ----------------------------------------------------------------------------------

   public static void apply(UUID who, Profile p) {
      if (who != null && p != null) {
         ON.put(who, p);
      }
   }

   public static void clear(UUID who) {
      if (who != null) {
         ON.remove(who);
      }
   }

   public static void clearAll() {
      ON.clear();
   }

   public static Profile on(UUID who) {
      return who == null || !enabled() ? null : ON.get(who);
   }

   public static Map<UUID, Profile> applied() {
      return java.util.Collections.unmodifiableMap(ON);
   }

   /** The nearest other player around you (like the mod), or null. */
   public static AbstractClientPlayer nearestOther(Minecraft mc) {
      if (mc.player == null || mc.level == null) {
         return null;
      }

      AbstractClientPlayer best = null;
      double bestD = Double.MAX_VALUE;
      for (AbstractClientPlayer p : mc.level.players()) {
         if (p != mc.player) {
            double d = mc.player.distanceToSqr(p);
            if (d < bestD) {
               bestD = d;
               best = p;
            }
         }
      }

      return best;
   }

   // --- names -------------------------------------------------------------------------------------------

   /** "&6Ro&lbot" with Minecraft colour codes. */
   public static MutableComponent parse(String raw) {
      MutableComponent out = Component.empty();
      Style style = Style.EMPTY;
      StringBuilder run = new StringBuilder();
      for (int i = 0; i < raw.length(); i++) {
         char c = raw.charAt(i);
         if ((c == '&' || c == '§') && i + 1 < raw.length()) {
            ChatFormatting f = ChatFormatting.getByCode(Character.toLowerCase(raw.charAt(i + 1)));
            if (f != null) {
               if (run.length() > 0) {
                  out.append(Component.literal(run.toString()).setStyle(style));
                  run.setLength(0);
               }

               style = f == ChatFormatting.RESET ? Style.EMPTY : com.astra.compat.Fmt.isColor(f) ? Style.EMPTY.applyFormat(f) : style.applyFormat(f);
               i++;
               continue;
            }
         }

         run.append(c);
      }

      if (run.length() > 0) {
         out.append(Component.literal(run.toString()).setStyle(style));
      }

      return out;
   }

   /** The name part of a profile (or the real one when the profile keeps it). */
   public static Component nameOf(Profile p, Component real) {
      return p.name.isBlank() ? real : parse(p.name);
   }

   /** Name with the made-up tier, like the tier mods draw it. */
   public static Component displayName(Profile p, Component real) {
      Component name = nameOf(p, real);
      Component tier = tierText(p);
      if (tier == null) {
         return name;
      }

      int colour = tierColour(p.tier, p.colourStyle);
      MutableComponent out = Component.empty().append(tier);
      if (p.divider == 1) {
         out.append(Component.literal(" ● ").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(colour))));
      } else {
         out.append(Component.literal(" | ").withStyle(ChatFormatting.GRAY));
      }

      return out.append(name);
   }

   /** "[icon]HT1" in the chosen colours, or null without a tier. */
   public static Component tierText(Profile p) {
      String tier = p.tier == null ? "" : p.tier.trim().toUpperCase(Locale.ROOT);
      if (tier.isEmpty() || tier.equals("NONE")) {
         return null;
      }

      int colour = tierColour(tier, p.colourStyle);
      MutableComponent out = Component.empty();
      TierLists.Mode m = TierLists.anyMode(p.mode);
      if (p.showIcon && m != null) {
         MutableComponent icon = m.iconText().copy();
         if (p.colourIcon) {
            icon = Component.empty().append(icon).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(m.colour())));
         }

         out.append(icon);
         if (p.taggerStyle == 1) {
            out.append(" ");
         }
      }

      return out.append(Component.literal(tier).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(colour))));
   }

   /** Tier colours of the three palettes (Tier Tagger, PvPTiers, McPvP Club). */
   public static int tierColour(String tier, int style) {
      String t = tier == null ? "" : tier.toUpperCase(Locale.ROOT);
      return switch (style) {
         case 1 -> switch (t) {
            case "HT1", "LT1" -> 0xF5CD4D;
            case "HT2", "LT2" -> 0xBFCDD6;
            case "HT3", "LT3" -> 0xB06353;
            case "HT4", "LT4" -> 0xA0323D;
            case "HT5", "LT5" -> 0xBCBBC1;
            default -> 0xD3D3D3;
         };
         case 2 -> switch (t) {
            case "HT1" -> 0xF3BE32;
            case "LT1" -> 0xD2B054;
            case "HT2" -> 0xC4D3E7;
            case "LT2" -> 0x706E6E;
            case "HT3" -> 0xDA824C;
            case "LT3" -> 0xB87333;
            case "HT4" -> 0x81749A;
            case "LT4", "LT5" -> 0x655B79;
            case "HT5" -> 0x8F82A8;
            default -> 0xD3D3D3;
         };
         default -> switch (t) {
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
      };
   }

   /** Player name -> the profile on them (for chat, death messages...). */
   private static Map<String, Profile> byName() {
      Minecraft mc = Minecraft.getInstance();
      Map<String, Profile> out = new java.util.HashMap<>();
      if (mc.getConnection() == null || ON.isEmpty() || !enabled()) {
         return out;
      }

      for (Map.Entry<UUID, Profile> e : ON.entrySet()) {
         var info = mc.getConnection().getPlayerInfo(e.getKey());
         if (info != null && !e.getValue().name.isBlank()) {
            out.put(info.getProfile().name(), e.getValue());
         }
      }

      return out;
   }

   /** Chat / system messages: the real names of disguised players are swapped for their new ones (styles kept). */
   public static Component rewrite(Component msg) {
      Map<String, Profile> names = byName();
      if (names.isEmpty() || msg == null) {
         return msg;
      }

      String plain = msg.getString();
      boolean any = false;
      for (String n : names.keySet()) {
         if (plain.contains(n)) {
            any = true;
            break;
         }
      }

      if (!any) {
         return msg;
      }

      MutableComponent out = Component.empty();
      msg.visit((style, text) -> {
         int i = 0;
         while (i < text.length()) {
            int at = -1;
            String hit = null;
            for (String n : names.keySet()) {
               int j = text.indexOf(n, i);
               if (j >= 0 && (at < 0 || j < at)) {
                  at = j;
                  hit = n;
               }
            }

            if (hit == null) {
               out.append(Component.literal(text.substring(i)).setStyle(style));
               break;
            }

            if (at > i) {
               out.append(Component.literal(text.substring(i, at)).setStyle(style));
            }

            out.append(Component.empty().setStyle(style).append(parse(names.get(hit).name)));
            i = at + hit.length();
         }

         return java.util.Optional.empty();
      }, Style.EMPTY);
      return out;
   }

   // --- skins and trims ---------------------------------------------------------------------------------

   /** The skin texture to wear, or null (not changed / still loading). */
   public static net.minecraft.world.entity.player.PlayerSkin skin(UUID who, net.minecraft.world.entity.player.PlayerSkin real) {
      Profile p = on(who);
      if (p == null || p.skin.isBlank() || real == null) {
         return real;
      }

      net.minecraft.resources.Identifier tex = com.astra.MiniMeFeature.skinTexture(p.skin.trim());
      if (tex == null) {
         return real;
      }

      boolean slim = com.astra.MiniMeFeature.skinSlim(p.skin.trim());
      return new net.minecraft.world.entity.player.PlayerSkin(new net.minecraft.core.ClientAsset.ResourceTexture(tex, tex), real.cape(), real.elytra(),
         slim ? net.minecraft.world.entity.player.PlayerModelType.SLIM : net.minecraft.world.entity.player.PlayerModelType.WIDE, false);
   }

   /** Armour trims of the profile on a player (while their render state is filled). */
   public static void trims(UUID who, net.minecraft.client.renderer.entity.state.HumanoidRenderState state) {
      Profile p = on(who);
      if (p == null || p.trimPattern.isBlank() || p.trimMaterial.isBlank()) {
         return;
      }

      state.headEquipment = trimmed(state.headEquipment, p);
      state.chestEquipment = trimmed(state.chestEquipment, p);
      state.legsEquipment = trimmed(state.legsEquipment, p);
      state.feetEquipment = trimmed(state.feetEquipment, p);
   }

   private static net.minecraft.world.item.ItemStack trimmed(net.minecraft.world.item.ItemStack stack, Profile p) {
      if (stack == null || stack.isEmpty() || !stack.has(net.minecraft.core.component.DataComponents.EQUIPPABLE)) {
         return stack;
      }

      var level = Minecraft.getInstance().level;
      if (level == null) {
         return stack;
      }

      var patterns = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.TRIM_PATTERN);
      var materials = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.TRIM_MATERIAL);
      var pat = patterns.get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.TRIM_PATTERN, net.minecraft.resources.Identifier.parse(p.trimPattern)));
      var mat = materials.get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.TRIM_MATERIAL, net.minecraft.resources.Identifier.parse(p.trimMaterial)));
      if (pat.isEmpty() || mat.isEmpty()) {
         return stack;
      }

      var out = stack.copy();
      out.set(net.minecraft.core.component.DataComponents.TRIM, new net.minecraft.world.item.equipment.trim.ArmorTrim(mat.get(), pat.get()));
      return out;
   }

   // --- keys and commands (like the mod) ----------------------------------------------------------------

   public static final int SLOTS = 24;
   private static net.minecraft.client.KeyMapping menuKey;
   private static final net.minecraft.client.KeyMapping[] SLOT_KEYS = new net.minecraft.client.KeyMapping[SLOTS];

   public static void register() {
      var cat = net.minecraft.client.KeyMapping.Category.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("astra", "name_skin"));
      menuKey = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(
         new net.minecraft.client.KeyMapping("key.astra.name_skin.menu", com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM, com.astra.compat.Keys.NONE, cat));
      for (int i = 0; i < SLOTS; i++) {
         SLOT_KEYS[i] = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(
            new net.minecraft.client.KeyMapping("key.astra.name_skin.profile_" + (i + 1), com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM, com.astra.compat.Keys.NONE, cat));
      }

      com.astra.SafeTick.end(mc -> {
         while (com.astra.KeyCombo.consumeClick(menuKey)) {
            if (enabled() && mc.screen == null) {
               mc.setScreen(new NameSkinScreen(null));
            }
         }

         for (int i = 0; i < SLOTS; i++) {
            while (com.astra.KeyCombo.consumeClick(SLOT_KEYS[i])) {
               Profile p = bySlot(i + 1);
               if (enabled() && p != null) {
                  AbstractClientPlayer target = nearestOther(mc);
                  if (target == null) {
                     say("No player near you.");
                  } else {
                     apply(target.getUUID(), p);
                     say("'" + p.title() + "' is now on " + target.getGameProfile().name() + ".");
                  }
               }
            }
         }
      });
      net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
         var L = (java.util.function.Function<String, com.mojang.brigadier.builder.LiteralArgumentBuilder<net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource>>)net.fabricmc.fabric.api.client.command.v2.ClientCommandManager::literal;
         dispatcher.register(L.apply("nameskinchanger")
            .then(L.apply("on").executes(c -> {
               Effects.nameSkinChanger = true;
               Effects.save();
               say("Name & Skin Changer: on");
               return 1;
            }))
            .then(L.apply("off").executes(c -> {
               clearAll();
               Effects.nameSkinChanger = false;
               Effects.save();
               say("Name & Skin Changer: off");
               return 1;
            })));
         dispatcher.register(L.apply("nameskinchangergui").executes(c -> {
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> mc.setScreen(new NameSkinScreen(null)));
            return 1;
         }));
         dispatcher.register(L.apply("nameskinchangername").then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager
            .argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(c -> {
               Profile p = quickProfileForNearest();
               if (p == null) {
                  return 0;
               }

               p.name = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "text");
               say("Name of the nearest player: " + p.name);
               return 1;
            })));
         dispatcher.register(L.apply("nameskinchangerskin").then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager
            .argument("playerName", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(c -> {
               Profile p = quickProfileForNearest();
               if (p == null) {
                  return 0;
               }

               p.skin = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "playerName");
               say("Skin of the nearest player: " + p.skin);
               return 1;
            })));
         dispatcher.register(L.apply("settrims").then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager
            .argument("ore", net.minecraft.commands.arguments.IdentifierArgument.id())
            .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument("trim type", net.minecraft.commands.arguments.IdentifierArgument.id()).executes(c -> {
               Profile p = quickProfileForNearest();
               if (p == null) {
                  return 0;
               }

               p.trimMaterial = c.getArgument("ore", net.minecraft.resources.Identifier.class).toString();
               p.trimPattern = c.getArgument("trim type", net.minecraft.resources.Identifier.class).toString();
               say("Trims of the nearest player: " + p.trimMaterial + " " + p.trimPattern);
               return 1;
            }))));
      });
   }

   /** The commands change the nearest player: their own (unsaved) profile, made on first use. */
   private static Profile quickProfileForNearest() {
      Minecraft mc = Minecraft.getInstance();
      if (!enabled()) {
         say("Name & Skin Changer is off. Use /nameskinchanger on");
         return null;
      }

      AbstractClientPlayer target = nearestOther(mc);
      if (target == null) {
         say("No player near you.");
         return null;
      }

      Profile p = ON.get(target.getUUID());
      if (p == null) {
         p = new Profile();
         ON.put(target.getUUID(), p);
      }

      return p;
   }

   private static void say(String text) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         mc.player.displayClientMessage(Component.literal("[Astra] ").withStyle(ChatFormatting.LIGHT_PURPLE).append(Component.literal(text).withStyle(ChatFormatting.GRAY)), false);
      }
   }
}
