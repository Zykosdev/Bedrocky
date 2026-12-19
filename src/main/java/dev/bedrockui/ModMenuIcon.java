package dev.bedrockui;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

final class ModMenuIcon {
   private static boolean searched;
   private static Identifier sprite;
   private static Identifier texture;
   private static int texW;
   private static int texH;

   private ModMenuIcon() {
   }

   private static void find() {
      if (!searched) {
         searched = true;

         try {
            Optional<ModContainer> optional = FabricLoader.getInstance().getModContainer("modmenu");
            if (optional.isEmpty()) {
               return;
            }

            List<String> list = new ArrayList<>();

            for (Path path : optional.get().getRootPaths()) {
               Path path1 = path.resolve("assets/modmenu/textures/gui");
               if (Files.isDirectory(path1)) {
                  try (Stream<Path> stream = Files.walk(path1)) {
                     stream.filter(p -> p.toString().endsWith(".png")).forEach(p -> list.add(path1.relativize(p).toString().replace('\\', '/')));
                  }

                  BedrockUiClient.LOG.info("Mod Menu gui textures: {}", list);
                  String s3 = null;

                  for (String s : list) {
                     String s1 = s.toLowerCase();
                     boolean flag = s1.startsWith("sprites/");
                     String s2 = s1.substring(s1.lastIndexOf(47) + 1);
                     if (s2.startsWith("mods") && !s2.contains("update") && (s3 == null || flag)) {
                        s3 = s;
                     }
                  }

                  if (s3 != null) {
                     if (s3.startsWith("sprites/")) {
                        sprite = Identifier.fromNamespaceAndPath("modmenu", s3.substring("sprites/".length(), s3.length() - 4));
                     } else {
                        texture = Identifier.fromNamespaceAndPath("modmenu", "textures/gui/" + s3);

                        try (InputStream inputstream = Files.newInputStream(path1.resolve(s3))) {
                           byte[] abyte = inputstream.readNBytes(24);
                           texW = (abyte[16] & 255) << 24 | (abyte[17] & 255) << 16 | (abyte[18] & 255) << 8 | abyte[19] & 255;
                           texH = (abyte[20] & 255) << 24 | (abyte[21] & 255) << 16 | (abyte[22] & 255) << 8 | abyte[23] & 255;
                        }
                     }

                     BedrockUiClient.LOG.info("Mod Menu icon: sprite={}, texture={} ({}x{})", sprite, texture, texW, texH);
                     return;
                  }
               }
            }
         } catch (Throwable throwable2) {
            BedrockUiClient.LOG.warn("Could not look for the Mod Menu icon: {}", throwable2.toString());
         }
      }
   }

   static boolean draw(GuiGraphicsExtractor g, AbstractWidget w, int alpha) {
      find();

      try {
         RenderPipeline renderpipeline = RenderPipelines.GUI_TEXTURED;
         int i = ARGB.color(Math.min(255, Math.max(0, alpha)) / 255.0F, -1);
         if (sprite != null) {
            g.blitSprite(renderpipeline, sprite, w.getX(), w.getY(), w.getWidth(), w.getHeight(), i);
            return true;
         }

         if (texture != null && texW > 0 && texH > 0) {
            int j = Math.min(Math.min(texW, texH), 20);
            g.blit(renderpipeline, texture, w.getX() + (w.getWidth() - j) / 2, w.getY() + (w.getHeight() - j) / 2, 0.0F, 0.0F, j, j, texW, texH);
            return true;
         }
      } catch (Throwable throwable) {
         sprite = null;
         texture = null;
      }

      return false;
   }
}
