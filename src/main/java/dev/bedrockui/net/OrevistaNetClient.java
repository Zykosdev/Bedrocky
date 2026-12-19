package dev.bedrockui.net;

import dev.bedrockui.menu.ZCapes;
import dev.bedrockui.menu.ZEmotes;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.Context;

public final class OrevistaNetClient {
   private static boolean registered;

   private OrevistaNetClient() {
   }

   public static void init() {
      if (!registered) {
         registered = true;
         ClientPlayNetworking.registerGlobalReceiver(
            OrevistaNet.EmoteS2C.TYPE, (var0, var1) -> var1.client().execute(() -> ZEmotes.playOn(var0.entity(), var0.id()))
         );
         ClientPlayNetworking.registerGlobalReceiver(
            OrevistaNet.CapeS2C.TYPE, (var0, var1) -> var1.client().execute(() -> ZCapes.received(var0.entity(), var0.png()))
         );
      }
   }

   public static void sendCape(byte[] var0) {
      try {
         if (ClientPlayNetworking.canSend(OrevistaNet.CapeC2S.TYPE)) {
            ClientPlayNetworking.send(new OrevistaNet.CapeC2S(var0));
         }
      } catch (Throwable throwable) {
      }
   }

   public static void send(String var0) {
      try {
         if (ClientPlayNetworking.canSend(OrevistaNet.EmoteC2S.TYPE)) {
            ClientPlayNetworking.send(new OrevistaNet.EmoteC2S(var0));
         }
      } catch (Throwable throwable) {
      }
   }
}
