package com.astra;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads kill messages that servers write in chat themselves (duel / practice servers like DuelPrac often don't let
 * the player really die, so there is no death event, only a line like "[Duels] » Steve was slain by Alex" or
 * "Alex hat Steve getötet"). English and German, with or without a server prefix in front.
 */
public final class KillChat {
   private static final String NAME = "(\\.?[A-Za-z0-9_]{2,17})";
   /** A server prefix before the message: "[Duels] ", "DUELS » ", "» ", "Game | ". */
   private static final String PREFIX = "^(?:(?:\\[[^\\]<>]{1,24}\\]|[A-Za-z0-9 ]{1,20}[|»]|[|»]) *){0,3}";
   private static final String END = "(?: *\\(.*\\))?[.!]*$";
   private static final String DE_DONE = "(?:besiegt|getötet|umgebracht|eliminiert|ausgeschaltet|gekillt)";
   private static final String EN_DID = "(?:killed|defeated|slain|eliminated|slew|beat|destroyed|finished)";
   private static final Pattern DE = Pattern.compile(PREFIX + NAME + " hat " + NAME + " " + DE_DONE + END);
   private static final Pattern EN = Pattern.compile(PREFIX + NAME + " (?:has )?" + EN_DID + " " + NAME + "(?: (?:using|with) .*)?" + END);
   private static final Pattern DE_BY = Pattern.compile(PREFIX + NAME + " wurde von " + NAME + " (?:.* )?" + DE_DONE + END);
   private static final Pattern EN_BY = Pattern.compile(
      PREFIX + NAME + " (?:was|has been|got) (?:blown up|slain|killed|shot|smashed|impaled|skewered|speared|fireballed|pummeled|defeated|eliminated|finished off|destroyed)(?: by)? "
         + NAME + "(?: (?:using|with) .*)?" + END
   );
   private static final Pattern ROUND = Pattern.compile(PREFIX + NAME + " (?:hat die Runde gewonnen|hat das Duell gewonnen|(?:has )?won the (?:round|duel|match))" + END);

   private KillChat() {
   }

   /** victim = who died ("" = you won a round, the victim isn't named); lost = you were the one who died. */
   public record Result(String victim, boolean lost) {
   }

   /** The kill in this message that concerns you (me = your name), or null. */
   public static Result read(String message, String me) {
      if (message == null || me == null || me.isEmpty() || message.length() > 600 || !message.contains(me)) {
         return null;
      }

      for (String raw : message.replaceAll("§.", "").split("\n")) {
         String line = raw.trim();
         if (line.isEmpty() || line.toLowerCase(Locale.ROOT).startsWith("[clan]") || line.contains("<")) {
            continue; // clan / player chat: someone talking about a kill isn't one
         }

         Matcher m = DE.matcher(line);
         if (!m.matches()) {
            m = EN.matcher(line);
         }

         if (m.matches()) {
            Result r = result(m.group(1), m.group(2), me);
            if (r != null) {
               return r;
            }

            continue;
         }

         m = DE_BY.matcher(line);
         if (!m.matches()) {
            m = EN_BY.matcher(line);
         }

         if (m.matches()) {
            Result r = result(m.group(2), m.group(1), me);
            if (r != null) {
               return r;
            }

            continue;
         }

         m = ROUND.matcher(line);
         if (m.matches() && m.group(1).equals(me)) {
            return new Result("", false);
         }
      }

      return null;
   }

   private static Result result(String winner, String loser, String me) {
      if (winner.equals(loser)) {
         return null;
      } else if (winner.equals(me)) {
         return new Result(loser, false);
      } else {
         return loser.equals(me) ? new Result(winner, true) : null;
      }
   }
}
