package com.astra.gui;

import com.astra.Group;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

enum Section {
   PVP(
      "PvP",
      () -> Items.END_CRYSTAL,
      true,
      Group.END_CRYSTALS,
      Group.RESPAWN_ANCHORS,
      Group.TOTEMS,
      Group.ENDER_PEARLS,
      Group.GOLDEN_APPLES,
      Group.SHIELDS,
      Group.ANIMATIONS
   ),
   BLOCKS("Blocks", () -> Items.OBSIDIAN, true, Group.OBSIDIAN, Group.GLOWSTONE, Group.BLOCK_LOOKS, Group.COBWEB, Group.BLOCK_BREAKING, Group.FIRE, Group.TEXTURES, Group.TNT, Group.LEVERS),
   GEAR("Gear", () -> Items.NETHERITE_CHESTPLATE, true, Group.NETHERITE_TOOLS, Group.MACES, Group.TRIDENTS, Group.BOWS, Group.WIND_CHARGES, Group.XP_BOTTLES, Group.NETHERITE_ARMOUR, Group.ELYTRAS, Group.SPEARS),
   HUD("HUD", () -> Items.TARGET, true, Group.INVENTORY, Group.GUI_BUTTONS, Group.HOTBARS, Group.HEARTS, Group.HUNGER, Group.CROSSHAIR, Group.SPOTIFY),
   MISC("Misc", () -> Items.ENCHANTED_BOOK, true, Group.GLINT, Group.PACK_SKY, Group.STYLE_COMBOS, Group.FONTS, Group.SOUND_PACKS),
   EFFECTS(
      "Effects",
      () -> Items.FIREWORK_ROCKET,
      true,
      Group.EFFECTS_COMBAT,
      Group.EFFECTS_WEAPONS,
      Group.EFFECTS_TOTEMS,
      Group.EFFECTS_HANDS,
      Group.EFFECTS_HITBOXES
   ),
   COSMETICS(
      "Cosmetics",
      () -> Items.ELYTRA,
      false,
      Group.COSMETIC_CAPES,
      Group.COSMETIC_WINGS,
      Group.COSMETIC_MINI,
      Group.COSMETIC_PETS,
      Group.COSMETIC_BACK,
      Group.COSMETIC_FACE,
      Group.COSMETIC_NAMETAGS,
      Group.COSMETIC_HATS,
      Group.COSMETIC_AURAS,
      Group.EMOTES,
      Group.SKIN,
      Group.CREATOR_CODE
   ),
   PIXEL("Pixel Edit", () -> Items.BRUSH, false, Group.ITEMS, Group.BLOCKS),
   CONFIGS("Configs", () -> Items.WRITABLE_BOOK, false, Group.CONFIGS),
   MY_PACKS("My Packs", () -> Items.CHEST, false, Group.MY_PACKS),
   SOUNDS("Sounds", () -> Items.JUKEBOX, false, Group.SOUNDS),
   PHOTO("Photo", () -> Items.ITEM_FRAME, false, Group.PHOTO),
   FRIENDS("Friends", () -> Items.PLAYER_HEAD, false, Group.FRIENDS, Group.GROUPS),
   ACCOUNT("Account", () -> Items.NAME_TAG, false, Group.ACCOUNT),
   FIGHT_PRESETS("Fight Presets", () -> Items.DIAMOND_SWORD, false, Group.FIGHT_PRESETS),
   DEBUG("Debug", () -> Items.DEBUG_STICK, false, Group.DEBUG),
   THEME("Theme", () -> Items.PAINTING, false, Group.THEME),
   VIP("Astra+", () -> Items.NETHER_STAR, false, Group.VIP),
   MODS(
      "Modules",
      () -> Items.SPYGLASS,
      false,
      Group.MOD_FULLBRIGHT,
      Group.MOD_ZOOM,
      Group.MOD_TIME,
      Group.MOD_WEATHER,
      Group.MOD_BLOCK_OVERLAY,
      Group.MOD_KEYSTROKES,
      Group.MOD_PING,
      Group.MOD_SPRINT,
      Group.MOD_CLEAN_VIEW,
      Group.MOD_DEATH,
      Group.MOD_NOSTALGIA,
      Group.MOD_HIDE_ARMOR,
      Group.MOD_TRANSPARENT,
      Group.MOD_POP_CHAMS,
      Group.MOD_AMBIENCE,
      Group.MOD_ANTI_ALT,
      Group.MOD_HIDE_INV_MODEL,
      Group.MOD_CROSSBOW,
      Group.MOD_AUTO_TEXT,
      Group.MOD_COMMAND_KEYS,
      Group.MOD_CROSSHAIR_ADDONS,
      Group.MOD_MOTION_BLUR,
      Group.MOD_JUMP_CIRCLES,
      Group.MOD_TRAILS,
      Group.MOD_LYRICS,
      Group.MOD_TRIMS,
      Group.MOD_TOTEM_PARTICLE,
      Group.MOD_FOG,
      Group.MOD_NO_REFRESH_SCROLL,
      Group.MOD_SIDEKICK,
      Group.MOD_FAST_ITEMS,
      Group.MOD_FOOD_INFO,
      Group.MOD_SPRINT_DISPLAY,
      Group.MOD_CHAT_HEADS,
      Group.MOD_EFFECT_TIMER,
      Group.MOD_CLEAR_FLUIDS,
      Group.MOD_CHAT_TOOLS,
      Group.MOD_NO_PACK_WARNINGS,
      Group.MOD_TIER_TAGGER,
      Group.MOD_TIERS,
      Group.MOD_SHULKER_PREVIEW,
      Group.MOD_SHULKER_TOOLTIP,
      Group.MOD_ANCHOR_OPTIMIZER,
      Group.MOD_ITEM_HIGHLIGHT,
      Group.MOD_SLOT_COLOURS,
      Group.MOD_SKY_FX,
      Group.MOD_STYLE_KILL,
      Group.MOD_STYLE_MACE,
      Group.MOD_STYLE_OUTLINE,
      Group.MOD_STYLE_SOCIAL,
      Group.MOD_STYLES_OVER_SERVER,
      Group.MOD_ITEM_SCALE,
      Group.MOD_OLD_POTIONS,
      Group.MOD_XHAIR_ADDONS,
      Group.MOD_KEY_OVERLAY,
      Group.MOD_CPS_COUNTER,
      Group.MOD_REACH_DISPLAY,
      Group.MOD_BETTER_SCREENS,
      Group.MOD_CLEAN_PVP,
      Group.MOD_KILLSTREAK,
      Group.MOD_CRIT_FX,
      Group.MOD_DEATH_FX,
      Group.MOD_SMOOTH_HOTBAR,
      Group.MOD_TRIM_GLOW,
      Group.MOD_CRYSTAL_3D,
      Group.MOD_ARMOR_GLINT,
      Group.MOD_ITEM_SHADOWS,
      Group.MOD_FAST_QUIT,
      Group.MOD_SHIELD_STATUS,
      Group.MOD_SHIELD_FIXES,
      Group.MOD_NAME_SKIN,
      Group.MOD_BOSSBAR,
      Group.MOD_NO_SWAP,
      Group.MOD_SMALL_ITEMS,
      Group.MOD_FPS_SETTINGS,
      Group.MOD_ELYTRA_TWEAKS,
      Group.MOD_HT3ONTOP,
      Group.MOD_FRAME_MONITOR,
      Group.MOD_DIRECTION_HUD,
      Group.MOD_INV_TOOLS,
      Group.MOD_ITEM_PHYSICS,
      Group.MOD_ITEM_COUNTER,
      Group.MOD_CLEAR_BG,
      Group.MOD_TNT_TIMER,
      Group.MOD_BAD_OPT,
      Group.MOD_DROP_GUARD,
      Group.MOD_HOLO,
      Group.MOD_MENU_SOUNDS,
      Group.MOD_RENDERS,
      Group.MOD_NAMETAGS,
      Group.MOD_MUSIC,
      Group.MOD_BROWSER,
      Group.MOD_GUI_TWEAKS,
      Group.MOD_HIDE_GRASS,
      Group.MOD_SCOREBOARD,
      Group.MOD_ARMOR_HUD,
      Group.MOD_RECONNECT,
      Group.MOD_MACE_GUARD,
      Group.MOD_STUN_STREAK,
      Group.MOD_WAYPOINTS,
      Group.MOD_WATCH
   );

   final String label;
   private final Supplier<Item> icon;
   final boolean big;
   final List<Group> groups;

   Section(String label, Supplier<Item> icon, boolean big, Group... groups) {
      this.label = label;
      this.icon = icon;
      this.big = big;
      this.groups = List.of(groups);
   }

   /** "My Packs" is gone; Fight Presets only shows with the friend role. */
   boolean visible() {
      return switch (this) {
         case MY_PACKS -> false;
         case FIGHT_PRESETS -> com.astra.Ranks.friend("Fight Presets");
         default -> true;
      };
   }

   /** The tabs shown right now, in order. */
   static Section[] shown() {
      return java.util.Arrays.stream(values()).filter(Section::visible).toArray(Section[]::new);
   }

   Item icon() {
      return this.icon.get();
   }

   static Section of(Group g) {
      for (Section s : values()) {
         if (s.groups.contains(g)) {
            return s;
         }
      }

      return PVP;
   }

   static Section byLabel(String label) {
      for (Section s : values()) {
         if (s.label.equals(label)) {
            return s;
         }
      }

      return null;
   }
}
