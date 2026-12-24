package com.astra.studio.access;

import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;

/** Who may use the Studio features: Astra+ (like cosmetics and emotes). No keys, no online check. */
public final class AccessControl {
   private AccessControl() {
   }

   public static boolean isAllowed() {
      return com.astra.Plus.has();
   }

   public static boolean recheck() {
      return isAllowed();
   }

   public static boolean useAccount(String uuid) {
      return false;
   }

   public static boolean hasAccess(String uuid) {
      return isAllowed();
   }

   public static boolean setAccess(String uuid, boolean ok, int days) {
      return false;
   }

   public static boolean isBanned() {
      return false;
   }

   public static boolean setBanned(String uuid, boolean banned) {
      return false;
   }

   public static String sessionUuid() {
      Minecraft client = Minecraft.getInstance();
      UUID id = client != null && client.getUser() != null ? client.getUser().getProfileId() : null;
      return id == null ? null : id.toString().replace("-", "").toLowerCase(Locale.ROOT);
   }
}
