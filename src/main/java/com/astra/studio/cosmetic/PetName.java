package com.astra.studio.cosmetic;

import java.util.HashMap;
import java.util.Map;
import com.astra.studio.config.ModConfig;
import com.astra.studio.online.TextFilter;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.gui.Font.DisplayMode;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class PetName {
   public static final int MAX = 24;
   private static final float SIZE = 0.018F;
   private static final float GAP = 0.07F;
   private static final float FAR = 32.0F;
   private static final Map<String, String> CLEAN = new HashMap<>();
   private static final Map<String, Float> TOPS = new HashMap<>();
   public static int drawsForTest;

   public static String raw(String pet) {
      return ModConfig.get().petNames.getOrDefault(pet, "");
   }

   public static String own(String pet) {
      String s = raw(pet);
      return s.isEmpty() ? "" : CLEAN.computeIfAbsent(s, t -> TextFilter.clean(t, 24));
   }

   public static void set(String pet, String text) {
      if (CLEAN.size() > 100) {
         CLEAN.clear();
      }

      if (text.isBlank()) {
         ModConfig.get().petNames.remove(pet);
      } else {
         ModConfig.get().petNames.put(pet, text);
      }
   }

   private static float top(Cosmetics.Def pet, PetExtras.Spot s) {
      return TOPS.computeIfAbsent(pet.id(), k -> {
         float top = s.top();

         for (Cosmetics.Group g : pet.groups()) {
            float at = g.name().equals(s.head()) ? 0.0F : (s.head().equals(g.parent()) ? g.py() : Float.NaN);
            if (!Float.isNaN(at)) {
               for (Cosmetics.Box b : g.boxes()) {
                  top = Math.min(top, at + b.y());
               }
            }
         }

         return top;
      });
   }

   public static void draw(SubmitNodeCollector collector, PoseStack matrices, Cosmetics.Def pet, Cosmetics.Baked baked, float size) {
      String name = Cosmetics.drawing != null ? Cosmetics.drawing.petNames().getOrDefault(pet.id(), "") : own(pet.id());
      PetExtras.Spot s = name.isEmpty() ? null : PetExtras.spot(pet);
      if (s != null && !hudHidden() && !(matrices.last().pose().getScale(new Vector3f()).x > 3.0F * Math.max(1.0F, size))) {
         matrices.pushPose();

         for (String part : s.chain()) {
            ModelPart p = baked.parts.get(part);
            if (p != null) {
               if (!p.visible) {
                  matrices.popPose();
                  return;
               }

               p.translateAndRotate(matrices);
            }
         }

         float top = top(pet, s);
         if (PetExtras.hat(pet) != null && PetHats.place(PetExtras.hat(pet).id()) == PetHats.Place.TOP) {
            top = Math.min(top, s.top() - s.w() * 0.75F);
         }

         Vector3f at = new Matrix4f(matrices.last().pose()).transformPosition(new Vector3f(s.x() / 16.0F, top / 16.0F, s.z() / 16.0F));
         matrices.popPose();
         if (!(at.length() > 32.0F)) {
            PoseStack pose = new PoseStack();
            pose.translate(at.x, at.y + 0.07F + 0.162F, at.z);
            pose.mulPose(new Matrix4f().rotation(Minecraft.getInstance().gameRenderer.getMainCamera().rotation()));
            pose.scale(0.018F, -0.018F, 0.018F);
            FormattedCharSequence text = Component.literal(name).getVisualOrderText();
            collector.submitText(
               pose, -Minecraft.getInstance().font.width(text) / 2.0F, 0.0F, text, false, DisplayMode.NORMAL, 15728880, -1, 1073741824, 0
            );
            drawsForTest++;
         }
      }
   }

   private static boolean hudHidden() {
      //#if MC >= 26.1
      //$$ return Minecraft.getInstance().options.hideGui;
      //#else
      return !Minecraft.renderNames();
      //#endif
   }

   private PetName() {
   }
}
