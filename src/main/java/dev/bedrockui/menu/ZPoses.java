package dev.bedrockui.menu;

public final class ZPoses {
   public static float[] thumb(ZEmotes.Emote var0) {
      String s = var0.id;

      return switch (s) {
         case "wave" -> p(-5.0F, 15.0F, 12.0F, 0.0F, 10.0F, 5.0F, 0.0F, 0.0F, 150.0F, 20.0F, 0.0F, -35.0F, 0.0F, 0.0F, 10.0F, 0.0F, 0.0F, -10.0F);
         case "follow" -> p(0.0F, -40.0F, 0.0F, 8.0F, -20.0F, 0.0F, -100.0F, 30.0F, 20.0F, 35.0F, 0.0F, -30.0F, -35.0F, 0.0F, 5.0F, 30.0F, 0.0F, -5.0F);
         case "point" -> p(-5.0F, 25.0F, 0.0F, 5.0F, 20.0F, 0.0F, -95.0F, 15.0F, 0.0F, 30.0F, 0.0F, -45.0F, -30.0F, 0.0F, 8.0F, 25.0F, 0.0F, -8.0F);
         case "clap" -> p(10.0F, 0.0F, 12.0F, 12.0F, 0.0F, 0.0F, -80.0F, -40.0F, 0.0F, -80.0F, 40.0F, 0.0F, -20.0F, 0.0F, 15.0F, 15.0F, 0.0F, -15.0F);
         case "shrug" -> p(8.0F, 0.0F, 22.0F, 0.0F, 0.0F, 0.0F, -35.0F, 0.0F, 85.0F, -35.0F, 0.0F, -85.0F, 0.0F, 0.0F, 12.0F, 0.0F, 0.0F, -12.0F);
         case "dance" -> p(0.0F, 25.0F, -18.0F, 0.0F, 25.0F, 12.0F, -20.0F, 0.0F, 140.0F, -60.0F, 0.0F, -60.0F, -55.0F, 0.0F, 20.0F, 15.0F, 0.0F, -20.0F);
         case "bow" -> p(35.0F, 0.0F, 0.0F, 40.0F, 0.0F, 0.0F, 30.0F, 0.0F, 45.0F, -60.0F, 45.0F, 0.0F, -10.0F, 0.0F, 5.0F, 20.0F, 0.0F, -5.0F);
         case "think" -> p(18.0F, -20.0F, 14.0F, 5.0F, -15.0F, 0.0F, -125.0F, -35.0F, 0.0F, -50.0F, 60.0F, 0.0F, 0.0F, 0.0F, 6.0F, -25.0F, 0.0F, -10.0F);
         case "facepalm" -> p(32.0F, 10.0F, 8.0F, 15.0F, 0.0F, 0.0F, -135.0F, -30.0F, 0.0F, 10.0F, 0.0F, -25.0F, -15.0F, 0.0F, 8.0F, 20.0F, 0.0F, -8.0F);
         case "victory" -> p(-25.0F, 0.0F, 0.0F, -8.0F, 0.0F, 0.0F, 0.0F, 0.0F, 145.0F, 0.0F, 0.0F, -145.0F, -15.0F, 0.0F, 28.0F, 10.0F, 0.0F, -28.0F);
         default -> ZEmotes.thumb(var0);
      };
   }

   private static float[] p(float... var0) {
      float[] afloat = new float[19];
      System.arraycopy(var0, 0, afloat, 0, var0.length);
      return afloat;
   }
}
