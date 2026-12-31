package com.astra;

import java.util.List;
import java.util.stream.Stream;

public enum Category {
   END_CRYSTAL(
      "end_crystal",
      "End Crystals",
      Group.END_CRYSTALS,
      List.of("models/item/end_crystal.json"),
      t("entity/end_crystal/end_crystal.png", "entity/endercrystal/endercrystal.png"),
      t("entity/end_crystal/end_crystal_beam.png", "entity/endercrystal/endercrystal_beam.png"),
      t("item/end_crystal.png", "items/end_crystal.png")
   ),
   RESPAWN_ANCHOR(
      "respawn_anchor",
      "Respawn Anchors",
      Group.RESPAWN_ANCHORS,
      List.of(),
      t("block/respawn_anchor_side4.png"),
      t("block/respawn_anchor_side0.png"),
      t("block/respawn_anchor_side1.png"),
      t("block/respawn_anchor_side2.png"),
      t("block/respawn_anchor_side3.png"),
      t("block/respawn_anchor_top.png"),
      t("block/respawn_anchor_top_off.png"),
      t("block/respawn_anchor_bottom.png")
   ),
   GLOWSTONE("glowstone", "Glowstone", Group.GLOWSTONE, List.of(), t("block/glowstone.png", "blocks/glowstone.png")),
   COBWEB("cobweb", "Cobwebs", Group.COBWEB, List.of(), t("block/cobweb.png", "blocks/web.png")),
   TOTEM("totem", "Totems of Undying", Group.TOTEMS, List.of(), t("item/totem_of_undying.png", "items/totem_of_undying.png", "items/totem.png")),
   TOTEM_SIZE("totem_size", "Totem Sizes", Group.TOTEM_SIZES, List.of("models/item/totem_of_undying.json")),
   OBSIDIAN("obsidian", "Obsidian", Group.OBSIDIAN, List.of(), t("block/obsidian.png", "blocks/obsidian.png")),
   ENDER_PEARL("ender_pearl", "Ender Pearls", Group.ENDER_PEARLS, List.of(), t("item/ender_pearl.png", "items/ender_pearl.png")),
   GOLDEN_APPLE("golden_apple", "Golden Apples", Group.GOLDEN_APPLES, List.of(), t("item/golden_apple.png", "items/apple_golden.png", "items/golden_apple.png")),
   FIRE("fire", "Fire", Group.FIRE, List.of(), t("block/fire_0.png", "blocks/fire_layer_0.png"), t("block/fire_1.png", "blocks/fire_layer_1.png")),
   GLINT(
      "glint",
      "Enchant Glint",
      Group.GLINT,
      List.of(),
      t("misc/enchanted_glint_item.png", "misc/enchanted_glint_armor.png", "misc/enchanted_item_glint.png"),
      t("misc/enchanted_glint_armor.png", "misc/enchanted_item_glint.png")
   ),
   SKY("sky", "Sky", Group.SKY, List.of()),
   CROSSHAIR("crosshair", "Crosshair", Group.CROSSHAIR, List.of(), t("gui/sprites/hud/crosshair.png")),
   SHIELD("shield", "Shields", Group.SHIELDS, List.of(), t("entity/shield_base_nopattern.png"), t("entity/shield_base.png")),
   NETHERITE_SWORD("netherite_sword", "Sword", Group.NETHERITE_TOOLS, List.of(), t("item/netherite_sword.png", "items/netherite_sword.png")),
   NETHERITE_PICKAXE("netherite_pickaxe", "Pickaxe", Group.NETHERITE_TOOLS, List.of(), t("item/netherite_pickaxe.png", "items/netherite_pickaxe.png")),
   NETHERITE_AXE("netherite_axe", "Axe", Group.NETHERITE_TOOLS, List.of(), t("item/netherite_axe.png", "items/netherite_axe.png")),
   NETHERITE_SHOVEL("netherite_shovel", "Shovel", Group.NETHERITE_TOOLS, List.of(), t("item/netherite_shovel.png", "items/netherite_shovel.png")),
   NETHERITE_SPEAR(
      "netherite_spear",
      "Spear",
      Group.NETHERITE_TOOLS,
      List.of("models/item/netherite_spear_in_hand.json"),
      t("item/netherite_spear.png"),
      t("item/netherite_spear_in_hand.png")
   ),
   MACE("mace", "Mace", Group.MACES, List.of("models/item/handheld_mace.json"), t("item/mace.png")),
   NETHERITE_HELMET(
      "netherite_helmet",
      "Helmet",
      Group.NETHERITE_ARMOUR,
      List.of(),
      t("item/netherite_helmet.png", "items/netherite_helmet.png"),
      region(0, 0, 64, 16, "entity/equipment/humanoid/netherite.png", "models/armor/netherite_layer_1.png")
   ),
   NETHERITE_CHESTPLATE(
      "netherite_chestplate",
      "Chestplate",
      Group.NETHERITE_ARMOUR,
      List.of(),
      t("item/netherite_chestplate.png", "items/netherite_chestplate.png"),
      region(16, 16, 40, 16, "entity/equipment/humanoid/netherite.png", "models/armor/netherite_layer_1.png")
   ),
   NETHERITE_LEGGINGS(
      "netherite_leggings",
      "Leggings",
      Group.NETHERITE_ARMOUR,
      List.of(),
      t("item/netherite_leggings.png", "items/netherite_leggings.png"),
      t("entity/equipment/humanoid_leggings/netherite.png", "models/armor/netherite_layer_2.png")
   ),
   NETHERITE_BOOTS(
      "netherite_boots",
      "Boots",
      Group.NETHERITE_ARMOUR,
      List.of(),
      t("item/netherite_boots.png", "items/netherite_boots.png"),
      region(0, 16, 16, 16, "entity/equipment/humanoid/netherite.png", "models/armor/netherite_layer_1.png")
   ),
   DIAMOND_SWORD("diamond_sword", "Sword", Group.NETHERITE_TOOLS, List.of(), t("item/diamond_sword.png", "items/diamond_sword.png")),
   DIAMOND_PICKAXE("diamond_pickaxe", "Pickaxe", Group.NETHERITE_TOOLS, List.of(), t("item/diamond_pickaxe.png", "items/diamond_pickaxe.png")),
   DIAMOND_AXE("diamond_axe", "Axe", Group.NETHERITE_TOOLS, List.of(), t("item/diamond_axe.png", "items/diamond_axe.png")),
   DIAMOND_SHOVEL("diamond_shovel", "Shovel", Group.NETHERITE_TOOLS, List.of(), t("item/diamond_shovel.png", "items/diamond_shovel.png")),
   DIAMOND_SPEAR(
      "diamond_spear",
      "Spear",
      Group.NETHERITE_TOOLS,
      List.of("models/item/diamond_spear_in_hand.json"),
      t("item/diamond_spear.png"),
      t("item/diamond_spear_in_hand.png")
   ),
   DIAMOND_HELMET(
      "diamond_helmet",
      "Helmet",
      Group.NETHERITE_ARMOUR,
      List.of(),
      t("item/diamond_helmet.png", "items/diamond_helmet.png"),
      region(0, 0, 64, 16, "entity/equipment/humanoid/diamond.png", "models/armor/diamond_layer_1.png")
   ),
   DIAMOND_CHESTPLATE(
      "diamond_chestplate",
      "Chestplate",
      Group.NETHERITE_ARMOUR,
      List.of(),
      t("item/diamond_chestplate.png", "items/diamond_chestplate.png"),
      region(16, 16, 40, 16, "entity/equipment/humanoid/diamond.png", "models/armor/diamond_layer_1.png")
   ),
   DIAMOND_LEGGINGS(
      "diamond_leggings",
      "Leggings",
      Group.NETHERITE_ARMOUR,
      List.of(),
      t("item/diamond_leggings.png", "items/diamond_leggings.png"),
      t("entity/equipment/humanoid_leggings/diamond.png", "models/armor/diamond_layer_2.png")
   ),
   DIAMOND_BOOTS(
      "diamond_boots",
      "Boots",
      Group.NETHERITE_ARMOUR,
      List.of(),
      t("item/diamond_boots.png", "items/diamond_boots.png"),
      region(0, 16, 16, 16, "entity/equipment/humanoid/diamond.png", "models/armor/diamond_layer_1.png")
   ),
   GUI("gui", "GUI", Group.INVENTORY, List.of(), t("gui/container/inventory.png")),
   HEARTS(
      "hearts",
      "Hearts",
      Group.HEARTS,
      List.of(),
      t("gui/sprites/hud/heart/full.png"),
      t("gui/sprites/hud/heart/half.png"),
      t("gui/sprites/hud/heart/full_blinking.png"),
      t("gui/sprites/hud/heart/half_blinking.png"),
      t("gui/sprites/hud/heart/hardcore_full.png"),
      t("gui/sprites/hud/heart/hardcore_half.png"),
      t("gui/sprites/hud/heart/hardcore_full_blinking.png"),
      t("gui/sprites/hud/heart/hardcore_half_blinking.png")
   ),
   HUNGER("hunger", "Hunger", Group.HUNGER, List.of(), t("gui/sprites/hud/food_full.png"), t("gui/sprites/hud/food_half.png")),
   // Packs from before 1.20.2 keep the hotbar in gui/widgets.png: "#x,y,w,h" cuts it out (256-wide sheet).
   HOTBAR(
      "hotbar",
      "Hotbar",
      Group.HOTBARS,
      List.of(),
      t("gui/sprites/hud/hotbar.png", "gui/widgets.png#0,0,182,22"),
      t("gui/sprites/hud/hotbar_selection.png", "gui/widgets.png#0,22,24,24"),
      t("gui/sprites/hud/hotbar_offhand_left.png", "gui/widgets.png#24,22,29,24"),
      t("gui/sprites/hud/hotbar_offhand_right.png", "gui/widgets.png#53,22,29,24")
   ),
   TNT("tnt", "TNT", Group.TNT, List.of(), t("block/tnt_side.png", "blocks/tnt_side.png"), t("block/tnt_top.png", "blocks/tnt_top.png"), t("block/tnt_bottom.png", "blocks/tnt_bottom.png")),
   SNOW("snow", "Snow", Group.BLOCK_LOOKS, List.of(), t("block/snow.png", "blocks/snow.png"), t("item/snowball.png", "items/snowball.png")),
   // 1.49: more looks from your resource packs
   SPEARS(
      "spears",
      "Spears",
      Group.SPEARS,
      List.of(),
      t("item/wooden_spear.png"), t("item/wooden_spear_in_hand.png"),
      t("item/stone_spear.png"), t("item/stone_spear_in_hand.png"),
      t("item/copper_spear.png"), t("item/copper_spear_in_hand.png"),
      t("item/iron_spear.png"), t("item/iron_spear_in_hand.png"),
      t("item/golden_spear.png"), t("item/golden_spear_in_hand.png"),
      t("item/diamond_spear.png"), t("item/diamond_spear_in_hand.png")
   ),
   WIND_CHARGE("wind_charge", "Wind Charge", Group.WIND_CHARGES, List.of(), t("item/wind_charge.png"), t("entity/projectiles/wind_charge.png")),
   XP_BOTTLE("xp_bottle", "XP Bottle", Group.XP_BOTTLES, List.of(), t("item/experience_bottle.png", "items/experience_bottle.png", "items/expbottle.png")),
   TRIDENT("trident", "Trident", Group.TRIDENTS, List.of(), t("item/trident.png", "items/trident.png"), t("entity/trident.png")),
   DEEPSLATE(
      "deepslate",
      "Deepslate",
      Group.BLOCK_LOOKS,
      List.of(),
      t("block/deepslate.png"),
      t("block/deepslate_top.png"),
      t("block/cobbled_deepslate.png"),
      t("block/polished_deepslate.png"),
      t("block/deepslate_bricks.png"),
      t("block/cracked_deepslate_bricks.png"),
      t("block/deepslate_tiles.png"),
      t("block/cracked_deepslate_tiles.png"),
      t("block/chiseled_deepslate.png"),
      t("block/deepslate_coal_ore.png"),
      t("block/deepslate_iron_ore.png"),
      t("block/deepslate_copper_ore.png"),
      t("block/deepslate_gold_ore.png"),
      t("block/deepslate_redstone_ore.png"),
      t("block/deepslate_emerald_ore.png"),
      t("block/deepslate_lapis_ore.png"),
      t("block/deepslate_diamond_ore.png"),
      t("block/reinforced_deepslate_side.png"),
      t("block/reinforced_deepslate_top.png"),
      t("block/reinforced_deepslate_bottom.png")
   ),
   STONE("stone", "Stone", Group.BLOCK_LOOKS, List.of(), t("block/stone.png", "blocks/stone.png")),
   // 2.5: cobblestone and grass block looks
   COBBLESTONE("cobblestone", "Cobblestone", Group.BLOCK_LOOKS, List.of(), t("block/cobblestone.png", "blocks/cobblestone.png")),
   GRASS_BLOCK(
      "grass_block",
      "Grass Block",
      Group.BLOCK_LOOKS,
      List.of("models/block/grass_block.json"),
      t("block/grass_block_top.png", "blocks/grass_top.png"),
      t("block/grass_block_side.png", "blocks/grass_side.png")
   ),
   // Ores from your resource packs (the deepslate ores are under Deepslate)
   ORES(
      "ores",
      "Ores",
      Group.TEXTURES,
      List.of(),
      t("block/diamond_ore.png", "blocks/diamond_ore.png"),
      t("block/emerald_ore.png", "blocks/emerald_ore.png"),
      t("block/gold_ore.png", "blocks/gold_ore.png"),
      t("block/iron_ore.png", "blocks/iron_ore.png"),
      t("block/redstone_ore.png", "blocks/redstone_ore.png"),
      t("block/lapis_ore.png", "blocks/lapis_ore.png"),
      t("block/coal_ore.png", "blocks/coal_ore.png"),
      t("block/copper_ore.png"),
      t("block/nether_gold_ore.png"),
      t("block/nether_quartz_ore.png", "blocks/quartz_ore.png"),
      t("block/ancient_debris_side.png"),
      t("block/ancient_debris_top.png")
   ),
   TNT_MINECART("tnt_minecart", "TNT Minecart", Group.TNT, List.of(), t("item/tnt_minecart.png", "items/minecart_tnt.png"), t("entity/minecart.png")),
   RAILS(
      "rails",
      "Rails",
      Group.BLOCK_LOOKS,
      List.of(),
      t("block/rail.png", "blocks/rail_normal.png"),
      t("block/rail_corner.png", "blocks/rail_normal_turned.png"),
      t("block/powered_rail.png", "blocks/rail_golden.png"),
      t("block/powered_rail_on.png", "blocks/rail_golden_powered.png"),
      t("block/detector_rail.png", "blocks/rail_detector.png"),
      t("block/detector_rail_on.png", "blocks/rail_detector_powered.png"),
      t("block/activator_rail.png", "blocks/rail_activator.png"),
      t("block/activator_rail_on.png", "blocks/rail_activator_powered.png")
   ),
   ELYTRA("elytra", "Elytra", Group.ELYTRAS, List.of(), t("entity/equipment/wings/elytra.png", "entity/elytra.png"), t("item/elytra.png", "items/elytra.png"), t("item/elytra_broken.png", "item/broken_elytra.png", "items/broken_elytra.png")),
   // The whole game's lettering (menus, chat, nametags, tooltips) from a pack's font pictures.
   FONT("font", "Font", Group.FONTS, List.of(), t("font/ascii.png"), t("font/accented.png"), t("font/nonlatin_european.png")),
   // 2.0.74: more kinds of styles
   BOW(
      "bow",
      "Bow",
      Group.BOWS,
      List.of(),
      t("item/bow.png", "items/bow_standby.png"),
      t("item/bow_pulling_0.png", "items/bow_pulling_0.png"),
      t("item/bow_pulling_1.png", "items/bow_pulling_1.png"),
      t("item/bow_pulling_2.png", "items/bow_pulling_2.png")
   ),
   BLOCK_BREAKING(
      "block_breaking",
      "Block Breaking",
      Group.BLOCK_BREAKING,
      List.of(),
      t("block/destroy_stage_0.png", "blocks/destroy_stage_0.png"),
      t("block/destroy_stage_1.png", "blocks/destroy_stage_1.png"),
      t("block/destroy_stage_2.png", "blocks/destroy_stage_2.png"),
      t("block/destroy_stage_3.png", "blocks/destroy_stage_3.png"),
      t("block/destroy_stage_4.png", "blocks/destroy_stage_4.png"),
      t("block/destroy_stage_5.png", "blocks/destroy_stage_5.png"),
      t("block/destroy_stage_6.png", "blocks/destroy_stage_6.png"),
      t("block/destroy_stage_7.png", "blocks/destroy_stage_7.png"),
      t("block/destroy_stage_8.png", "blocks/destroy_stage_8.png"),
      t("block/destroy_stage_9.png", "blocks/destroy_stage_9.png")
   ),
   BUTTONS(
      "buttons",
      "Buttons",
      Group.GUI_BUTTONS,
      List.of(),
      t("gui/sprites/widget/button.png"),
      t("gui/sprites/widget/button_highlighted.png"),
      t("gui/sprites/widget/button_disabled.png"),
      t("gui/sprites/widget/slider.png"),
      t("gui/sprites/widget/slider_highlighted.png"),
      t("gui/sprites/widget/slider_handle.png"),
      t("gui/sprites/widget/slider_handle_highlighted.png"),
      t("gui/sprites/widget/text_field.png"),
      t("gui/sprites/widget/text_field_highlighted.png"),
      t("gui/sprites/widget/checkbox.png"),
      t("gui/sprites/widget/checkbox_selected.png"),
      t("gui/sprites/widget/tab.png"),
      t("gui/sprites/widget/tab_selected.png")
   ),
   WATER_LAVA(
      "water_lava",
      "Water & Lava",
      Group.TEXTURES,
      List.of(),
      t("block/water_still.png", "blocks/water_still.png"),
      t("block/water_flow.png", "blocks/water_flow.png"),
      t("block/lava_still.png", "blocks/lava_still.png"),
      t("block/lava_flow.png", "blocks/lava_flow.png")
   ),
   ARROWS(
      "arrows",
      "Arrows",
      Group.TEXTURES,
      List.of(),
      t("item/arrow.png", "items/arrow.png"),
      t("item/spectral_arrow.png", "items/spectral_arrow.png"),
      t("entity/projectiles/arrow.png", "entity/arrow.png"),
      t("entity/projectiles/spectral_arrow.png", "entity/spectral_arrow.png"),
      t("entity/projectiles/tipped_arrow.png", "entity/tipped_arrow.png")
   ),
   POTIONS(
      "potions",
      "Potions",
      Group.TEXTURES,
      List.of(),
      t("item/potion.png", "items/potion_bottle_drinkable.png"),
      t("item/splash_potion.png", "items/potion_bottle_splash.png"),
      t("item/lingering_potion.png", "items/potion_bottle_lingering.png"),
      t("item/potion_overlay.png", "items/potion_overlay.png")
   ),
   // 2.5: firework rockets and fishing rods
   FIREWORK_ROCKET("firework_rocket", "Rockets", Group.TEXTURES, List.of(), t("item/firework_rocket.png", "items/fireworks.png")),
   FISHING_ROD("fishing_rod", "Fishing Rods", Group.TEXTURES, List.of(), t("item/fishing_rod.png", "items/fishing_rod_uncast.png"), t("item/fishing_rod_cast.png", "items/fishing_rod_cast.png")),
   PARTICLES(
      "particles",
      "Particles",
      Group.TEXTURES,
      List.of(),
      t("particle/critical_hit.png"),
      t("particle/enchanted_hit.png"),
      t("particle/damage.png"),
      t("particle/heart.png"),
      t("particle/glint.png"),
      t("particle/flame.png"),
      t("particle/explosion_0.png"),
      t("particle/explosion_1.png"),
      t("particle/explosion_2.png"),
      t("particle/explosion_3.png"),
      t("particle/explosion_4.png"),
      t("particle/explosion_5.png"),
      t("particle/explosion_6.png"),
      t("particle/explosion_7.png"),
      t("particle/explosion_8.png"),
      t("particle/explosion_9.png"),
      t("particle/explosion_10.png"),
      t("particle/explosion_11.png"),
      t("particle/explosion_12.png"),
      t("particle/explosion_13.png"),
      t("particle/explosion_14.png"),
      t("particle/explosion_15.png"),
      t("particle/sweep_0.png"),
      t("particle/sweep_1.png"),
      t("particle/sweep_2.png"),
      t("particle/sweep_3.png"),
      t("particle/sweep_4.png"),
      t("particle/sweep_5.png"),
      t("particle/sweep_6.png"),
      t("particle/sweep_7.png")
   ),
   LEVER("lever", "Lever", Group.LEVERS, List.of(), t("block/lever.png", "blocks/lever.png"));

