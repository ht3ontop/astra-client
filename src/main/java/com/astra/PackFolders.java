package com.astra;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;

/**
 * Resource pack folders, working like the "Pack folder" mod (its behaviour rebuilt, none of its code
 * or pictures): packs in sub folders of resourcepacks (any depth) are found (id "file/Folder/x.zip"),
 * the left list shows the folders of the folder you are in ("Open Folder") and a ".." entry to go
 * back, packs show their short name, and the right list shows every active pack without folders.
 * Off while the Pack folder mod itself is installed.
 */
public final class PackFolders {
   /** What the pack screen mixin gives us. */
   public interface Host {
      Path astra$packDir();

      TransferableSelectionList astra$available();

      TransferableSelectionList astra$selected();

      String astra$path();

      void astra$open(String path);

      void astra$refilter();

      void astra$reload();
   }

   private static final String FILE = "file/";
   public static final Identifier FOLDER_ICON = Identifier.fromNamespaceAndPath("astra", "textures/gui/pack_folder.png");

   private PackFolders() {
   }

   /** Only the resource pack screen (not data packs), and not when the Pack folder mod is there. */
   public static boolean active(Host h) {
      if (MiniMods.installed("pack_folder")) {
         return false;
      }

      Path dir = h.astra$packDir();
      Path rp = Minecraft.getInstance().getResourcePackDirectory();
      try {
         return dir != null && rp != null && dir.toAbsolutePath().normalize().equals(rp.toAbsolutePath().normalize());
      } catch (Exception e) {
         return false;
      }
   }

   /** Is this a pack itself (folder with pack.mcmeta)? */
   public static boolean isPackDir(Path p) {
      return Files.isRegularFile(p.resolve("pack.mcmeta"));
   }

   /** "file/PvP/Blue/x.zip" -> "PvP/Blue/x.zip"; null for packs that aren't files. */
   static String relative(String id) {
      return id != null && id.startsWith(FILE) ? id.substring(FILE.length()) : null;
   }

   static String parent(String path) {
      int i = path.lastIndexOf('/');
      return i < 0 ? "" : path.substring(0, i);
   }

   private static boolean exists(String path, List<PackSelectionModel.Entry> packs) {
      String prefix = path + "/";
      for (PackSelectionModel.Entry p : packs) {
         String rel = relative(p.getId());
         if (rel != null && (rel.equals(path) || rel.startsWith(prefix))) {
            return true;
         }
      }

      return false;
   }

   /** The folder you were in, or the nearest one above it that still exists. */
   public static String normalise(String path, List<PackSelectionModel.Entry> packs) {
      String p = path;
      while (!p.isEmpty() && !exists(p, packs)) {
         p = parent(p);
      }

      return p;
   }

   private static boolean matches(String query, PackSelectionModel.Entry pack) {
      if (query.isBlank()) {
         return true;
      }

      String q = query.toLowerCase(Locale.ROOT);
      return pack.getId().toLowerCase(Locale.ROOT).contains(q)
         || pack.getTitle().getString().toLowerCase(Locale.ROOT).contains(q)
         || pack.getDescription().getString().toLowerCase(Locale.ROOT).contains(q);
   }

   /** The left list inside {@code path}: ".." (when inside a folder), the folders, then the packs here. */
   public static List<PackSelectionModel.Entry> available(Host h, String path, String query, List<PackSelectionModel.Entry> all) {
      List<PackSelectionModel.Entry> out = new ArrayList<>();
      List<PackSelectionModel.Entry> direct = new ArrayList<>();
      Map<String, PackSelectionModel.Entry> folders = new LinkedHashMap<>();
      if (!path.isEmpty()) {
         String up = parent(path);
         out.add(new Folder("astra:folder/up/" + path, Component.literal(".."), Component.literal("Go back"), () -> h.astra$open(up)));
      }

      String prefix = path.isEmpty() ? "" : path + "/";
      for (PackSelectionModel.Entry pack : all) {
         if (!matches(query, pack)) {
            continue;
         }

         String rel = relative(pack.getId());
         if (rel == null) {
            if (path.isEmpty()) {
               direct.add(pack);
            }

            continue;
         }

         String rest;
         if (path.isEmpty()) {
            rest = rel;
         } else if (rel.equals(path)) {
            rest = "";
         } else if (rel.startsWith(prefix)) {
            rest = rel.substring(prefix.length());
         } else {
            continue;
         }

         int slash = rest.indexOf('/');
         if (slash >= 0) {
            String name = rest.substring(0, slash);
            if (!name.isEmpty()) {
               String child = path.isEmpty() ? name : path + "/" + name;
               folders.computeIfAbsent(child, c -> new Folder("astra:folder/" + c, Component.literal(name),
                  Component.literal("Open Folder").withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD, ChatFormatting.ITALIC), () -> h.astra$open(c)));
            }

            continue;
         }

         direct.add(shortName(pack));
      }

