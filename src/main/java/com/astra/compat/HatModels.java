package com.astra.compat;

import com.astra.Cosmetics;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class HatModels {
   private static final String NS = "astra";

   private HatModels() {
   }

   public static int write(Path assets, List<HatModels.Hat> hats) throws IOException {
      int n = 0;
      Path ns = assets.resolve("astra");

      for (HatModels.Hat h : hats) {
         String name = "hat_" + h.id();
         JsonObject model = JsonParser.parseString(h.model()).getAsJsonObject();
         JsonObject tex = new JsonObject();
         tex.addProperty("0", "astra:item/" + name);
         tex.addProperty("particle", "astra:item/" + name);
         model.add("textures", tex);
         Cosmetics.addGuiDisplay(model);
         Path m = ns.resolve("models/item/" + name + ".json");
         Path t = ns.resolve("textures/item/" + name + ".png");
         Path i = ns.resolve("items/" + name + ".json");
         Files.createDirectories(m.getParent());
         Files.createDirectories(t.getParent());
         Files.createDirectories(i.getParent());
         com.astra.AtomicIo.writeString(m, model.toString(), StandardCharsets.UTF_8);
         Files.copy(h.texture(), t, StandardCopyOption.REPLACE_EXISTING);
         com.astra.AtomicIo.writeString(i, "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"astra:item/" + name + "\"}}", StandardCharsets.UTF_8);
         n += 3;
      }

      return n;
   }

   public static ItemStack stack(int id) {
      ItemStack s = new ItemStack(Items.PAPER);
      s.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("astra", "hat_" + id));
      return s;
   }

   public record Hat(int id, String model, Path texture) {
   }
}