   public final String id;
   public final String displayName;
   public final Group group;
   public final List<String> models;
   public final List<Category.Target> targets;

   Category(String id, String displayName, Group group, List<String> models, Category.Target... targets) {
      this.id = id;
      this.displayName = displayName;
      this.group = group;
      this.models = models;
      this.targets = List.of(targets);
   }

   public String listKey() {
      return switch (this.group) {
         case NETHERITE_TOOLS -> "netherite_tools";
         case NETHERITE_ARMOUR -> "netherite_armor";
         default -> this.id;
      };
   }

   public boolean drawable() {
      return switch (this) {
         case END_CRYSTAL, RESPAWN_ANCHOR, GLOWSTONE, COBWEB, TNT, SNOW, TOTEM, OBSIDIAN, ENDER_PEARL, GOLDEN_APPLE, FIRE, CROSSHAIR, MACE, GUI, HEARTS, HUNGER, HOTBAR -> true;
         default -> this.material() != null;
      };
   }

   public Category.Target wornTarget() {
      for (Category.Target t : this.targets) {
         if (t.path().startsWith("entity/equipment/")) {
            return t;
         }
      }

      return null;
   }

   public String material() {
      if (this.id.startsWith("diamond_")) {
         return "diamond";
      } else {
         return this.id.startsWith("netherite_") ? "netherite" : null;
      }
   }

