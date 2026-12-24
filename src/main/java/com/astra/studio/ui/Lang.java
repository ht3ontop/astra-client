package com.astra.studio.ui;

import java.util.Map;
import com.astra.studio.StyleCatalog;
import com.astra.studio.config.ModConfig;

public final class Lang {
   private static final Map<String, String> COLORS_DE = Map.ofEntries(
      Map.entry("Red", "Rot"),
      Map.entry("Burgundy", "Bordeaux"),
      Map.entry("Coral", "Koralle"),
      Map.entry("Orange", "Orange"),
      Map.entry("Peach", "Pfirsich"),
      Map.entry("Gold", "Gold"),
      Map.entry("Yellow", "Gelb"),
      Map.entry("Lime", "Limette"),
      Map.entry("Green", "Grün"),
      Map.entry("Dark Green", "Dunkelgrün"),
      Map.entry("Mint", "Mint"),
      Map.entry("Turquoise", "Türkis"),
      Map.entry("Cyan", "Cyan"),
      Map.entry("Sky Blue", "Himmelblau"),
      Map.entry("Blue", "Blau"),
      Map.entry("Dark Blue", "Dunkelblau"),
      Map.entry("Lavender", "Lavendel"),
      Map.entry("Purple", "Lila"),
      Map.entry("Violet", "Violett"),
      Map.entry("Magenta", "Magenta"),
      Map.entry("Pink", "Pink"),
      Map.entry("Light Pink", "Hellrosa"),
      Map.entry("Brown", "Braun"),
      Map.entry("Beige", "Beige"),
      Map.entry("White", "Weiß"),
      Map.entry("Silver", "Silber"),
      Map.entry("Gray", "Grau"),
      Map.entry("Dark Gray", "Dunkelgrau"),
      Map.entry("Black", "Schwarz"),
      Map.entry("Light Green", "Hellgrün"),
      Map.entry("Salmon", "Lachs"),
      Map.entry("Light Blue", "Hellblau"),
      Map.entry("Ice Blue", "Eisblau"),
      Map.entry("Dusty Rose", "Altrosa"),
      Map.entry("Copper", "Kupfer"),
      Map.entry("Wine", "Weinrot"),
      Map.entry("Lilac", "Flieder"),
      Map.entry("Clear", "Klar")
   );
   private static final Map<String, String> NAMES_DE = Map.ofEntries(
      Map.entry("Classic Plus", "Klassisches Plus"),
      Map.entry("Gap Plus", "Plus mit Lücke"),
      Map.entry("Gap Plus Dot", "Plus mit Punkt"),
      Map.entry("Dot", "Punkt"),
      Map.entry("Circle", "Kreis"),
      Map.entry("Circle Dot", "Kreis mit Punkt"),
      Map.entry("Scope", "Zielfernrohr"),
      Map.entry("Scope Bold", "Zielfernrohr fett"),
      Map.entry("Corners", "Ecken"),
      Map.entry("T-Shape", "T-Form"),
      Map.entry("Arrow", "Pfeil"),
      Map.entry("Diamond", "Raute"),
      Map.entry("Square", "Quadrat"),
      Map.entry("Pink Glow", "Pink-Leuchten"),
      Map.entry("Blue Glow", "Blau-Leuchten"),
      Map.entry("Red Glow", "Rot-Leuchten"),
      Map.entry("Green Glow", "Grün-Leuchten"),
      Map.entry("Gold Glow", "Gold-Leuchten"),
      Map.entry("White Glow", "Weiß-Leuchten"),
      Map.entry("Rainbow", "Regenbogen")
   );

   public static boolean german() {
      return "de".equals(ModConfig.get().language);
   }

   public static String t(String en, String de) {
      return german() ? de : en;
   }

   public static String category(StyleCatalog.Category c) {
      return german() ? c.labelDe : c.label;
   }

   public static String style(StyleCatalog.Style s) {
      return german() ? styleDe(s.label()) : s.label();
   }

   public static String styleDe(String label) {
      String named = NAMES_DE.get(label);
      if (named != null) {
         return named;
      } else {
         String base = label;
         String number = "";
         int space = label.lastIndexOf(32);
         if (space > 0 && label.substring(space + 1).chars().allMatch(Character::isDigit)) {
            base = label.substring(0, space);
            number = label.substring(space);
         }

         String de = COLORS_DE.get(base);
         return de == null ? label : de + number;
      }
   }

   private Lang() {
   }
}
