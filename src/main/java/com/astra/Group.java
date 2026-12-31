package com.astra;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public enum Group {
   END_CRYSTALS("End Crystals", () -> Items.END_CRYSTAL),
   RESPAWN_ANCHORS("Respawn Anchors", () -> Items.RESPAWN_ANCHOR),
   GLOWSTONE("Glowstone", () -> Items.GLOWSTONE),
   COBWEB("Cobwebs", () -> Items.COBWEB),
   TNT("TNT", () -> Items.TNT),
   SNOW("Snow", () -> Items.SNOW_BLOCK),
   TOTEMS("Totems", () -> Items.TOTEM_OF_UNDYING),
   TOTEM_SIZES("Totem Sizes", () -> Items.TOTEM_OF_UNDYING),
   OBSIDIAN("Obsidian", () -> Items.OBSIDIAN),
   ENDER_PEARLS("Ender Pearls", () -> Items.ENDER_PEARL),
   GOLDEN_APPLES("Golden Apples", () -> Items.GOLDEN_APPLE),
   FIRE("Fire", () -> Items.FLINT_AND_STEEL),
   BLOCKS("Blocks", () -> Items.GRASS_BLOCK),
   CROSSHAIR("Crosshair", () -> Items.TARGET),
   INVENTORY("Inventory", () -> Items.CHEST),
   GLINT("Enchant Glint", () -> Items.ENCHANTED_BOOK),
   SKY("Sky", () -> Items.LIGHT_BLUE_STAINED_GLASS),
   SHIELDS("Shields", () -> Items.SHIELD),
   NETHERITE_TOOLS("Tools", () -> Items.NETHERITE_SWORD),
   NETHERITE_ARMOUR("Armor", () -> Items.NETHERITE_CHESTPLATE),
   CONFIGS("Configs", () -> Items.WRITABLE_BOOK),
   MY_PACKS("My Packs", () -> Items.CHEST),
   ITEMS("Items", () -> Items.ITEM_FRAME),
   ANIMATIONS("Animations", () -> Items.CLOCK),
   EFFECTS_COMBAT("Combat", () -> Items.NETHERITE_SWORD),
   EFFECTS_WEAPONS("Mace & Spear", () -> Items.MACE),
   EFFECTS_TOTEMS("Totems & HUD", () -> Items.TOTEM_OF_UNDYING),
   EFFECTS_HANDS("Hands", () -> Items.GOLDEN_APPLE),
   COSMETIC_CAPES("Capes", () -> Items.ELYTRA),
   COSMETIC_HATS("Head", () -> Items.CARVED_PUMPKIN),
   COSMETIC_AURAS("Auras", () -> Items.BLAZE_POWDER),
   COSMETIC_TRAILS("Trails", () -> Items.FIREWORK_ROCKET),
   COSMETIC_WINGS("Wings", () -> Items.FEATHER),
   COSMETIC_OVERLAYS("Overlays", () -> Items.ENCHANTED_BOOK),
   COSMETIC_MINI("Pocket Player", () -> Items.PLAYER_HEAD),
   COSMETIC_PETS("Companion", () -> Items.ENDER_EYE),
   STUDIO_HEAD("Hats", () -> Items.LEATHER_HELMET),
   STUDIO_FACE("Face Wear", () -> Items.CARVED_PUMPKIN),
   STUDIO_BACK("Capes & Wings", () -> Items.PHANTOM_MEMBRANE),
   STUDIO_TAIL("Tails & More", () -> Items.STRING),
   STUDIO_PET("Pets", () -> Items.BONE),
   STUDIO_AURA("Studio Auras", () -> Items.GLOWSTONE_DUST),
   COSMETIC_BACK("Back", () -> Items.IRON_SWORD),
   COSMETIC_FACE("Face", () -> Items.SPYGLASS),
   COSMETIC_WAIST("Waist", () -> Items.HEART_OF_THE_SEA),
   COSMETIC_COSTUMES("Costumes", () -> Items.CARVED_PUMPKIN),
   SPEARS("Spears", () -> Items.IRON_SPEAR),
   WIND_CHARGES("Wind Charge", () -> Items.WIND_CHARGE),
   XP_BOTTLES("XP Bottle", () -> Items.EXPERIENCE_BOTTLE),
   TNT_MINECARTS("TNT Minecart", () -> Items.TNT_MINECART),
   RAILS("Rails", () -> Items.RAIL),
   TRIDENTS("Trident", () -> Items.TRIDENT),
   DEEPSLATE("Deepslate", () -> Items.DEEPSLATE),
   STONE("Stone", () -> Items.STONE),
   ORES("Ores", () -> Items.DIAMOND_ORE),
   ELYTRAS("Elytra", () -> Items.ELYTRA),
   FONTS("Fonts", () -> Items.WRITABLE_BOOK),
   CUSTOM_LOOK("Add Item", () -> Items.ITEM_FRAME),
   STYLE_COMBOS("Style Combos", () -> Items.BUNDLE),
   MOD_EFFECT_COMBOS("Effect Combos", () -> Items.BUNDLE),
   COSMETIC_NAMETAGS("Nametags", () -> Items.NAME_TAG),
   THEME("Theme", () -> Items.PAINTING),
   SPOTIFY("Spotify", () -> Items.MUSIC_DISC_CAT),
   VIP("Astra+", () -> Items.NETHER_STAR),
   SOUNDS("Sounds", () -> Items.JUKEBOX),
   PHOTO("Photo", () -> Items.ITEM_FRAME),
   FRIENDS("Friends", () -> Items.PLAYER_HEAD),
   ACCOUNT("Account", () -> Items.NAME_TAG),
   /** Social › Groups: friend groups with their own chat (gui/GroupsPanel). */
   GROUPS("Groups", () -> Items.PLAYER_HEAD),
   EMOTES("Emotes", () -> Items.PLAYER_HEAD),
   SKIN("Skin", () -> Items.LEATHER_CHESTPLATE),
   DEBUG("Debug", () -> Items.DEBUG_STICK),
   MOD_INVSEE_SUMMARY("InvSee Summary", () -> Items.TOTEM_OF_UNDYING),
   MOD_TOTEM_SCOUT("Player Totem Counter", () -> Items.TOTEM_OF_UNDYING),
   MOD_FPS_SPOOF("FPS Spoof", () -> Items.CLOCK),
   MOD_MOUSE_TWEAKS("Mouse Tweaks", () -> Items.CHEST),
   CLIENT_KITS("Client Kits", () -> Items.NETHERITE_CHESTPLATE),
   MOD_LEAVE_CONFIRM("Leave Confirm", () -> Items.OAK_DOOR),
   MOD_PERF_BOOST("FPS Boost", () -> Items.SUGAR),
   MOD_PERF_VIDEO("Video Settings", () -> Items.SPYGLASS),
   MOD_PERF_DETAILS("Details", () -> Items.PAINTING),
   MOD_PERF_FPS("FPS Limits", () -> Items.CLOCK),
   MOD_PERF_PARTICLES("Particle Physics", () -> Items.BLAZE_POWDER),
   MOD_PERF_BLOCK_ENTITIES("Block Entity Distance", () -> Items.CHEST),
   MOD_PERF_TAGS("Nametag Distance", () -> Items.NAME_TAG),
   MOD_PERF_FAR_PARTICLES("Hide Far Particles", () -> Items.FIREWORK_STAR),
   MOD_PERF_SPIKES("Lag Spike Guard", () -> Items.SHIELD),
   MOD_PERF_MEMORY("Low Memory Mode", () -> Items.BUNDLE),
   MOD_FAR_ITEMS("Far Items", () -> Items.DIAMOND),
   MOD_FREELOOK("Freelook", () -> Items.SPYGLASS),
   MOD_LOOT_BEAMS("Loot Beams", () -> Items.BEACON),
   MOD_SATURATION("Color Saturation", () -> Items.RED_DYE),
   MOD_SILVER_MOMENT("Silver Moment", () -> Items.IRON_INGOT),
   MOD_NUM_ENCHANTS("Numerical Enchantments", () -> Items.ENCHANTED_BOOK),
   MOD_MOUNT_OPACITY("Mount Opacity", () -> Items.SADDLE),
   MOD_DARK_GRAPH("Dark Graph", () -> Items.BLACK_DYE),
   MOD_FOV_CHANGER("FOV Changer", () -> Items.ENDER_EYE),
   MOD_LOG_CLEANER("Log Cleaner", () -> Items.PAPER),
   MOD_PAUSE_CARDS("Pause Cards", () -> Items.JUKEBOX),
   MOD_AFK_SCREEN("AFK Screen", () -> Items.CLOCK),
   MOD_TOTEM_CUSTOMIZER("Totem Options", () -> Items.TOTEM_OF_UNDYING),
   MOD_MENU_ANIM("Menu Animations", () -> Items.FEATHER),
   MOD_BETTER_GRASS("Better Grass", () -> Items.GRASS_BLOCK),
   MOD_CHAT_DESIGN("Chat Design", () -> Items.WRITABLE_BOOK),
   MOD_EFFECT_BARS("Status Effect Bars", () -> Items.POTION),
   MOD_SKIN_LAYERS("3D Skin Layers", () -> Items.PLAYER_HEAD),
   MOD_DYN_LIGHTS("Dynamic Lights", () -> Items.TORCH),
   MOD_COMBO("Combo Counter", () -> Items.BLAZE_POWDER),
   MOD_COOLDOWN_HUD("Cooldown HUD", () -> Items.CLOCK),
   MOD_LOW_HEALTH("Low Health Warning", () -> Items.REDSTONE),
   MOD_HIT_SOUND("Hit Sound", () -> Items.NOTE_BLOCK),
   MOD_ARMOUR_BREAK("Armour Break Alert", () -> Items.CRACKED_STONE_BRICKS),
   MOD_TOOLTIP_SCROLL("Tooltip Scroll", () -> Items.PAPER),
   MOD_CURSOR_CENTER("Cursor Center Fix", () -> Items.COMPASS),
   PACK_SKY("Pack Skies", () -> Items.SPYGLASS),
   FIGHT_PRESETS("Fight Presets", () -> Items.DIAMOND_SWORD),
   EFFECTS_HITBOXES("Hitboxes", () -> Items.ARMOR_STAND),
   HITBOX_ENTITIES("Hitboxes › Each entity", () -> Items.ARMOR_STAND),
   CREATOR_CODE("Creator Code", () -> Items.NETHER_STAR),
   MOD_FULLBRIGHT("Fullbright", () -> Items.GLOWSTONE_DUST),
   MOD_ZOOM("Zoom", () -> Items.SPYGLASS),
   MOD_TIME("Time Changer", () -> Items.CLOCK),
   MOD_WEATHER("Weather Changer", () -> Items.LIGHTNING_ROD),
   MOD_BLOCK_OVERLAY("Block Overlay", () -> Items.GLASS),
   MOD_KEYSTROKES("Keystrokes", () -> Items.STONE_BUTTON),
   MOD_PING("Ping", () -> Items.COMPASS),
   MOD_SPRINT("Sprint", () -> Items.FEATHER),
   MOD_CLEAN_VIEW("Clean View", () -> Items.ENDER_EYE),
   MOD_DEATH("Death Animation", () -> Items.SKELETON_SKULL),
   MOD_NOSTALGIA("Nostalgia", () -> Items.JUKEBOX),
   MOD_HIDE_ARMOR("Hide Armor", () -> Items.NETHERITE_HELMET),
   MOD_TRANSPARENT("Transparent Players", () -> Items.GLASS_PANE),
   MOD_POP_CHAMS("Pop Chams", () -> Items.TOTEM_OF_UNDYING),
   MOD_AMBIENCE("Ambience", () -> Items.WATER_BUCKET),
   MOD_ANTI_ALT("Anti Alt", () -> Items.NAME_TAG),
   MOD_HIDE_INV_MODEL("Hide Inventory Model", () -> Items.ARMOR_STAND),
   MOD_CROSSBOW("Crossbow Tweaks", () -> Items.CROSSBOW),
   MOD_AUTO_TEXT("Auto Text", () -> Items.WRITABLE_BOOK),
   MOD_COMMAND_KEYS("Command Keys", () -> Items.COMMAND_BLOCK),
   MOD_CROSSHAIR_ADDONS("Crosshair Tweaks", () -> Items.COMPASS),
   MOD_MOTION_BLUR("Motion Blur", () -> Items.FEATHER),
   MOD_JUMP_CIRCLES("Jump Circles", () -> Items.SLIME_BALL),
   MOD_TRAILS("Trails", () -> Items.SPECTRAL_ARROW),
   MOD_LYRICS("Lyrics", () -> Items.NOTE_BLOCK),
   MOD_TRIMS("Client Side Trims", () -> Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE),
   MOD_TOTEM_PARTICLE("Custom Totem Pop Particle", () -> Items.TOTEM_OF_UNDYING),
   MOD_FOG("Custom Fog", () -> Items.GLASS),
   MOD_NO_REFRESH_SCROLL("No Refresh Scroll", () -> Items.MAP),
   MOD_SIDEKICK("Sidekick", () -> Items.FOX_SPAWN_EGG),
   MOD_FAST_ITEMS("Fast Items", () -> Items.DIAMOND_SWORD),
   MOD_FOOD_INFO("AppleSkin", () -> Items.COOKED_BEEF),
   MOD_SPRINT_DISPLAY("Toggle Sprint Display", () -> Items.SUGAR),
   MOD_CHAT_HEADS("Chat Heads", () -> Items.PLAYER_HEAD),
   MOD_EFFECT_TIMER("Status Effect Timer", () -> Items.POTION),
   MOD_NO_RELOAD("RRLS", () -> Items.CLOCK),
   MOD_CLEAR_FLUIDS("Clear Water/Lava/Powder Snow", () -> Items.WATER_BUCKET),
   MOD_CHAT_TOOLS("Chat Tools", () -> Items.WRITABLE_BOOK),
   MOD_NO_PACK_WARNINGS("No Resource Pack Warnings", () -> Items.PAINTING),
   MOD_TIER_TAGGER("Tier Tagger", () -> Items.DIAMOND_SWORD),
   MOD_TIERS("Tiers", () -> Items.END_CRYSTAL),
   MOD_SHULKER_PREVIEW("Simple Shulker Preview", () -> Items.SHULKER_BOX),
   MOD_SHULKER_TOOLTIP("Shulker Box Tooltip", () -> Items.SHULKER_BOX),
   MOD_ANCHOR_OPTIMIZER("HerosAnchorOptimizer", () -> Items.RESPAWN_ANCHOR),
   MOD_ITEM_HIGHLIGHT("Item Highlighter", () -> Items.NETHER_STAR),
   MOD_SLOT_COLOURS("Highlighter", () -> Items.TOTEM_OF_UNDYING),
   MOD_SKY_FX("Sky Effects", () -> Items.FIREWORK_STAR),
   MOD_STYLE_KILL("Kill Animations", () -> Items.WITHER_SKELETON_SKULL),
   MOD_STYLE_MACE("Mace Animations", () -> Items.MACE),
   MOD_STYLE_OUTLINE("Neon Outline", () -> Items.GLOW_INK_SAC),
   MOD_STYLE_SOCIAL("Social Badge", () -> Items.NAME_TAG),
   MOD_STYLES_OVER_SERVER("Styles over Server Packs", () -> Items.COMMAND_BLOCK),
   MOD_ITEM_SCALE("Item Scale", () -> Items.TOTEM_OF_UNDYING),
   MOD_OLD_POTIONS("Old Potions", () -> Items.SPLASH_POTION),
   MOD_XHAIR_ADDONS("Crosshair Addons", () -> Items.TARGET),
   MOD_KEY_OVERLAY("Keystrokes Overlay", () -> Items.OAK_BUTTON),
   MOD_CPS_COUNTER("CPS Counter", () -> Items.STONE_BUTTON),
   MOD_REACH_DISPLAY("Advanced Reach Display", () -> Items.SPYGLASS),
   MOD_BETTER_SCREENS("Better Screens", () -> Items.CHEST),
   MOD_FAST_QUIT("FastQuit", () -> Items.OAK_DOOR),
   MOD_SHIELD_STATUS("Shield Status", () -> Items.SHIELD),
   MOD_SHIELD_FIXES("Shield Fixes", () -> Items.IRON_AXE),
   MOD_NAME_SKIN("Name & Skin Changer", () -> Items.NAME_TAG),
   MOD_BOSSBAR("BossBar Toggle", () -> Items.DRAGON_HEAD),
   MOD_NO_SWAP("No Item Swap Animation", () -> Items.IRON_SWORD),
   MOD_SMALL_ITEMS("Small Items", () -> Items.WOODEN_SWORD),
   MOD_DROP_GUARD("Drop Guard", () -> Items.DROPPER),
   MOD_HOLO("Hologram Text", () -> Items.END_ROD),
   MOD_ELYTRA_TWEAKS("Elytra Tweaks", () -> Items.ELYTRA),
   MOD_HT3ONTOP("ht3ontop", () -> Items.COOKED_BEEF),
   MOD_FRAME_MONITOR("Frame Monitor", () -> Items.CLOCK),
   MOD_DIRECTION_HUD("Direction HUD", () -> Items.COMPASS),
   MOD_INV_TOOLS("Inventory Tools", () -> Items.CHEST),
   MOD_ITEM_PHYSICS("Item Physics", () -> Items.FEATHER),
   MOD_ITEM_COUNTER("Item Counter", () -> Items.HOPPER),
   MOD_CLEAR_BG("Clear Background", () -> Items.GLASS),
   MOD_TNT_TIMER("TNT Timer", () -> Items.TNT),
   MOD_BAD_OPT("Bad Optimizations", () -> Items.REDSTONE_TORCH),
   MOD_FPS_SETTINGS("ht3ontop2", () -> Items.CLOCK),
   MOD_MENU_SOUNDS("Menu Sounds", () -> Items.NOTE_BLOCK),
   MOD_RENDERS("Renders", () -> Items.NETHER_STAR),
   MOD_NAMETAGS("Nametags", () -> Items.NAME_TAG),
   MOD_MUSIC("Music Player", () -> Items.MUSIC_DISC_13),
   MOD_BROWSER("Browser", () -> Items.COMPASS),
   MOD_GUI_TWEAKS("GUI Tweaks", () -> Items.PAPER),
   MOD_HIDE_GRASS("Hide Grass", () -> Items.SHORT_GRASS),
   MOD_SCOREBOARD("Scoreboard", () -> Items.OAK_SIGN),
   MOD_ARMOR_HUD("Armor HUD", () -> Items.NETHERITE_CHESTPLATE),
   MOD_RECONNECT("Auto Reconnect", () -> Items.ENDER_PEARL),
   MOD_MACE_GUARD("Stun Slam Guard", () -> Items.MACE),
   MOD_STUN_STREAK("Stun Slam Streak", () -> Items.MACE),
   MOD_WAYPOINTS("Waypoints", () -> Items.COMPASS),
   MOD_WATCH("Watch Together", () -> Items.ITEM_FRAME),
   // 2.0.74: Styles in their own pages, in the order of the Styles list
   BLOCK_LOOKS("Blocks", () -> Items.DEEPSLATE),
   MACES("Mace", () -> Items.MACE),
   BOWS("Bow", () -> Items.BOW),
   BLOCK_BREAKING("Block Breaking", () -> Items.NETHERITE_PICKAXE),
   GUI_BUTTONS("GUI & Buttons", () -> Items.STONE_BUTTON),
   HOTBARS("Hotbar", () -> Items.ITEM_FRAME),
   HEARTS("Hearts", () -> Items.RED_DYE),
   HUNGER("Hunger", () -> Items.COOKED_BEEF),
   TEXTURES("Textures", () -> Items.POTION),
   LEVERS("Lever", () -> Items.LEVER),
   SOUND_PACKS("Sound Packs", () -> Items.JUKEBOX),
   MOD_CLEAN_PVP("Clean PvP", () -> Items.GLASS_PANE),
   MOD_KILLSTREAK("Killstreak Styles", () -> Items.NETHERITE_SWORD),
   MOD_CRIT_FX("Crit Effects", () -> Items.BLAZE_POWDER),
   MOD_DEATH_FX("Death Effects", () -> Items.SKELETON_SKULL),
   MOD_SMOOTH_HOTBAR("Smooth Hotbar", () -> Items.CHEST),
   MOD_TRIM_GLOW("Trim Glow", () -> Items.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE),
   MOD_CRYSTAL_3D("3D Crystals", () -> Items.END_CRYSTAL),
   MOD_ARMOR_GLINT("Armor Glint", () -> Items.DIAMOND_CHESTPLATE),
   MOD_ITEM_SHADOWS("Item Shadows", () -> Items.BLACK_DYE),
   /** A settings page of an add-on (com.astra.api.Addons): its title and icon are set when it opens. */
   ADDON("Add-on", () -> Items.BOOK);

   public String displayName;
   private Supplier<Item> icon;

   /** Only for ADDON: the page now open. */
   public void retitle(String name, Supplier<Item> icon) {
      this.displayName = name;
      this.icon = icon;
   }

   public boolean isPanel() {
      return this == CONFIGS || this == MY_PACKS || this == ITEMS || this == ANIMATIONS || this == BLOCKS || this.isEffects() || this.cosmeticKind() != null
         || this == THEME || this == VIP || this == SPOTIFY || this == SOUNDS || this == PHOTO || this == FRIENDS || this == ACCOUNT || this == GROUPS || this == EMOTES || this == SKIN || this == DEBUG || this == CLIENT_KITS || this == ADDON || this == PACK_SKY || this == STYLE_COMBOS || this == MOD_EFFECT_COMBOS || this == CUSTOM_LOOK || this == FIGHT_PRESETS || this == CREATOR_CODE || this == MOD_AUTO_TEXT || this == MOD_COMMAND_KEYS || this == MOD_MUSIC || this == MOD_BROWSER || this == MOD_WAYPOINTS || this == MOD_WATCH || this == MOD_DROP_GUARD || this == MOD_HOLO || this == MOD_TRAILS || this == HITBOX_ENTITIES || this == SOUND_PACKS || this.studio();
   }

   /** The studio cosmetic slots of the Wardrobe (More Cosmetics). */
   public boolean studio() {
      return this.name().startsWith("STUDIO_");
   }

   public String cosmeticKind() {
      return switch (this) {
         case COSMETIC_CAPES -> "cape";
         case COSMETIC_HATS -> "hat";
         case COSMETIC_AURAS -> "aura";
         case COSMETIC_TRAILS -> "trail";
         case COSMETIC_WINGS -> "wings";
         case COSMETIC_OVERLAYS -> "overlay";
         case COSMETIC_MINI -> "mini";
         case COSMETIC_PETS -> "pet";
         case COSMETIC_BACK -> "back";
         case COSMETIC_FACE -> "face";
         case COSMETIC_WAIST -> "waist";
         case COSMETIC_COSTUMES -> "costume";
         case COSMETIC_NAMETAGS -> "nametag";
         default -> null;
      };
   }

   public boolean isEffects() {
      return this == EFFECTS_COMBAT || this == EFFECTS_WEAPONS || this == EFFECTS_TOTEMS || this == EFFECTS_HANDS || this == EFFECTS_HITBOXES || this.name().startsWith("MOD_") && this != MOD_AUTO_TEXT && this != MOD_COMMAND_KEYS && this != MOD_MUSIC && this != MOD_BROWSER && this != MOD_WAYPOINTS && this != MOD_WATCH && this != MOD_DROP_GUARD && this != MOD_HOLO && this != MOD_TRAILS && this != MOD_EFFECT_COMBOS;
   }

   Group(String displayName, Supplier<Item> icon) {
      this.displayName = displayName;
      this.icon = icon;
   }

   public Item icon() {
      return this.icon.get();
   }

   public List<Category> categories() {
      return Arrays.stream(Category.values()).filter(c -> c.group == this).toList();
   }

   public boolean hasMaterials() {
      return this == NETHERITE_TOOLS || this == NETHERITE_ARMOUR;
   }

   public List<Category> categories(boolean diamond) {
      if (!this.hasMaterials()) {
         return this.categories();
      }

      String m = diamond ? "diamond" : "netherite";
      return this.categories().stream().filter(c -> c.material() == null || m.equals(c.material())).toList();
   }
}
