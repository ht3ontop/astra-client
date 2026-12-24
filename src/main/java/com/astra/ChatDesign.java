package com.astra;

/**
 * Chat Design: new messages slide in smoothly instead of jumping, the chat background gets your own
 * colour and opacity, and the box you type in becomes a rounded card with an accent edge.
 */
public final class ChatDesign {
   private static long lastMessage;

   private ChatDesign() {
   }

   public static void messageAdded() {
      lastMessage = System.nanoTime();
   }

   /** How far (in chat lines, 0..1) the chat is still pushed down by the newest message. */
   public static float slide() {
      if (!Effects.chatDesign || !Effects.chatSmooth || lastMessage == 0L) {
         return 0.0F;
      }

      float t = (System.nanoTime() - lastMessage) / (Math.max(60, Effects.chatSmoothMs) * 1_000_000.0F);
      if (t >= 1.0F) {
         return 0.0F;
      }

      float u = 1.0F - Math.max(0.0F, t);
      return u * u * u;
   }

   /** The colour for a chat background fill (keeps the game's fading). */
   public static int background(int vanilla) {
      if (!Effects.chatDesign || Effects.chatBgOpacity < 0) {
         return vanilla;
      }

      float fade = ((vanilla >>> 24) & 0xFF) / 127.0F;
      int a = Math.round(Math.min(1.0F, fade) * Effects.chatBgOpacity * 2.55F);
      return Math.max(0, Math.min(255, a)) << 24 | Effects.chatBgColor & 0xFFFFFF;
   }
}
