package com.astra.studio.online;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TextFilter {
   public static final int MAX = 40;
   public static final int LONG = 80;
   private static final List<TextFilter.Rule> RULES = load();
   private static final Map<String, String> CACHE = new LinkedHashMap<String, String>(64, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<String, String> e) {
         return this.size() > 128;
      }
   };
   private static final Pattern DOUBLE = Pattern.compile("(.)\\1+");

   private TextFilter() {
   }

   private static List<TextFilter.Rule> load() {
      List<TextFilter.Rule> out = new ArrayList<>();

      try {
         label88: {
            Object var9;
            try (InputStream in = TextFilter.class.getResourceAsStream("/assets/astrax/wordfilter.txt")) {
               if (in != null) {
                  BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));

                  for (String line = r.readLine(); line != null; line = r.readLine()) {
                     String l = line.trim();
                     if (!l.isEmpty() && !l.startsWith("#")) {
                        TextFilter.Kind k = l.startsWith("=") ? TextFilter.Kind.WHOLE : (l.startsWith("~") ? TextFilter.Kind.PHRASE : TextFilter.Kind.PART);
                        out.add(new TextFilter.Rule(k, Pattern.compile(k == TextFilter.Kind.PART ? l : l.substring(1))));
                     }
                  }
                  break label88;
               }

               var9 = out;
            }

            return (List<TextFilter.Rule>)var9;
         }
      } catch (Exception var8) {
         out.clear();
      }

      return out;
   }

   public static int rules() {
      return RULES.size();
   }

   public static String clean(String raw) {
      return clean(raw, 40);
   }

   public static String clean(String raw, int max) {
      if (raw != null && !raw.isEmpty() && !RULES.isEmpty()) {
         synchronized (CACHE) {
            return CACHE.computeIfAbsent((char)max + raw, k -> mask(tidy(raw, max)));
         }
      } else {
         return "";
      }
   }

   static String tidy(String raw, int max) {
      StringBuilder b = new StringBuilder();

      for (int i = 0; i < raw.length() && b.length() < max; i++) {
         char c = raw.charAt(i);
         if (!Character.isWhitespace(c) && !Character.isSpaceChar(c)) {
            if (allowed(c)) {
               b.append(c);
            }
         } else if (!b.isEmpty() && b.charAt(b.length() - 1) != ' ') {
            b.append(' ');
         }
      }

      return b.toString().trim();
   }

   private static boolean allowed(char c) {
      if (c != 167 && (c < 4053 || c > 4056) && (c < 9312 || c > 9471) && (c < 12800 || c > 13311)) {
         if (Character.isLetter(c)) {
            return c <= 383;
         } else if (Character.isDigit(c)) {
            return c <= '9';
         } else {
            return switch (Character.getType(c)) {
               case 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30 -> true;
               default -> false;
            };
         }
      } else {
         return false;
      }
   }

   public static String maskRoles(String text, Collection<String> names) {
      if (text != null && !text.isEmpty() && !names.isEmpty()) {
         Set<String> want = new HashSet<>();
         int longest = 0;

         for (String n : names) {
            String w = roleWord(n, 0, n.length());
            if (w.length() >= 2) {
               want.add(w);
               longest = Math.max(longest, w.length());
            }
         }

         if (want.isEmpty()) {
            return text;
         } else {
            List<int[]> parts = new ArrayList<>();
            int i = 0;

            while (i < text.length()) {
               if (letter(text.charAt(i), 'i') == 0) {
                  i++;
               } else {
                  int e = i;

                  while (e < text.length() && letter(text.charAt(e), 'i') != 0) {
                     e++;
                  }

                  parts.add(new int[]{i, e});
                  i = e;
               }
            }

            boolean[] bad = new boolean[text.length()];

            for (int ix = 0; ix < parts.size(); ix++) {
               for (int j = ix; j < parts.size(); j++) {
                  int a = parts.get(ix)[0];
                  int b = parts.get(j)[1];
                  boolean all = ix == 0 && j == parts.size() - 1;
                  int nx = role(text, a, b, all, want, bad);

                  while (a < b && !Character.isLetter(text.charAt(a))) {
                     a++;
                  }

                  while (b > a && !Character.isLetter(text.charAt(b - 1))) {
                     b--;
                  }

                  if (b > a && (a != parts.get(ix)[0] || b != parts.get(j)[1])) {
                     role(text, a, b, all, want, bad);
                  }

                  if (nx > longest + 6) {
                     break;
                  }
               }
            }

            StringBuilder b = new StringBuilder(text);

            for (int ix = 0; ix < bad.length; ix++) {
               if (bad[ix] && b.charAt(ix) != ' ') {
                  b.setCharAt(ix, '*');
               }
            }

            return b.toString();
         }
      } else {
         return text;
      }
   }

   private static int role(String text, int from, int to, boolean all, Set<String> want, boolean[] bad) {
      String w = roleWord(text, from, to);
      if (want.contains(w) && (all || w.length() > 3)) {
         Arrays.fill(bad, from, to, true);
      }

      return w.length();
   }

   private static String roleWord(String s, int from, int to) {
      StringBuilder w = new StringBuilder();

      for (int i = from; i < to; i++) {
         char l = letter(s.charAt(i), 'i');
         if (l != 0) {
            w.append(l);
         }
      }

      return DOUBLE.matcher(w.toString().replace('l', 'i').replace("vv", "w").replace("rn", "m")).replaceAll("$1");
   }

   static String mask(String text) {
      boolean[] bad = new boolean[text.length()];
      List<int[]> tokens = new ArrayList<>();
      int i = 0;

      while (i < text.length()) {
         if (text.charAt(i) == ' ') {
            i++;
         } else {
            int e = i;

            while (e < text.length() && text.charAt(e) != ' ') {
               e++;
            }

            tokens.add(new int[]{i, e});
            i = e;
         }
      }

      for (int[] t : tokens) {
         for (int[] part : parts(text, t[0], t[1])) {
            word(text, part[0], part[1], bad);
         }
      }

      i = 0;

      while (i < tokens.size()) {
         int e = i;

         while (e < tokens.size() && letters(text, tokens.get(e)[0], tokens.get(e)[1]) <= 2) {
            e++;
         }

         if (e - i >= 3) {
            word(text, tokens.get(i)[0], tokens.get(e - 1)[1], bad);
         }

         i = Math.max(e, i + 1);
      }

      for (char one : new char[]{'i', 'l'}) {
         check(text, 0, text.length(), one, true, bad);
      }

      StringBuilder b = new StringBuilder(text);

      for (int ix = 0; ix < bad.length; ix++) {
         if (bad[ix] && b.charAt(ix) != ' ') {
            b.setCharAt(ix, '*');
         }
      }

      return b.toString();
   }

   private static List<int[]> parts(String s, int from, int to) {
      List<int[]> out = new ArrayList<>();
      int i = from;

      while (i < to) {
         if (letter(s.charAt(i), 'i') == 0) {
            i++;
         } else {
            int e = i;

            while (e < to && letter(s.charAt(e), 'i') != 0) {
               e++;
            }

            out.add(new int[]{i, e});
            i = e;
         }
      }

      boolean split = out.size() > 1;

      for (int[] p : out) {
         split &= p[1] - p[0] >= 4;
      }

      return split ? out : List.of(new int[]{from, to});
   }

   private static int letters(String s, int from, int to) {
      int n = 0;

      for (int i = from; i < to; i++) {
         if (letter(s.charAt(i), 'i') != 0) {
            n++;
         }
      }

      return n;
   }

   private static void word(String s, int from, int to, boolean[] bad) {
      int a = from;
      int b = to;

      while (a < b && !Character.isLetter(s.charAt(a))) {
         a++;
      }

      while (b > a && !Character.isLetter(s.charAt(b - 1))) {
         b--;
      }

      for (char one : new char[]{'i', 'l'}) {
         check(s, from, to, one, false, bad);
         if (b > a && (a != from || b != to)) {
            check(s, a, b, one, false, bad);
         }
      }
   }

   private static void check(String s, int from, int to, char one, boolean phrases, boolean[] bad) {
      StringBuilder norm = new StringBuilder();
      int[] at = new int[to - from];

      for (int i = from; i < to; i++) {
         char l = letter(s.charAt(i), one);
         if (l != 0) {
            at[norm.length()] = i;
            norm.append(l);
         }
      }

      if (norm.length() >= 2) {
         for (TextFilter.Rule r : RULES) {
            if (r.kind() == TextFilter.Kind.PHRASE == phrases) {
               Matcher m = r.pattern().matcher(norm);
               if (r.kind() != TextFilter.Kind.WHOLE) {
                  while (m.find()) {
                     mark(bad, at[m.start()], at[m.end() - 1]);
                  }
               } else if (m.matches()) {
                  mark(bad, at[0], at[norm.length() - 1]);
               }
            }
         }
      }
   }

   private static void mark(boolean[] bad, int first, int last) {
      for (int i = first; i <= last; i++) {
         bad[i] = true;
      }
   }

   private static char letter(char c, char one) {
      switch (c) {
         case '!':
         case '1':
         case '|':
            return one;
         case '$':
         case '5':
         case 'ß':
            return 's';
         case '0':
            return 'o';
         case '2':
         case '6':
            return c;
         case '3':
         case '€':
            return 'e';
         case '4':
         case '@':
            return 'a';
         case '7':
            return 't';
         case '8':
            return 'b';
         case '9':
            return 'g';
         case 'Ø':
         case 'ø':
            return 'o';
         case 'ı':
            return 'i';
         case 'Ł':
         case 'ł':
            return 'l';
         default:
            if (!Character.isLetter(c)) {
               return '\u0000';
            } else {
               char d = Normalizer.normalize(String.valueOf(c), Form.NFD).toLowerCase(Locale.ROOT).charAt(0);
               return d >= 'a' && d <= 'z' ? d : '\u0000';
            }
      }
   }

   private static enum Kind {
      PART,
      WHOLE,
      PHRASE;
   }

   private record Rule(TextFilter.Kind kind, Pattern pattern) {
   }
}
