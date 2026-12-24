package com.astra.compat;

import net.minecraft.ChatFormatting;

/** ChatFormatting helpers: 26.x took the colours, names and codes off ChatFormatting. */
public final class Fmt {
   private Fmt() {
   }

   public static boolean isColor(ChatFormatting f) {
      //#if MC >= 26.1
      //$$ return f.ordinal() <= ChatFormatting.WHITE.ordinal();
      //#else
      return f.isColor();
      //#endif
   }

   public static char code(ChatFormatting f) {
      //#if MC >= 26.1
      //$$ return f.toString().charAt(1);
      //#else
      return f.getChar();
      //#endif
   }

   /** The colour's RGB, or null for a format that is no colour. */
   public static Integer color(ChatFormatting f) {
      //#if MC >= 26.1
      //$$ return isColor(f) ? net.minecraft.network.chat.TextColor.fromLegacyFormat(f).getValue() : null;
      //#else
      return f.getColor();
      //#endif
   }

   /** A team's colour as RGB, or null when it has none. */
   public static Integer teamColor(net.minecraft.world.scores.Team team) {
      //#if MC >= 26.1
      //$$ return team.getColor().map(c -> c.rgb()).orElse(null);
      //#else
      return color(team.getColor());
      //#endif
   }

   /** By its lower-case name ("dark_red"), as TextColor.serialize() gives it. */
   public static ChatFormatting byName(String name) {
      //#if MC >= 26.1
      //$$ try {
      //$$    return ChatFormatting.valueOf(name.toUpperCase(java.util.Locale.ROOT));
      //$$ } catch (IllegalArgumentException e) {
      //$$    return null;
      //$$ }
      //#else
      return ChatFormatting.getByName(name);
      //#endif
   }
}
