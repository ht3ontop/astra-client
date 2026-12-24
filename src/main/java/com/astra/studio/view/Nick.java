package com.astra.studio.view;

import java.util.Arrays;
import java.util.Optional;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.client.Minecraft;
import net.minecraft.util.FormattedCharSink;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.network.chat.FormattedText.ContentConsumer;
import net.minecraft.network.chat.FormattedText.StyledContentConsumer;

public final class Nick {
   private static final String RAW = "astrax:raw";

   public static Component raw(String text) {
      return Component.literal(text).withStyle(s -> s.withInsertion("astrax:raw"));
   }

   private static boolean isRaw(Style style) {
      return style != null && "astrax:raw".equals(style.getInsertion());
   }

   private static String[] pair() {
      ModConfig c = ModConfig.get();
      if (c.nickOn && c.nickName != null && !c.nickName.isBlank() && AccessControl.isAllowed()) {
         String real = Minecraft.getInstance().getUser().getName();
         String nick = c.nickName.trim();
         return real != null && !real.isEmpty() && !real.equals(nick) ? new String[]{real, nick} : null;
      } else {
         return null;
      }
   }

   public static boolean active() {
      return pair() != null;
   }

   public static String apply(String text) {
      if (text != null && !text.isEmpty()) {
         String[] p = pair();
         return p != null && text.contains(p[0]) ? text.replace(p[0], p[1]) : text;
      } else {
         return text;
      }
   }

   public static FormattedText apply(FormattedText text) {
      return text != null && pair() != null ? new FormattedText() {
         public <T> Optional<T> visit(ContentConsumer<T> consumer) {
            return text.visit(s -> consumer.accept(Nick.apply(s)));
         }

         public <T> Optional<T> visit(StyledContentConsumer<T> consumer, Style style) {
            return text.visit((st, s) -> consumer.accept(st, Nick.isRaw(st) ? s : Nick.apply(s)), style);
         }
      } : text;
   }

   public static FormattedCharSequence apply(FormattedCharSequence seq) {
      String[] p = pair();
      if (seq != null && p != null) {
         int[] from = p[0].codePoints().toArray();
         int[] to = p[1].codePoints().toArray();
         return sink -> {
            Nick.Replacer r = new Nick.Replacer(sink, from, to);
            return seq.accept(r) && r.flush();
         };
      } else {
         return seq;
      }
   }

   private Nick() {
   }

   private static final class Replacer implements FormattedCharSink {
      private final FormattedCharSink out;
      private final int[] from;
      private final int[] to;
      private final int[] bufIndex;
      private final int[] bufChar;
      private final Style[] bufStyle;
      private int matched;

      Replacer(FormattedCharSink out, int[] from, int[] to) {
         this.out = out;
         this.from = from;
         this.to = to;
         this.bufIndex = new int[from.length];
         this.bufChar = new int[from.length];
         this.bufStyle = new Style[from.length];
      }

      public boolean accept(int index, Style style, int codePoint) {
         if (Nick.isRaw(style)) {
            return this.flush() && this.out.accept(index, style, codePoint);
         } else if (codePoint != this.from[this.matched]) {
            if (this.matched == 0) {
               return this.out.accept(index, style, codePoint);
            } else {
               int n = this.matched;
               int[] idx = Arrays.copyOf(this.bufIndex, n);
               int[] chars = Arrays.copyOf(this.bufChar, n);
               Style[] styles = Arrays.copyOf(this.bufStyle, n);
               this.matched = 0;
               if (!this.out.accept(idx[0], styles[0], chars[0])) {
                  return false;
               } else {
                  for (int k = 1; k < n; k++) {
                     if (!this.accept(idx[k], styles[k], chars[k])) {
                        return false;
                     }
                  }

                  return this.accept(index, style, codePoint);
               }
            }
         } else {
            this.bufIndex[this.matched] = index;
            this.bufStyle[this.matched] = style;
            this.bufChar[this.matched] = codePoint;
            this.matched++;
            if (this.matched == this.from.length) {
               this.matched = 0;

               for (int cp : this.to) {
                  if (!this.out.accept(this.bufIndex[0], this.bufStyle[0], cp)) {
                     return false;
                  }
               }
            }

            return true;
         }
      }

      boolean flush() {
         int n = this.matched;
         this.matched = 0;

         for (int i = 0; i < n; i++) {
            if (!this.out.accept(this.bufIndex[i], this.bufStyle[i], this.bufChar[i])) {
               return false;
            }
         }

         return true;
      }
   }
}
