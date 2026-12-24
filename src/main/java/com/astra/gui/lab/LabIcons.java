package com.astra.gui.lab;

import java.util.Locale;

/** A fitting line icon for each module (by words in its name), else its category's icon. */
public final class LabIcons {
   private static final Object[] WORDS = {
      // more specific words first: the first match wins
      "totem", Icon.TOTEM, "pop", Icon.TOTEM, "health", Icon.HEART, "heart", Icon.HEART, "apple", Icon.APPLE,
      "hunger", Icon.APPLE, "saturation", Icon.APPLE, "fps limit", Icon.TIMER, "frame", Icon.GAUGE, "fps", Icon.GAUGE,
      "memory", Icon.CHIP, "optim", Icon.CHIP, "boost", Icon.BOLT, "lag", Icon.TIMER, "ping", Icon.GLOBE,
      "reconnect", Icon.REFRESH, "auto", Icon.REFRESH, "log", Icon.FOLDER, "quit", Icon.CLOSE, "afk", Icon.MOON,
      "zoom", Icon.ZOOM, "freelook", Icon.EYE, "fov", Icon.EYE, "fullbright", Icon.SUN, "time", Icon.MOON,
      "weather", Icon.CLOUD, "fog", Icon.CLOUD, "sky", Icon.CLOUD, "ambience", Icon.CLOUD, "water", Icon.DROP,
      "grass", Icon.CUBE, "block", Icon.CUBE, "keystrokes", Icon.KEYBOARD, "cps", Icon.MOUSE, "mouse", Icon.MOUSE,
      "cursor", Icon.MOUSE, "key", Icon.KEY, "sprint", Icon.WIND, "motion", Icon.WIND, "wind", Icon.WIND,
      "crosshair", Icon.CROSSHAIR, "hitbox", Icon.CUBE, "kill", Icon.SKULL, "death", Icon.SKULL, "hit", Icon.TARGET,
      "target", Icon.TARGET, "combo", Icon.CHART, "tier", Icon.CROWN, "badge", Icon.CROWN, "rank", Icon.CROWN,
      "armor", Icon.SHIELD, "armour", Icon.SHIELD, "shield", Icon.SHIELD, "stun", Icon.SHIELD, "anti alt", Icon.LOCK,
      "chat", Icon.CHAT, "tooltip", Icon.CHAT, "text", Icon.CHAT, "font", Icon.CHAT, "lyrics", Icon.NOTE,
      "music", Icon.NOTE, "spotify", Icon.NOTE, "sound", Icon.BELL, "warning", Icon.BELL, "alert", Icon.BELL,
      "photo", Icon.CAMERA, "screenshot", Icon.CAMERA, "camera", Icon.CAMERA, "replay", Icon.CAMERA,
      "browser", Icon.MONITOR, "watch", Icon.MONITOR, "video", Icon.MONITOR, "screen", Icon.MONITOR,
      "nametag", Icon.TAG, "name", Icon.TAG, "skin", Icon.USER, "player", Icon.USER, "sidekick", Icon.USER,
      "mount", Icon.USER, "social", Icon.USERS, "friend", Icon.USERS, "waypoint", Icon.MAP, "map", Icon.MAP,
      "direction", Icon.COMPASS, "coord", Icon.COMPASS, "trail", Icon.TRAIL, "particle", Icon.PARTICLES,
      "clean", Icon.SPARKLE, "effect", Icon.SPARKLE, "render", Icon.SPARKLE, "glint", Icon.SPARKLE,
      "glow", Icon.SUN, "light", Icon.SUN, "neon", Icon.SUN, "dynamic", Icon.SUN, "glowstone", Icon.SUN,
      "highlight", Icon.STAR, "hologram", Icon.STAR, "crystal", Icon.STAR, "xp", Icon.STAR, "astra+", Icon.STAR,
      "trim", Icon.STAR, "potion", Icon.POTION, "enchant", Icon.BOOK, "book", Icon.BOOK, "inventory", Icon.LAYERS,
      "shulker", Icon.LAYERS, "item", Icon.LAYERS, "hotbar", Icon.LAYERS, "drop", Icon.LAYERS, "swap", Icon.LAYERS,
      "kit", Icon.FOLDER, "preset", Icon.FOLDER, "tnt", Icon.FLAME, "fire", Icon.FLAME, "crit", Icon.FLAME,
      "mace", Icon.BOLT, "slam", Icon.BOLT, "anchor", Icon.BOLT, "random", Icon.BOLT, "elytra", Icon.WINGS,
      "wing", Icon.WINGS, "cape", Icon.CAPE, "pearl", Icon.CUBE, "obsidian", Icon.CUBE, "texture", Icon.PALETTE,
      "colour", Icon.PALETTE, "color", Icon.PALETTE, "style", Icon.PALETTE, "pixel", Icon.PALETTE, "debug", Icon.KEY,
      "command", Icon.KEY, "hud", Icon.HUD, "scoreboard", Icon.HUD, "boss", Icon.HUD, "bar", Icon.HUD,
      "graph", Icon.CHART, "gui", Icon.GRID, "menu", Icon.GRID, "pause", Icon.GRID, "transparent", Icon.EYE,
      "hide", Icon.EYE, "hand", Icon.HAND, "small", Icon.LAYERS, "crossbow", Icon.ARROW, "bow", Icon.ARROW,
      "arrow", Icon.ARROW, "lunge", Icon.ARROW, "spear", Icon.SWORD, "trident", Icon.SWORD, "netherite", Icon.SWORD,
      "fight", Icon.SWORD, "sword", Icon.SWORD, "tool", Icon.PICKAXE, "pickaxe", Icon.PICKAXE, "mining", Icon.PICKAXE,
      "lever", Icon.WRENCH, "cobweb", Icon.GRID, "scroll", Icon.LAYERS, "details", Icon.SLIDERS, "settings", Icon.SLIDERS
   };

   private LabIcons() {
   }

   public static Icon module(String name, String cat) {
      String n = name.toLowerCase(Locale.ROOT);
      for (int i = 0; i < WORDS.length; i += 2) {
         if (n.contains((String)WORDS[i])) {
            return (Icon)WORDS[i + 1];
         }
      }

      return category(cat);
   }

   public static Icon category(String cat) {
      return switch (cat) {
         case "All" -> Icon.GRID;
         case "Active" -> Icon.BOLT;
         case "Favorites" -> Icon.HEART;
         case "PvP" -> Icon.SWORD;
         case "HUD" -> Icon.HUD;
         case "Visuals" -> Icon.EYE;
         case "Player" -> Icon.USER;
         case "Performance" -> Icon.GAUGE;
         case "Looks" -> Icon.PALETTE;
         case "Effects" -> Icon.PARTICLES;
         default -> Icon.GRID;
      };
   }

   /** The menu's own pages. */
   public static Icon page(String label) {
      return switch (label) {
         case "Modules" -> Icon.GRID;
         case "Effects" -> Icon.SPARKLE;
         case "Looks" -> Icon.PALETTE;
         case "Design" -> Icon.SLIDERS;
         case "Settings" -> Icon.KEY;
         case "Social" -> Icon.USERS;
         case "Wardrobe" -> Icon.SHIRT;
         case "Profiles" -> Icon.FOLDER;
         default -> Icon.CUBE;
      };
   }
}
