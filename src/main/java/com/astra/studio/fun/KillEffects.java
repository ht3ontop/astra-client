package com.astra.studio.fun;

import it.unimi.dsi.fastutil.ints.IntList;
import java.util.List;
import java.util.Random;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.online.DiscordLink;
import com.astra.studio.perf.FpsSaver;
import com.astra.studio.ui.Lang;
import com.astra.studio.view.KillShow;
import com.astra.studio.view.TotemRings;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.RandomSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.item.component.FireworkExplosion.Shape;

public final class KillEffects {
   public static final List<KillEffects.Effect> ALL = List.of(
      new KillEffects.Effect("lightning", "Lightning", "Blitz"),
      new KillEffects.Effect("totem", "Totem burst", "Totem-Explosion"),
      new KillEffects.Effect("firework", "Firework", "Feuerwerk"),
      new KillEffects.Effect("blood", "Blood", "Blut"),
      new KillEffects.Effect("flames", "Flame pillar", "Flammen-Säule"),
      new KillEffects.Effect("souls", "Souls", "Seelen"),
      new KillEffects.Effect("hearts", "Hearts", "Herzen"),
      new KillEffects.Effect("ender", "Ender", "Ender"),
      new KillEffects.Effect("explosion", "Explosion", "Explosion"),
      new KillEffects.Effect("astra", "Astra", "Astra"),
      new KillEffects.Effect("shockwave", "Shockwave", "Shockwave"),
      new KillEffects.Effect("neonbolt", "Neon bolt", "Neon-Blitz"),
      new KillEffects.Effect("blackhole", "Black hole", "Schwarzes Loch"),
      new KillEffects.Effect("glass", "Glass", "Glas"),
      new KillEffects.Effect("lightbeam", "Light beam", "Lichtsäule"),
      new KillEffects.Effect("icecrystal", "Ice crystal", "Eis-Kristall"),
      new KillEffects.Effect("pixel", "Pixel decay", "Pixel-Zerfall"),
      new KillEffects.Effect("frost", "Frost", "Frost"),
      new KillEffects.Effect("smoke", "Smoke cloud", "Rauchwolke"),
      new KillEffects.Effect("sculk", "Sculk", "Sculk"),
      new KillEffects.Effect("petals", "Petals", "Blütenblätter"),
      new KillEffects.Effect("grave", "Gravestone", "Grabstein"),
      new KillEffects.Effect("storm", "Storm cloud", "Gewitterwolke"),
      new KillEffects.Effect("flowers", "Flower circle", "Blumenkreis"),
      new KillEffects.Effect("lavacrack", "Lava crack", "Lava-Riss"),
      new KillEffects.Effect("heartbreak", "Broken heart", "Herz zerbricht"),
      new KillEffects.Effect("butterflies", "Butterflies", "Schmetterlinge"),
      new KillEffects.Effect("prem_goldrain", "★ Gold rain", "★ Goldregen"),
      new KillEffects.Effect("prem_krone", "★ Crown", "★ Krone"),
      new KillEffects.Effect("prem_firework", "★ Big fireworks", "★ Großes Feuerwerk"),
      new KillEffects.Effect("prem_supernova", "★ Supernova", "★ Supernova"),
      new KillEffects.Effect("prem_riss", "★ Dimension rift", "★ Dimensionsriss"),
      new KillEffects.Effect("prem_meteor", "★ Meteor", "★ Meteor"),
      new KillEffects.Effect("prem_wirbel", "★ Tornado", "★ Wirbelsturm"),
      new KillEffects.Effect("prem_phoenix", "★ Phoenix", "★ Phönix"),
      new KillEffects.Effect("prem_schwerter", "★ Sword rain", "★ Schwerterregen"),
      new KillEffects.Effect("prem_geisterdrache", "★ Ghost dragon", "★ Geister-Drache"),
      new KillEffects.Effect("prem_sternbild", "★ Constellation", "★ Sternbild")
   );
   private static final Random RAND = new Random();
   private static int run;
   private static int previewId;
   private static long previewEnd;
   private static Screen previewBack;

   public static boolean locked(String id) {
      return id != null && id.startsWith("prem_") && !DiscordLink.has(32);
   }

