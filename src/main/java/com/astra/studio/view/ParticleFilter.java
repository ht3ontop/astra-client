package com.astra.studio.view;

import java.util.List;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ParticleFilter {
   public static final List<ParticleFilter.Group> GROUPS = List.of(
      new ParticleFilter.Group(
         "Wind Charge", "Windkugel", List.of("minecraft:gust", "minecraft:small_gust", "minecraft:gust_emitter_large", "minecraft:gust_emitter_small")
      ),
      new ParticleFilter.Group("Mace smash", "Mace-Schlag", List.of("minecraft:dust_pillar")),
      new ParticleFilter.Group("Critical hits", "Kritische Treffer", List.of("minecraft:crit", "minecraft:enchanted_hit")),
      new ParticleFilter.Group("Sweep attack", "Schwung-Angriff", List.of("minecraft:sweep_attack")),
      new ParticleFilter.Group("Damage hearts", "Schadens-Herzen", List.of("minecraft:damage_indicator")),
      new ParticleFilter.Group(
         "Explosions (crystal, anchor, TNT)", "Explosionen (Crystal, Anker, TNT)", List.of("minecraft:explosion", "minecraft:explosion_emitter")
      ),
      new ParticleFilter.Group("Totem pop", "Totem", List.of("minecraft:totem_of_undying")),
      new ParticleFilter.Group("Ender pearl / portal", "Enderperle / Portal", List.of("minecraft:portal", "minecraft:reverse_portal")),
      new ParticleFilter.Group(
         "Potion effects", "Trank-Effekte", List.of("minecraft:effect", "minecraft:entity_effect", "minecraft:instant_effect", "minecraft:witch")
      ),
      new ParticleFilter.Group(
         "Fire & smoke",
         "Feuer & Rauch",
         List.of("minecraft:flame", "minecraft:small_flame", "minecraft:soul_fire_flame", "minecraft:smoke", "minecraft:large_smoke", "minecraft:lava")
      )
   );

   public static boolean hidden(ParticleType<?> type) {
      List<String> off = ModConfig.get().hiddenParticles;
      if (!off.isEmpty() && AccessControl.isAllowed()) {
         Identifier id = BuiltInRegistries.PARTICLE_TYPE.getKey(type);
         return id != null && off.contains(id.toString());
      } else {
         return false;
      }
   }

   private ParticleFilter() {
   }

   public record Group(String en, String de, List<String> ids) {
   }
}
