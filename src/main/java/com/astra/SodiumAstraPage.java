package com.astra;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.option.OptionImpact;
import net.caffeinemc.mods.sodium.api.config.structure.BooleanOptionBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.IntegerOptionBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.OptionGroupBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * The "Astra" entry in Sodium's video settings (Sodium's own config API, entrypoint
 * "sodium:config_api_user" - only called when Sodium is installed). Every option is an Astra setting
 * and is saved with Astra's config.
 */
public final class SodiumAstraPage implements ConfigEntryPoint {
   private ConfigBuilder b;

   @Override
   public void registerConfigLate(ConfigBuilder builder) {
      this.b = builder;
      builder.registerModOptions("astra").setName("Astra FPS").setIcon(Identifier.fromNamespaceAndPath("astra", "icon.png"))
         .addPage(builder.createOptionPage().setName(Component.literal("Entities"))
            .addOptionGroup(group("Hide far entities",
               bool("entity_limits", "Entity Distance Limits", "Entities further away than their distance below aren't drawn. Big FPS gain in crowded places.", OptionImpact.HIGH,
                  () -> Effects.perfEntityLimits, v -> Effects.perfEntityLimits = v, false),
               dist("player_distance", "Players", "How far other players are drawn.", () -> Effects.perfPlayerDistance, v -> Effects.perfPlayerDistance = v, 0),
               dist("mob_distance", "Mobs & Animals", "How far mobs and animals are drawn.", () -> Effects.perfMobDistance, v -> Effects.perfMobDistance = v, 64),
               dist("item_distance", "Dropped Items", "How far dropped items are drawn.", () -> Effects.perfItemDistance, v -> Effects.perfItemDistance = v, 48),
               dist("xp_distance", "XP Orbs", "How far experience orbs are drawn.", () -> Effects.perfXpDistance, v -> Effects.perfXpDistance = v, 32),
               dist("armor_stand_distance", "Armor Stands", "How far armor stands are drawn.", () -> Effects.perfArmorStandDistance, v -> Effects.perfArmorStandDistance = v, 48),
               dist("decoration_distance", "Item Frames & Paintings", "How far item frames, paintings and leads are drawn.", () -> Effects.perfDecorationDistance, v -> Effects.perfDecorationDistance = v, 48),
               dist("projectile_distance", "Projectiles", "How far arrows, pearls, tridents… are drawn.", () -> Effects.perfProjectileDistance, v -> Effects.perfProjectileDistance = v, 0)))
            .addOptionGroup(group("Behind walls",
               bool("entity_culling", "Entity Culling", "Entities hidden behind blocks aren't drawn (checked with two rays every few ticks). Off while the Entity Culling mod is installed.", OptionImpact.HIGH,
                  () -> Effects.perfEntityCulling, v -> Effects.perfEntityCulling = v, false),
               this.b.createIntegerOption(id("block_entity_distance")).setName(Component.literal("Block Entity Distance"))
                  .setTooltip(Component.literal("Chests, signs, banners and heads further than this aren't drawn."))
                  .setImpact(OptionImpact.MEDIUM).setRange(8, Effects.PERF_BE_OFF, 4).setDefaultValue(Effects.PERF_BE_OFF)
                  .setValueFormatter(v -> Component.literal(v >= Effects.PERF_BE_OFF ? "Vanilla" : v + " blocks"))
                  .setBinding(v -> Effects.perfBlockEntityDistance = v, () -> Effects.perfBlockEntityDistance).setStorageHandler(Effects::save))))
         .addPage(builder.createOptionPage().setName(Component.literal("Particles"))
            .addOptionGroup(group("Particles",
               this.b.createIntegerOption(id("particle_amount")).setName(Component.literal("Particle Amount"))
                  .setTooltip(Component.literal("How many of the particles are actually spawned. Less = more FPS in fights and farms."))
                  .setImpact(OptionImpact.MEDIUM).setRange(0, 100, 5).setDefaultValue(100)
                  .setValueFormatter(v -> Component.literal(v + "%"))
                  .setBinding(v -> Effects.perfParticleAmount = v, () -> Effects.perfParticleAmount).setStorageHandler(Effects::save),
               bool("block_break_particles", "Block Break Particles", "The crumbs when a block breaks.", OptionImpact.LOW,
                  () -> Effects.perfBlockBreakParticles, v -> Effects.perfBlockBreakParticles = v, true),
               bool("explosion_particles", "Explosion Particles", "The smoke and flash of explosions (crystals, TNT, anchors).", OptionImpact.MEDIUM,
                  () -> Effects.perfExplosionParticles, v -> Effects.perfExplosionParticles = v, true),
               bool("particle_physics", "Particle Physics", "Particles bump into blocks. Off = they fly through, cheaper.", OptionImpact.LOW,
                  () -> !Effects.perfNoParticlePhysics, v -> Effects.perfNoParticlePhysics = !v, true))))
         .addPage(builder.createOptionPage().setName(Component.literal("FPS Limits"))
            .addOptionGroup(group("Frame rate",
               this.b.createIntegerOption(id("unfocused_fps")).setName(Component.literal("Background FPS"))
                  .setTooltip(Component.literal("FPS cap while Minecraft isn't the focused window (alt-tab, Discord). Saves GPU power and heat."))
                  .setImpact(OptionImpact.LOW).setRange(0, 120, 5).setDefaultValue(30)
                  .setValueFormatter(v -> Component.literal(v == 0 ? "No cap" : v + " FPS"))
                  .setBinding(v -> Effects.perfUnfocusedFps = v, () -> Math.min(120, Effects.perfUnfocusedFps)).setStorageHandler(Effects::save),
               this.b.createIntegerOption(id("menu_fps")).setName(Component.literal("Menu FPS"))
                  .setTooltip(Component.literal("Frame rate in the main menu. Vanilla is always 60."))
                  .setImpact(OptionImpact.LOW).setRange(0, 260, 10).setDefaultValue(260)
                  .setValueFormatter(v -> Component.literal(v == 0 ? "Vanilla" : v >= 260 ? "Monitor" : v + " FPS"))
                  .setBinding(v -> Effects.perfMenuFps = v >= 260 ? Effects.MENU_FPS_MONITOR : v, () -> Math.min(260, Effects.perfMenuFps)).setStorageHandler(Effects::save))));
   }