   public static boolean active() {
      return ModConfig.get().killEffectOn && AccessControl.isAllowed() && !FpsSaver.off("effects");
   }

   public static boolean mobs() {
      return active() && ModConfig.get().killEffectMobs;
   }

   public static void onKill(LivingEntity victim) {
      if (active()) {
         run++;
         play(
            pick(victim instanceof Player),
            victim.getX(),
            victim.getY(),
            victim.getZ(),
            victim.getBbHeight(),
            victim.getId()
         );
      }
   }

   /** A player kill known only by where it happened (duel servers' chat lines). */
   public static void onKill(net.minecraft.world.phys.Vec3 at, float height) {
      if (active()) {
         run++;
         play(pick(true), at.x, at.y, at.z, height, 0);
      }
   }

   static String pick(boolean player) {
      ModConfig c = ModConfig.get();
      String id = c.killEffect;
      if (!player && c.killEffectMobOwn) {
         id = c.killEffectMob;
      } else if (c.killEffectRandom) {
         List<String> pool = ALL.stream()
            .map(KillEffects.Effect::id)
            .filter(e -> !locked(e))
            .filter(e -> !c.killEffectRandomFavs || c.killEffectFavs.isEmpty() || c.killEffectFavs.contains(e))
            .toList();
         if (!pool.isEmpty()) {
            id = pool.get(RAND.nextInt(pool.size()));
         }
      }

      if (c.killEffectStreak) {
         String big = streakEffect(run);
         if (big != null) {
            id = big;
         }
      }

      return locked(id) ? "firework" : id;
   }

   static String streakEffect(int n) {
      if (n >= 10 && n % 5 == 0) {
         return locked("prem_supernova") ? "blackhole" : "prem_supernova";
      } else if (n == 5) {
         return "storm";
      } else {
         return n == 3 ? "lightbeam" : null;
      }
   }

   public static void resetRun() {
      run = 0;
   }

   public static String pickForTest(boolean player) {
      return pick(player);
   }

   public static void setRunForTest(int n) {
      run = n;
   }

   public static boolean isPreview(Entity e) {
      return previewId != 0 && e != null && e.getId() == previewId;
   }

   public static void show(String id) {
      if (ModConfig.get().killEffectPreview) {
         preview(id);
      } else {
         test(id);
      }
   }

   public static void preview(String id) {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      LocalPlayer p = mc.player;
      if (level != null && p != null) {
         endPreview(level);
         Vec3 at = p.position().add(p.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(4.0));
         ArmorStand stand = (ArmorStand)EntityType.ARMOR_STAND.create(level, EntitySpawnReason.TRIGGERED);
         if (stand == null) {
            test(id);
         } else {
            float face = p.getYRot() + 180.0F;
            stand.setId(-300000 - level.getRandom().nextInt(100000));
            stand.setPos(at.x, p.getY(), at.z);
            stand.setYRot(face);
            stand.yRotO = face;
            stand.yBodyRot = face;
            stand.yBodyRotO = face;
            stand.setYHeadRot(face);
            level.addEntity(stand);
            previewId = stand.getId();
            previewBack = mc.screen;
            previewEnd = Util.getMillis() + Math.round(KillShow.lifeOf(id) * 1000.0F) + 400L;
            mc.setScreen(null);
            play(id, at.x, p.getY(), at.z, stand.getBbHeight(), previewId);
         }
      }
   }

   public static void tickPreview(Minecraft mc) {
      if (previewId != 0) {
         if (mc.level == null) {
            previewId = 0;
            previewBack = null;
         } else if (Util.getMillis() >= previewEnd) {
            Screen back = previewBack;
            endPreview(mc.level);
            if (mc.screen == null && back != null) {
               mc.setScreen(back);
            }
         }
      }
   }

   private static void endPreview(ClientLevel level) {
      if (previewId != 0) {
         level.removeEntity(previewId, RemovalReason.DISCARDED);
      }

      previewId = 0;
      previewBack = null;
   }

   public static void test() {
      test(ModConfig.get().killEffect);
   }

   public static void test(String id) {
      LocalPlayer p = Minecraft.getInstance().player;
      if (p != null) {
         Vec3 at = p.position().add(p.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(5.0));
         play(id, at.x, p.getY(), at.z, 1.8F);
      }
   }

