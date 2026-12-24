package com.astra.studio.cosmetic;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.model.geom.ModelPart;

public final class CosDump {
   public static int write(File f) throws IOException {
      int n = 0;

      try (PrintWriter o = new PrintWriter(f, StandardCharsets.UTF_8)) {
         for (Cosmetics.Def d : Cosmetics.ALL) {
            if (d.slot() != Cosmetics.Slot.AURA && !d.id().startsWith("prem_gold_")) {
               n++;
               o.println("D " + d.id() + " " + d.slot() + " " + d.anchor());
               Cosmetics.Baked b = Cosmetics.baked(d, true);

               try {
                  Cosmetics.animate(d, b, 20.0F, 0.0F);
               } catch (RuntimeException var12) {
                  o.println("X " + var12);
               }

               for (Cosmetics.Group g : d.groups()) {
                  ModelPart p = b.parts.get(g.name());
                  o.println(
                     "G "
                        + g.name()
                        + " "
                        + (g.parent() == null ? "-" : g.parent())
                        + " "
                        + g.px()
                        + " "
                        + g.py()
                        + " "
                        + g.pz()
                        + " "
                        + g.rx()
                        + " "
                        + g.ry()
                        + " "
                        + g.rz()
                        + (
                           p == null
                              ? " -"
                              : " "
                                 + p.x
                                 + " "
                                 + p.y
                                 + " "
                                 + p.z
                                 + " "
                                 + p.xRot
                                 + " "
                                 + p.yRot
                                 + " "
                                 + p.zRot
                                 + " "
                                 + p.xScale
                                 + " "
                                 + p.yScale
                                 + " "
                                 + p.zScale
                                 + " "
                                 + (p.visible ? 1 : 0)
                        )
                  );

                  for (Cosmetics.Box x : g.boxes()) {
                     o.println(
                        "B "
                           + x.x()
                           + " "
                           + x.y()
                           + " "
                           + x.z()
                           + " "
                           + x.w()
                           + " "
                           + x.h()
                           + " "
                           + x.d()
                           + " "
                           + Integer.toHexString(x.mat().base())
                           + " "
                           + Integer.toHexString(x.mat().second())
                           + " "
                           + x.mat().pattern()
                           + " "
                           + (x.mat().glow() ? 1 : 0)
                           + (x.mat().dye() ? 1 : 0)
                           + (x.mat().art() != null ? 1 : 0)
                     );
                  }
               }
            }
         }
      }

      return n;
   }

   private CosDump() {
   }
}
