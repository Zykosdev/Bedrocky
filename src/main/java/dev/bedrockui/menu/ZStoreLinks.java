package dev.bedrockui.menu;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ZStoreLinks {
   private static final Pattern DRIVE = Pattern.compile("drive\\.google\\.com/(?:file/d/|open\\?id=|uc\\?id=)([\\w-]+)");

   private ZStoreLinks() {
   }

   public static String direct(String var0) {
      if (var0 == null) {
         return null;
      } else {
         Matcher matcher = DRIVE.matcher(var0);
         if (matcher.find()) {
            return "https://drive.usercontent.google.com/download?id=" + matcher.group(1) + "&export=download&confirm=t";
         } else if (var0.contains("1drv.ms/") || var0.contains("onedrive.live.com/")) {
            String s = Base64.getUrlEncoder().withoutPadding().encodeToString(var0.getBytes(StandardCharsets.UTF_8));
            return "https://api.onedrive.com/v1.0/shares/u!" + s + "/root/content";
         } else {
            return var0.contains("dropbox.com/")
               ? var0.replaceAll("([?&])dl=0", "$1dl=1") + (var0.contains("dl=") ? "" : (var0.contains("?") ? "&" : "?") + "dl=1")
               : var0;
         }
      }
   }
}