      out.addAll(folders.values());
      out.addAll(direct);
      return out;
   }

   /** The right list: every active pack, no folders, short names. */
   public static List<PackSelectionModel.Entry> selected(String query, List<PackSelectionModel.Entry> all) {
      List<PackSelectionModel.Entry> out = new ArrayList<>();
      for (PackSelectionModel.Entry p : all) {
         if (matches(query, p)) {
            out.add(shortName(p));
         }
      }

      return out;
   }

   /** A pack in a folder shows only its own name ("x.zip", not "PvP/Blue/x.zip"). */
   static PackSelectionModel.Entry shortName(PackSelectionModel.Entry pack) {
      String rel = relative(pack.getId());
      if (rel == null || pack instanceof Folder) {
         return pack;
      }

      int slash = rel.lastIndexOf('/');
      return slash < 0 || slash + 1 >= rel.length() ? pack : new Alias(pack, Component.literal(rel.substring(slash + 1)));
   }

   /** A folder (or ".."): its arrow opens it instead of moving it to the other list. */
   public static final class Folder implements PackSelectionModel.Entry {
      private final String id;
      private final Component title;
      private final Component description;
      private final Runnable open;

      Folder(String id, Component title, Component description, Runnable open) {
         this.id = id;
         this.title = title;
         this.description = description;
         this.open = open;
      }

      public void open() {
         this.open.run();
      }

      @Override
      public Identifier getIconTexture() {
         return FOLDER_ICON;
      }

      @Override
      public PackCompatibility getCompatibility() {
         return PackCompatibility.COMPATIBLE;
      }

      @Override
      public String getId() {
         return this.id;
      }

      @Override
      public Component getTitle() {
         return this.title;
      }

      @Override
      public Component getDescription() {
         return this.description;
      }

      @Override
      public PackSource getPackSource() {
         return PackSource.DEFAULT;
      }

      @Override
      public boolean isFixedPosition() {
         return false;
      }

      @Override
      public boolean isRequired() {
         return false;
      }

      @Override
      public void select() {
         this.open();
      }

      @Override
      public void unselect() {
      }

      @Override
      public void moveUp() {
      }

      @Override
      public void moveDown() {
      }

      @Override
      public boolean isSelected() {
         return false;
      }

      @Override
      public boolean canSelect() {
         return true;
      }

      @Override
      public boolean canUnselect() {
         return false;
      }

      @Override
      public boolean canMoveUp() {
         return false;
      }

      @Override
      public boolean canMoveDown() {
         return false;
      }
   }

   /** A pack with another name shown (everything else goes to the real pack). */
   static final class Alias implements PackSelectionModel.Entry {
      private final PackSelectionModel.Entry pack;
      private final Component title;

      Alias(PackSelectionModel.Entry pack, Component title) {
         this.pack = pack;
         this.title = title;
      }

      @Override
      public Identifier getIconTexture() {
         return this.pack.getIconTexture();
      }

      @Override
      public PackCompatibility getCompatibility() {
         return this.pack.getCompatibility();
      }

      @Override
      public String getId() {
         return this.pack.getId();
      }

      @Override
      public Component getTitle() {
         return this.title;
      }

      @Override
      public Component getDescription() {
         return this.pack.getDescription();
      }

      @Override
      public Component getExtendedDescription() {
         return this.pack.getExtendedDescription();
      }

      @Override
      public PackSource getPackSource() {
         return this.pack.getPackSource();
      }

      @Override
      public boolean isFixedPosition() {
         return this.pack.isFixedPosition();
      }

      @Override
      public boolean isRequired() {
         return this.pack.isRequired();
      }

      @Override
      public void select() {
         this.pack.select();
      }

      @Override
      public void unselect() {
         this.pack.unselect();
      }

      @Override
      public void moveUp() {
         this.pack.moveUp();
      }

      @Override
      public void moveDown() {
         this.pack.moveDown();
      }

      @Override
      public boolean isSelected() {
         return this.pack.isSelected();
      }

      @Override
      public boolean canSelect() {
         return this.pack.canSelect();
      }

      @Override
      public boolean canUnselect() {
         return this.pack.canUnselect();
      }

      @Override
      public boolean canMoveUp() {
         return this.pack.canMoveUp();
      }

      @Override
      public boolean canMoveDown() {
         return this.pack.canMoveDown();
      }
   }
}
