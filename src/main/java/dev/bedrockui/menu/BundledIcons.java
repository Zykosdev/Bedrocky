package dev.bedrockui.menu;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

final class BundledIcons {
   private static final Map<String, Object> CACHE = new HashMap<>();

   private BundledIcons() {
   }

   static ZFriends.Tex get(String var0) {
      if (var0 == null) {
         return null;
      } else {
         Object object = CACHE.get(var0);
         if (object instanceof ZFriends.Tex zfriends$tex2) {
            return zfriends$tex2;
         } else if (object != null) {
            return null;
         } else {
            CACHE.put(var0, Boolean.FALSE);

            try {
               ZFriends.Tex zfriends$tex1;
               try (InputStream inputstream = BundledIcons.class.getResourceAsStream("/assets/orevista/bedrock_icons/" + var0 + ".png")) {
                  if (inputstream == null) {
                     return null;
                  }

                  BufferedImage bufferedimage = ImageIO.read(inputstream);
                  if (bufferedimage == null) {
                     return null;
                  }

                  ZFriends.Tex zfriends$tex = ZFriends.upload(bufferedimage, "bundled_icon_" + var0.toLowerCase().replaceAll("[^a-z0-9_]", "_"));
                  CACHE.put(var0, zfriends$tex);
                  zfriends$tex1 = zfriends$tex;
               }

               return zfriends$tex1;
            } catch (Throwable throwable1) {
               return null;
            }
         }
      }
   }
}
