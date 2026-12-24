package com.astra.studio.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/**
 * The studio cosmetics (wings, auras, pets, tails, own cape and wings, colors and sizes) belong to the Minecraft
 * account, like Astra's own cosmetics and emotes: config/astra/accounts/&lt;uuid&gt;/studio_cosmetics.json. The first
 * account that loads takes over what was set up before (once); every other account starts with none.
 */
public final class AccountCosmetics {
   static final String[] FIELDS = new String[]{
      "cosmeticsOn", "cosmeticHead", "cosmeticFace", "cosmeticBack", "cosmeticAura", "auraIntensity", "cosmeticColors",
      "cosmeticHeights", "wingLeft", "wingRight", "wingSync", "cosmeticTail", "cosmeticPet", "cosmeticPet2",
      "cosmeticFavorites", "cosmeticSizes", "petHats", "petExtras", "petBaby", "petNames", "goldPets", "cosmeticHidden",
      "petRiding", "ownCape", "ownCapeFx", "ownWings", "badgeColor", "badgeRainbow", "badgeSize", "badgeStyle", "badgeRole",
      "nameFx", "nameFxColor1", "nameFxColor2", "idleThrone", "idleThroneSeconds", "idleThroneColor", "backWeaponOn",
      "backWeaponSecond", "backWeaponWithCape", "coverCapeOn"
   };
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static volatile UUID applied;

   private AccountCosmetics() {
   }

   static UUID current() {
      try {
         Minecraft mc = Minecraft.getInstance();
         return mc == null || mc.getUser() == null ? null : mc.getUser().getProfileId();
      } catch (Throwable t) {
         return null;
      }
   }

   private static Path dir() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("accounts");
   }

   private static Path file(UUID id) {
      return dir().resolve(id.toString()).resolve("studio_cosmetics.json");
   }

   /** The signed-in account is not the one whose cosmetics are loaded. */
   static boolean stale() {
      UUID id = current();
      return id != null && !id.equals(applied);
   }

   /** Puts the signed-in account's own cosmetics into the config (reads its file, or claims / clears). */
   public static synchronized void apply(ModConfig c) {
      UUID id = current();
      if (id == null || c == null) {
         return;
      }

      try {
         Path f = file(id);
         Path claimed = dir().resolve(".claimed_studio_cosmetics");
         if (Files.isRegularFile(f)) {
            JsonObject o = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
            ModConfig parsed = GSON.fromJson(o, ModConfig.class);
            ModConfig defaults = new ModConfig();
            for (String name : FIELDS) {
               Field fl = ModConfig.class.getField(name);
               fl.set(c, fl.get(o.has(name) ? parsed : defaults));
            }
         } else if (!Files.exists(claimed)) {
            // the first account keeps what was set up before accounts had their own studio cosmetics
            write(id, c);
            Files.writeString(claimed, id.toString());
         } else {
            ModConfig defaults = new ModConfig();
            for (String name : FIELDS) {
               Field fl = ModConfig.class.getField(name);
               fl.set(c, fl.get(defaults));
            }
         }

         applied = id;
      } catch (Exception e) {
         ModConfig.LOGGER.warn("Couldn't load this account's cosmetics: {}", e.toString());
      }
   }

   /** Saves the cosmetics into the signed-in account's file (only once that account's own were loaded). */
   static synchronized void store(ModConfig c) {
      UUID id = current();
      if (id == null || !id.equals(applied)) {
         return;
      }

      try {
         write(id, c);
      } catch (Exception e) {
         ModConfig.LOGGER.warn("Couldn't save this account's cosmetics: {}", e.toString());
      }
   }

   private static void write(UUID id, ModConfig c) throws Exception {
      JsonObject all = GSON.toJsonTree(c).getAsJsonObject();
      JsonObject o = new JsonObject();
      for (String name : FIELDS) {
         JsonElement v = all.get(name);
         if (v != null) {
            o.add(name, v);
         }
      }

      Path f = file(id);
      Files.createDirectories(f.getParent());
      Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
      Files.writeString(tmp, GSON.toJson(o), StandardCharsets.UTF_8);
      Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
   }
}