   public Category counterpart() {
      String m = this.material();
      if (m == null) {
         return this;
      }

      Category other = byId((m.equals("diamond") ? "netherite_" : "diamond_") + this.id.substring(this.id.indexOf(95) + 1));
      return other != null ? other : this;
   }

   public String iconItemId() {
      return switch (this) {
         case SPEARS -> "iron_spear";
         case XP_BOTTLE -> "experience_bottle";
         case RAILS -> "rail";
         case FONT -> "writable_book";
         case BLOCK_BREAKING -> "netherite_pickaxe";
         case BUTTONS -> "stone_button";
         case WATER_LAVA -> "water_bucket";
         case ARROWS -> "arrow";
         case POTIONS -> "potion";
         case PARTICLES -> "blaze_powder";
         case GUI -> "chest";
         case HEARTS -> "red_dye";
         case HUNGER -> "cooked_beef";
         default -> this.id;
      };
   }

   public static Category byId(String id) {
      for (Category c : values()) {
         if (c.id.equals(id)) {
            return c;
         }
      }

      return null;
   }

   private static Category.Target t(String path, String... aliases) {
      return new Category.Target(path, List.of(aliases), null);
   }

   private static Category.Target region(int x, int y, int w, int h, String path, String... aliases) {
      return new Category.Target(path, List.of(aliases), new int[]{x, y, w, h});
   }

   public record Target(String path, List<String> aliases, int[] region) {
      public List<String> allPaths() {
         return Stream.concat(Stream.of(this.path), this.aliases.stream()).toList();
      }
   }
}
