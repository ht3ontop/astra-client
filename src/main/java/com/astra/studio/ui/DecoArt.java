package com.astra.studio.ui;

import java.util.LinkedHashMap;
import java.util.Map;

final class DecoArt {
   static Map<String, int[][]> all() {
      Map<String, int[][]> m = new LinkedHashMap<>();
      m.put("snow", soft(8, 1.0));
      m.put(
         "snowflake", grid(new String[]{"....#....", ".#..#..#.", "..#.#.#..", "...###...", "#########", "...###...", "..#.#.#..", ".#..#..#.", "....#...."})
      );
      m.put("petal", grid(new String[]{"..##..", ".####.", "####dd", ".##dd.", "..dd.."}));
      m.put("leaf", grid(new String[]{"....###", "...####", "..###dd", ".###dd.", ".#d#d..", "#.dd...", "#......"}));
      m.put("heart", grid(new String[]{".##.##.", "#h#####", "#######", ".####d.", "..##d..", "...#..."}));
      m.put("star", grid(new String[]{"...#...", "...#...", "..###..", "###h###", "..###..", "...#...", "...#..."}));
      m.put("confetti", grid(new String[]{"##", "##", "#d"}));
      m.put("rain", rain());
      return m;
   }

   private static int[][] grid(String[] rows) {
      int[][] px = new int[rows.length][rows[0].length()];

      for (int y = 0; y < rows.length; y++) {
         for (int x = 0; x < rows[y].length(); x++) {
            px[y][x] = switch (rows[y].charAt(x)) {
               case '#' -> -855310;
               case 'd' -> -3881788;
               case 'h' -> -1;
               default -> 0;
            };
         }
      }

      return px;
   }

   private static int[][] soft(int size, double falloff) {
      int[][] px = new int[size][size];
      double c = (size - 1) / 2.0;

      for (int y = 0; y < size; y++) {
         for (int x = 0; x < size; x++) {
            double d = Math.hypot(x - c, y - c) / (size / 2.0);
            double a = Math.max(0.0, 1.0 - Math.pow(d, falloff));
            px[y][x] = (int)Math.round(a * 255.0) << 24 | 16777215;
         }
      }

      return px;
   }

   private static int[][] rain() {
      int[][] px = new int[16][2];

      for (int y = 0; y < 16; y++) {
         int a = (int)Math.round(255.0 * Math.pow(y / 15.0, 1.4));
         px[y][0] = a << 24 | 16777215;
         px[y][1] = a / 2 << 24 | 16777215;
      }

      return px;
   }

   private DecoArt() {
   }
}