   private static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("astra", "fps/" + path);
   }

   private OptionGroupBuilder group(String name, net.caffeinemc.mods.sodium.api.config.structure.OptionBuilder... options) {
      OptionGroupBuilder g = this.b.createOptionGroup().setName(Component.literal(name));
      for (net.caffeinemc.mods.sodium.api.config.structure.OptionBuilder o : options) {
         g.addOption(o);
      }

      return g;
   }

   private BooleanOptionBuilder bool(String id, String name, String tip, OptionImpact impact, Supplier<Boolean> get, Consumer<Boolean> set, boolean def) {
      return this.b.createBooleanOption(id(id)).setName(Component.literal(name)).setTooltip(Component.literal(tip)).setImpact(impact)
         .setDefaultValue(def).setBinding(set, get).setStorageHandler(Effects::save);
   }

   private IntegerOptionBuilder dist(String id, String name, String tip, Supplier<Integer> get, Consumer<Integer> set, int def) {
      return this.b.createIntegerOption(id(id)).setName(Component.literal(name)).setTooltip(Component.literal(tip + " Needs Entity Distance Limits on."))
         .setImpact(OptionImpact.MEDIUM).setRange(0, 256, 8).setDefaultValue(def)
         .setValueFormatter(v -> Component.literal(v == 0 ? "Unlimited" : v + " blocks"))
         .setBinding(set, get).setStorageHandler(Effects::save);
   }
}
