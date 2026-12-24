package com.astra.studio;

import java.util.ArrayList;
import java.util.List;
import com.astra.studio.importer.PackImporter;
import com.astra.studio.view.CustomSkies;

/** The styles in the Studio menu: Astra's own styles, packs you imported, and your own skies. */
public final class StyleCatalog {
   /** No styles are built into this list any more: they come from Astra (AstraBridge). */
   public static final List<StyleCatalog.Style> ALL = List.of();

   public static List<StyleCatalog.Style> of(StyleCatalog.Category category) {
      List<StyleCatalog.Style> out = new ArrayList<>(CustomSkies.styles(category));
      out.addAll(PackImporter.styles(category));
      out.addAll(AstraBridge.styles(category));
      return out;
   }

   public static List<StyleCatalog.Style> all() {
      List<StyleCatalog.Style> out = new ArrayList<>();

      for (StyleCatalog.Category c : StyleCatalog.Category.values()) {
         out.addAll(PackImporter.styles(c));
         out.addAll(AstraBridge.styles(c));
      }

      out.addAll(CustomSkies.styles(StyleCatalog.Category.SKY));
      return out;
   }

   private StyleCatalog() {
   }

   public static enum Category {
      OBSIDIAN("obsidian", "Obsidian", "Obsidian"),
      CRYSTAL("crystal", "Crystals", "Crystals"),
      ANCHOR("anchor", "Anchors", "Anker"),
      GLOWSTONE("glowstone", "Glowstone", "Glowstone"),
      SNOW("snow", "Snow", "Schnee"),
      GRASS("grass", "Grass Block", "Grasblock"),
      STONE("stone", "Stone", "Stein"),
      DEEPSLATE("deepslate", "Deepslate", "Tiefenschiefer"),
      TOTEM("totem", "Totems", "Totems"),
      PEARL("pearl", "Pearls", "Perlen"),
      XPBOTTLE("xpbottle", "XP Bottles", "XP-Flaschen"),
      GAPPLE("gapple", "Normal Golden Apples", "Normale Goldäpfel"),
      EGAPPLE("egapple", "Enchanted Golden Apples", "Verzauberte Goldäpfel"),
      NETHERITE_SWORD("netheritesword", "Netherite Sword", "Netherite-Schwert"),
      DIAMOND_SWORD("diamondsword", "Diamond Sword", "Diamant-Schwert"),
      NETHERITE_AXE("netheriteaxe", "Netherite Axe", "Netherite-Axt"),
      DIAMOND_AXE("diamondaxe", "Diamond Axe", "Diamant-Axt"),
      NETHERITE_PICKAXE("netheritepickaxe", "Netherite Pickaxe", "Netherite-Spitzhacke"),
      DIAMOND_PICKAXE("diamondpickaxe", "Diamond Pickaxe", "Diamant-Spitzhacke"),
      NETHERITE_SHOVEL("netheriteshovel", "Netherite Shovel", "Netherite-Schaufel"),
      DIAMOND_SHOVEL("diamondshovel", "Diamond Shovel", "Diamant-Schaufel"),
      MACE("mace", "Mace", "Mace"),
      TRIDENT("trident", "Tridents", "Dreizacke"),
      BOW("bow", "Bows", "Bögen"),
      CROSSBOW("crossbow", "Crossbows", "Armbrüste"),
      WINDCHARGE("windcharge", "Wind Charges", "Windkugeln"),
      COBWEB("cobweb", "Cobwebs", "Spinnennetze"),
      BLOCKBREAK("blockbreak", "Block Breaking", "Abbau-Animation"),
      FIRE("fire", "Fire", "Feuer"),
      NETHERITE_ARMOR("netheritearmor", "Netherite Armor", "Netherite-Rüstung"),
      DIAMOND_ARMOR("diamondarmor", "Diamond Armor", "Diamant-Rüstung"),
      ARMOR("armor", "Other Armor", "Andere Rüstung"),
      ELYTRA("elytra", "Elytra", "Elytra"),
      FIREWORK("firework", "Firework Rockets", "Feuerwerksraketen"),
      GLINT("glint", "Glint", "Glint"),
      SHIELD("shield", "Shields", "Schilde"),
      INVENTORY("inventory", "Inventory", "Inventar"),
      GUI("gui", "GUI & Buttons", "GUI & Knöpfe"),
      HOTBAR("hotbar", "Hotbar", "Hotbar"),
      HEARTS("hearts", "Hearts", "Herzen"),
      HUNGER("hunger", "Hunger", "Hungerkeulen"),
      CROSSHAIR("crosshair", "Crosshair", "Fadenkreuz"),
      FONT("font", "Font", "Schrift"),
      SKY("sky", "Sky", "Himmel"),
      ORE("ore", "Ores", "Erze"),
      PARTICLE("particle", "Particles", "Partikel"),
      ARROW("arrow", "Arrows", "Pfeile"),
      LIQUID("liquid", "Water & Lava", "Wasser & Lava"),
      POTION("potion", "Potions", "Tränke"),
      TNT("tnt", "TNT", "TNT"),
      LEVER("lever", "Levers", "Hebel");

      public final String id;
      public final String label;
      public final String labelDe;

      private Category(String id, String label, String labelDe) {
         this.id = id;
         this.label = label;
         this.labelDe = labelDe;
      }
   }

   public record Style(StyleCatalog.Category category, String id, String label, boolean imported) {
      public Style(StyleCatalog.Category category, String id, String label) {
         this(category, id, label, false);
      }

      public String packName() {
         return this.category.id + "_" + this.id;
      }
   }
}
