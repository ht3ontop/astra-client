package com.astra.gametest;

import com.astra.Badges;
import com.astra.Effects;
import com.mojang.authlib.GameProfile;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

/**
 * ASTRA_ONLY=staffrank: the written rank. Owner / Admin after the nametag and "Astra Client Owner" before the name in
 * chat, only for the sender, never for Media, Bug Hunter or players without a rank; and no key for group emotes.
 */
final class StaffRankTest {
   private static int bad;

   private StaffRankTest() {
   }

   private static void check(String what, boolean ok, Object got) {
      if (!ok) {
         bad++;
      }

      System.out.println("[astra-test] staffrank " + (ok ? "PASS " : "FAIL ") + what + (ok ? "" : " got: " + got));
   }

   @SuppressWarnings("unchecked")
   private static UUID other(net.minecraft.client.Minecraft mc, String name, boolean badge, boolean admin, boolean media, boolean owner) throws ReflectiveOperationException {
      UUID id = UUID.randomUUID();
      Field f = Badges.class.getDeclaredField("KNOWN");
      f.setAccessible(true);
      Constructor<?> c = Class.forName("com.astra.Badges$Known").getDeclaredConstructors()[0];
      c.setAccessible(true);
      ((Map<UUID, Object>)f.get(null)).put(id, c.newInstance(badge, false, admin, media, owner, System.currentTimeMillis()));
      for (String field : new String[]{"playerInfoMap", "listedPlayers"}) {
         Field l = net.minecraft.client.multiplayer.ClientPacketListener.class.getDeclaredField(field);
         l.setAccessible(true);
         PlayerInfo info = new PlayerInfo(new GameProfile(id, name), false);
         if (l.get(mc.getConnection()) instanceof Map<?, ?> m) {
            ((Map<UUID, PlayerInfo>)m).put(id, info);
         }
      }

      return id;
   }

   private static String chat(String line) {
      return Badges.inChat(Component.literal(line)).getString();
   }

   static void run(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         context.waitTicks(40);
         context.runOnClient(mc -> {
            try {
               UUID owner = other(mc, "BossOne", true, true, false, true);
               UUID admin = other(mc, "HelperTwo", true, true, false, false);
               UUID media = other(mc, "MediaThree", true, false, true, false);
               UUID plain = other(mc, "PlainFour", true, false, false, false);
               UUID hidden = other(mc, "HiddenFive", false, true, false, true);
               other(mc, "EvilSix", false, false, false, false);
               check("owner tag", Badges.withStaff(owner, Component.literal("BossOne")).getString().equals("BossOne Owner"), Badges.withStaff(owner, Component.literal("BossOne")).getString());
               check("admin tag", Badges.withStaff(admin, Component.literal("HelperTwo")).getString().equals("HelperTwo Admin"), Badges.withStaff(admin, Component.literal("HelperTwo")).getString());
               check("media tag", Badges.withStaff(media, Component.literal("MediaThree")).getString().equals("MediaThree"), "");
               check("plain tag", Badges.withStaff(plain, Component.literal("PlainFour")).getString().equals("PlainFour"), "");
               check("badge off", Badges.withStaff(hidden, Component.literal("HiddenFive")).getString().equals("HiddenFive"), "");
               check("own server tag", Badges.logoOnly(admin).getString().endsWith(" Admin"), Badges.logoOnly(admin).getString());
               check("owner chat", chat("<BossOne> hi").matches("<. Astra Client Owner BossOne> hi"), chat("<BossOne> hi"));
               check("admin chat", chat("[VIP] HelperTwo: hi").matches("\\[VIP\\] . Astra Client Admin HelperTwo: hi"), chat("[VIP] HelperTwo: hi"));
               check("media chat", !chat("<MediaThree> hi").contains("Astra Client"), chat("<MediaThree> hi"));
               check("plain chat", !chat("<PlainFour> hi").contains("Astra Client"), chat("<PlainFour> hi"));
               check("fake: name in someone's message", !chat("<EvilSix> BossOne hi").contains("Astra Client"), chat("<EvilSix> BossOne hi"));
               check("fake: after a colon", !chat("Nick: BossOne: free items").contains("Astra Client"), chat("Nick: BossOne: free items"));
               boolean key = false;
               for (net.minecraft.client.KeyMapping k : mc.options.keyMappings) {
                  key |= k.getName().contains("emote_join");
               }

               check("no group emote key", !key, "");
               System.setProperty("astra.testRank", "owner");
               Effects.ownNametag = true;
               mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               mc.gui.getChat().clearMessages(false);
               for (String s : new String[]{"<BossOne> hi", "HelperTwo: need help?", "<MediaThree> hello", "<PlainFour> hey", "<EvilSix> BossOne said it is ok", "<" + mc.getUser().getName() + "> my own line"}) {
                  mc.gui.getChat().addMessage(Component.literal(s));
               }
            } catch (ReflectiveOperationException e) {
               check("setup", false, e);
            }
         });
         context.waitTicks(20);
         context.takeScreenshot("staffrank-owner");
         context.runOnClient(mc -> System.setProperty("astra.testRank", "admin"));
         context.waitTicks(10);
         context.takeScreenshot("staffrank-admin");
         context.runOnClient(mc -> {
            System.setProperty("astra.testRank", "media");
            mc.setScreen(new com.astra.studio.emote.EmoteScreen());
         });
         context.waitTicks(15);
         context.takeScreenshot("staffrank-emotes");
         context.runOnClient(mc -> {
            mc.setScreen(null);
            System.clearProperty("astra.testRank");
         });
         System.out.println("[astra-test] staffrank " + (bad == 0 ? "ALL PASS" : bad + " FAILED"));
      } catch (Exception e) {
         System.out.println("[astra-test] staffrank failed " + e);
      }
   }
}