   public static void play(String id, double x, double y, double z, float height) {
      play(id, x, y, z, height, 0);
   }

   private static void play(String id, double x, double y, double z, float height, int victim) {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      if (level != null) {
         RandomSource r = level.getRandom();
         ModConfig c = ModConfig.get();
         float vol = c.killEffectSound && !KillSounds.active() ? 1.0F : 0.0F;
         double mid = y + height * 0.5;
         switch (id) {
            case "lightning":
               LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
               if (bolt != null) {
                  bolt.setId(-100000 - r.nextInt(100000));
                  bolt.setVisualOnly(true);
                  bolt.setPos(x, y, z);
                  level.addEntity(bolt);
               }

               sound(level, x, y, z, SoundEvents.LIGHTNING_BOLT_THUNDER, vol * 0.6F, 1.0F);
               sound(level, x, y, z, SoundEvents.LIGHTNING_BOLT_IMPACT, vol, 1.0F);
               break;
            case "totem":
               burst(level, r, ParticleTypes.TOTEM_OF_UNDYING, x, mid, z, 80, 0.6);
               sound(level, x, y, z, SoundEvents.TOTEM_USE, vol * 0.8F, 1.1F);
               break;
            case "firework":
               fireworks(
                  level, x, mid + 0.4, z, new FireworkExplosion(Shape.LARGE_BALL, IntList.of(16736181, 11032055, 5941503), IntList.of(16777215), true, true)
               );
               sound(level, x, y, z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, vol, 1.0F);
               break;
            case "blood":
               for (int i = 0; i < 70; i++) {
                  com.astra.FxParticles.spawn(
                     new DustParticleOptions(r.nextBoolean() ? 11534336 : 7340032, 1.2F + r.nextFloat()),
                     x + gauss(r, 0.3),
                     mid + gauss(r, 0.5),
                     z + gauss(r, 0.3),
                     0.0,
                     0.0,
                     0.0
                  );
               }

               for (int i = 0; i < 18; i++) {
                  com.astra.FxParticles.spawn(ParticleTypes.DAMAGE_INDICATOR, x, mid, z, gauss(r, 0.3), 0.2, gauss(r, 0.3));
               }

               sound(level, x, y, z, SoundEvents.PLAYER_HURT, vol, 0.7F);
               break;
            case "flames":
               for (int i = 0; i < 60; i++) {
                  double h = r.nextDouble() * 3.0;
                  com.astra.FxParticles.spawn(ParticleTypes.FLAME, x + gauss(r, 0.25), y + h, z + gauss(r, 0.25), 0.0, 0.05 + r.nextDouble() * 0.1, 0.0);
               }

               for (int i = 0; i < 12; i++) {
                  com.astra.FxParticles.spawn(ParticleTypes.LAVA, x, y + 0.5, z, 0.0, 0.0, 0.0);
               }

               sound(level, x, y, z, SoundEvents.BLAZE_SHOOT, vol, 0.8F);
               break;
            case "souls":
               for (int i = 0; i < 40; i++) {
                  com.astra.FxParticles.spawn(ParticleTypes.SOUL, x + gauss(r, 0.4), y + r.nextDouble() * height, z + gauss(r, 0.4), 0.0, 0.04, 0.0);
                  com.astra.FxParticles.spawn(ParticleTypes.SOUL_FIRE_FLAME, x + gauss(r, 0.3), y + r.nextDouble() * 0.5, z + gauss(r, 0.3), 0.0, 0.03, 0.0);
               }

               sound(level, x, y, z, (SoundEvent)SoundEvents.SOUL_ESCAPE.value(), vol * 1.5F, 0.9F);
               break;
            case "hearts":
               for (int i = 0; i < 20; i++) {
                  com.astra.FxParticles.spawn(ParticleTypes.HEART, x + gauss(r, 0.5), mid + r.nextDouble(), z + gauss(r, 0.5), 0.0, 0.1, 0.0);
               }

               sound(level, x, y, z, SoundEvents.PLAYER_LEVELUP, vol * 0.6F, 1.6F);
               break;
            case "ender":
               burst(level, r, ParticleTypes.PORTAL, x, mid, z, 120, 1.2);
               burst(level, r, ParticleTypes.REVERSE_PORTAL, x, mid, z, 40, 0.3);
               sound(level, x, y, z, SoundEvents.ENDERMAN_TELEPORT, vol, 0.8F);
               break;
            case "explosion":
               com.astra.FxParticles.explosion(x, mid, z);
               sound(level, x, y, z, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), vol * 0.7F, 1.0F);
               break;
            case "shockwave":
               TotemRings.shock(x, y, z);
               sound(level, x, y, z, SoundEvents.WARDEN_SONIC_BOOM, vol * 0.5F, 1.4F);
               break;
            case "neonbolt":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.LIGHTNING_BOLT_IMPACT, vol, 1.5F);
               sound(level, x, y, z, (SoundEvent)SoundEvents.TRIDENT_THUNDER.value(), vol * 0.35F, 1.7F);
               break;
            case "blackhole":
               KillShow.start(id, x, y, z, height, victim);
               burst(level, r, ParticleTypes.PORTAL, x, mid, z, 60, 1.6);
               sound(level, x, y, z, SoundEvents.PORTAL_TRIGGER, vol * 0.45F, 1.9F);
               sound(level, x, y, z, SoundEvents.ENDERMAN_TELEPORT, vol * 0.7F, 0.5F);
               break;
            case "glass":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.GLASS_BREAK, vol, 0.9F);
               sound(level, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, vol * 1.5F, 1.4F);
               break;
            case "prem_goldrain":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.PLAYER_LEVELUP, vol * 0.5F, 1.4F);

               for (int i = 0; i < 7; i++) {
                  later(r, x, y, z, SoundEvents.EXPERIENCE_ORB_PICKUP, vol * 0.45F, 0.9F + i * 0.09F, 8 + i * 4);
               }
               break;
            case "prem_krone":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, vol * 1.6F, 0.8F);
               later(r, x, y, z, SoundEvents.PLAYER_LEVELUP, vol * 0.7F, 0.8F, 16);
               later(r, x, y, z, SoundEvents.FIREWORK_ROCKET_TWINKLE, vol, 1.1F, 33);
               break;
            case "prem_firework":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.FIREWORK_ROCKET_LAUNCH, vol, 1.0F);

               for (int i = 0; i < 5; i++) {
                  later(r, x, y + 3.0, z, i % 2 == 0 ? SoundEvents.FIREWORK_ROCKET_LARGE_BLAST : SoundEvents.FIREWORK_ROCKET_BLAST, vol, 0.9F + 0.08F * i, 8 + i * 4);
               }
               break;
            case "prem_supernova":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, vol * 1.6F, 0.6F);
               sound(level, x, y, z, SoundEvents.PORTAL_TRIGGER, vol * 0.3F, 2.0F);
               later(r, x, y, z, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), vol * 0.8F, 1.3F, 15);
               later(r, x, y, z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, vol, 0.8F, 15);
               later(r, x, y, z, SoundEvents.WARDEN_SONIC_BOOM, vol * 0.35F, 1.8F, 16);
               break;
            case "prem_riss":
               KillShow.start(id, x, y, z, height, victim);
               burst(level, r, ParticleTypes.REVERSE_PORTAL, x, mid, z, 40, 0.4);
               sound(level, x, y, z, SoundEvents.ENDERMAN_TELEPORT, vol, 0.6F);
               sound(level, x, y, z, SoundEvents.PORTAL_TRIGGER, vol * 0.35F, 1.5F);
               later(r, x, y, z, SoundEvents.GLASS_BREAK, vol, 0.6F, 30);
               later(r, x, y, z, SoundEvents.LIGHTNING_BOLT_IMPACT, vol * 0.5F, 2.0F, 30);
               break;
            case "prem_meteor":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.BLAZE_SHOOT, vol, 0.5F);
               later(r, x, y, z, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), vol * 0.9F, 0.8F, 14);
               later(r, x, y, z, SoundEvents.LIGHTNING_BOLT_IMPACT, vol * 0.4F, 0.6F, 14);
               later(r, x, y, z, SoundEvents.FIRECHARGE_USE, vol * 0.7F, 0.7F, 16);
               break;
            case "prem_wirbel":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.BLAZE_SHOOT, vol * 0.6F, 0.6F);

               for (int i = 0; i < 5; i++) {
                  later(r, x, y + 2.0, z, SoundEvents.ENDER_DRAGON_FLAP, vol * 0.6F, 1.3F + i * 0.08F, 4 + i * 6);
               }

               later(r, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, vol * 1.5F, 1.2F, 34);
               break;
            case "frost":
               burst(level, r, ParticleTypes.SNOWFLAKE, x, mid, z, 70, 0.5);

               for (int i = 0; i < 40; i++) {
                  com.astra.FxParticles.spawn(
                     new DustParticleOptions(r.nextBoolean() ? 14546943 : 9427199, 1.0F + r.nextFloat()),
                     x + gauss(r, 0.5),
                     y + r.nextDouble() * height,
                     z + gauss(r, 0.5),
                     0.0,
                     0.0,
                     0.0
                  );
               }

               for (int i = 0; i < 24; i++) {
                  com.astra.FxParticles.spawn(ParticleTypes.ITEM_SNOWBALL, x, mid, z, gauss(r, 0.4), 0.15 + r.nextDouble() * 0.2, gauss(r, 0.4));
               }

               sound(level, x, y, z, SoundEvents.GLASS_BREAK, vol, 1.6F);
               sound(level, x, y, z, SoundEvents.POWDER_SNOW_BREAK, vol, 0.8F);
               break;
            case "smoke":
               for (int i = 0; i < 45; i++) {
                  com.astra.FxParticles.spawn(
                     ParticleTypes.CAMPFIRE_COSY_SMOKE,
                     x + gauss(r, 0.6),
                     y + r.nextDouble() * height,
                     z + gauss(r, 0.6),
                     gauss(r, 0.02),
                     0.02 + r.nextDouble() * 0.03,
                     gauss(r, 0.02)
                  );
               }

               burst(level, r, ParticleTypes.POOF, x, mid, z, 40, 0.35);
               burst(level, r, ParticleTypes.LARGE_SMOKE, x, mid, z, 20, 0.2);
               sound(level, x, y, z, SoundEvents.FIRE_EXTINGUISH, vol, 0.7F);
               break;
            case "sculk":
               for (int i = 0; i < 30; i++) {
                  com.astra.FxParticles.spawn(
                     ParticleTypes.SCULK_SOUL, x + gauss(r, 0.4), y + r.nextDouble() * height, z + gauss(r, 0.4), 0.0, 0.05 + r.nextDouble() * 0.04, 0.0
                  );
               }

               for (int i = 0; i < 50; i++) {
                  com.astra.FxParticles.spawn(ParticleTypes.SCULK_CHARGE_POP, x + gauss(r, 0.7), y + 0.1 + r.nextDouble() * 0.4, z + gauss(r, 0.7), 0.0, 0.02, 0.0);
               }

               sound(level, x, y, z, SoundEvents.SCULK_CATALYST_BLOOM, vol * 1.6F, 0.9F);
               sound(level, x, y, z, SoundEvents.SCULK_CLICKING, vol, 0.8F);
               break;
            case "petals":
               for (int i = 0; i < 90; i++) {
                  com.astra.FxParticles.spawn(ParticleTypes.CHERRY_LEAVES, x + gauss(r, 1.2), y + height + r.nextDouble() * 1.6, z + gauss(r, 1.2), 0.0, 0.0, 0.0);
               }

               for (int i = 0; i < 30; i++) {
                  com.astra.FxParticles.spawn(
                     new DustParticleOptions(r.nextBoolean() ? 16758745 : 16770032, 1.2F),
                     x + gauss(r, 0.5),
                     y + r.nextDouble() * height,
                     z + gauss(r, 0.5),
                     0.0,
                     0.0,
                     0.0
                  );
               }

               sound(level, x, y, z, SoundEvents.CHERRY_LEAVES_BREAK, vol, 0.9F);
               sound(level, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, vol * 1.4F, 1.7F);
               break;
            case "lightbeam":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.BEACON_ACTIVATE, vol, 1.3F);
               later(r, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, vol * 1.5F, 1.6F, 6);
               later(r, x, y, z, SoundEvents.PLAYER_LEVELUP, vol * 0.4F, 1.8F, 16);
               break;
            case "icecrystal":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.AMETHYST_CLUSTER_PLACE, vol, 1.2F);
               later(r, x, y, z, SoundEvents.POWDER_SNOW_PLACE, vol, 0.8F, 6);
               later(r, x, y, z, SoundEvents.GLASS_BREAK, vol, 1.3F, 19);
               later(r, x, y, z, SoundEvents.AMETHYST_BLOCK_BREAK, vol, 1.1F, 19);
               break;
            case "pixel":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.BEACON_DEACTIVATE, vol * 0.8F, 2.0F);

               for (int i = 0; i < 4; i++) {
                  later(r, x, y, z, SoundEvents.EXPERIENCE_ORB_PICKUP, vol * 0.35F, 1.5F + i * 0.15F, 3 + i * 4);
               }
               break;
            case "prem_phoenix":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.BLAZE_SHOOT, vol, 0.6F);
               later(r, x, y, z, SoundEvents.FIRECHARGE_USE, vol * 0.8F, 0.8F, 6);

               for (int i = 0; i < 3; i++) {
                  later(r, x, y + 2.0 + i, z, SoundEvents.ENDER_DRAGON_FLAP, vol * 0.7F, 1.5F + i * 0.1F, 9 + i * 7);
               }

               later(r, x, y + 4.0, z, SoundEvents.AMETHYST_BLOCK_CHIME, vol * 1.5F, 1.3F, 36);
               break;
            case "prem_schwerter":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.PLAYER_ATTACK_SWEEP, vol, 0.7F);

               for (int i = 0; i < 8; i++) {
                  later(r, x, y, z, SoundEvents.TRIDENT_HIT_GROUND, vol * 0.8F, 0.9F + i * 0.06F, Math.round((0.38F + i * 0.09F) * 20.0F));
               }

               later(r, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, vol * 1.6F, 0.9F, 33);
               later(r, x, y, z, SoundEvents.PLAYER_ATTACK_STRONG, vol, 0.6F, 33);
               break;
            case "grave":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.STONE_PLACE, vol, 0.6F);
               later(r, x, y, z, SoundEvents.STONE_BREAK, vol * 0.8F, 0.5F, 4);
               later(r, x, y, z, SoundEvents.BELL_BLOCK, vol * 0.6F, 0.5F, 11);
               break;
            case "storm":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.WEATHER_RAIN, vol * 1.2F, 1.0F);

               for (int i = 0; i < 3; i++) {
                  later(r, x, y, z, SoundEvents.LIGHTNING_BOLT_IMPACT, vol * 0.5F, 1.3F + i * 0.1F, 10 + i * 14);
                  later(r, x, y + 3.0, z, SoundEvents.LIGHTNING_BOLT_THUNDER, vol * 0.2F, 1.6F, 11 + i * 14);
               }
               break;
            case "flowers":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.BONE_MEAL_USE, vol, 1.0F);
               later(r, x, y, z, SoundEvents.CHERRY_LEAVES_BREAK, vol, 1.2F, 6);
               later(r, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, vol * 1.4F, 1.9F, 10);
               break;
            case "lavacrack":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.FIRECHARGE_USE, vol, 0.6F);

               for (int i = 0; i < 4; i++) {
                  later(r, x, y, z, SoundEvents.LAVA_POP, vol, 0.8F + i * 0.15F, 4 + i * 6);
               }

               later(r, x, y, z, SoundEvents.LAVA_AMBIENT, vol, 1.0F, 10);

               for (int i = 0; i < 25; i++) {
                  com.astra.FxParticles.spawn(ParticleTypes.LAVA, x + gauss(r, 1.2), y + 0.1, z + gauss(r, 1.2), 0.0, 0.0, 0.0);
               }
               break;
            case "heartbreak":
               KillShow.start(id, x, y, z, height, victim);
               later(r, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, vol * 1.4F, 1.2F, 1);
               later(r, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, vol * 1.4F, 1.2F, 8);
               later(r, x, y, z, SoundEvents.GLASS_BREAK, vol, 1.5F, 15);
               later(r, x, y, z, SoundEvents.AMETHYST_BLOCK_BREAK, vol, 0.8F, 15);
               break;
            case "butterflies":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, vol * 1.4F, 1.8F);

               for (int i = 0; i < 4; i++) {
                  later(r, x, y + 1.0, z, SoundEvents.ENDER_DRAGON_FLAP, vol * 0.25F, 2.0F, 2 + i * 5);
               }
               break;
            case "prem_geisterdrache":
               KillShow.start(id, x, y, z, height, victim);
               sound(level, x, y, z, SoundEvents.ENDER_DRAGON_GROWL, vol * 0.4F, 1.6F);

               for (int i = 0; i < 3; i++) {
                  later(r, x, y + 1.0, z, SoundEvents.PHANTOM_FLAP, vol, 0.7F, 6 + i * 8);
               }

               later(r, x, y, z, SoundEvents.PHANTOM_SWOOP, vol, 0.8F, 28);
               later(r, x, y, z, SoundEvents.BEACON_DEACTIVATE, vol, 1.4F, 35);
               later(r, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, vol * 1.6F, 1.1F, 35);
               break;
            case "prem_sternbild":
               KillShow.start(id, x, y, z, height, victim);

               for (int i = 0; i < 7; i++) {
                  later(r, x, y + 1.0, z, SoundEvents.AMETHYST_BLOCK_CHIME, vol * 1.2F, 1.2F + i * 0.12F, i * 3);
               }

               later(r, x, y + 2.0, z, SoundEvents.BEACON_ACTIVATE, vol * 0.8F, 1.8F, 34);
               break;
            default:
               for (int i = 0; i < 48; i++) {
                  double a = i / 48.0 * Math.PI * 2.0;
                  int col = i % 2 == 0 ? 11032055 : 16736181;
                  com.astra.FxParticles.spawn(new DustParticleOptions(col, 1.6F), x + Math.cos(a) * 0.9, y + 0.1, z + Math.sin(a) * 0.9, 0.0, 0.0, 0.0);
                  com.astra.FxParticles.spawn(ParticleTypes.END_ROD, x + Math.cos(a) * 0.5, y + 0.2, z + Math.sin(a) * 0.5, Math.cos(a) * 0.05, 0.12, Math.sin(a) * 0.05);
               }

               fireworks(level, x, mid + 1.2, z, new FireworkExplosion(Shape.STAR, IntList.of(11032055, 16736181), IntList.of(16777215), false, true));
               sound(level, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, vol * 2.0F, 1.0F);
               sound(level, x, y, z, SoundEvents.FIREWORK_ROCKET_TWINKLE, vol, 1.2F);
         }
      }
   }

   private static void fireworks(ClientLevel level, double x, double y, double z, FireworkExplosion e) {
      level.createFireworks(x, y, z, 0.0, 0.0, 0.0, List.of(e));
   }

   private static void burst(ClientLevel level, RandomSource r, ParticleOptions p, double x, double y, double z, int n, double speed) {
      for (int i = 0; i < n; i++) {
         com.astra.FxParticles.spawn(p, x, y, z, gauss(r, speed), gauss(r, speed) + speed * 0.5, gauss(r, speed));
      }
   }

   private static double gauss(RandomSource r, double s) {
      return r.nextGaussian() * s * 0.5;
   }

   private static void sound(ClientLevel level, double x, double y, double z, SoundEvent s, float vol, float pitch) {
      if (vol > 0.0F) {
         level.playLocalSound(x, y, z, s, SoundSource.PLAYERS, vol, pitch, false);
      }
   }

   private static void later(RandomSource r, double x, double y, double z, SoundEvent s, float vol, float pitch, int ticks) {
      if (vol > 0.0F) {
         Minecraft.getInstance()
            .getSoundManager()
            .playDelayed(new SimpleSoundInstance(s, SoundSource.PLAYERS, vol, pitch, RandomSource.create(r.nextLong()), x, y, z), ticks);
      }
   }

   private KillEffects() {
   }

   public record Effect(String id, String en, String de) {
      public String label() {
         return Lang.t(this.en, this.de);
      }
   }
}
