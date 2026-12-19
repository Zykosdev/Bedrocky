package dev.bedrockui.net;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.Context;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class OrevistaNet implements ModInitializer {
   @Override
   public void onInitialize() {
      PayloadTypeRegistry.serverboundPlay().register(OrevistaNet.CapeC2S.TYPE, OrevistaNet.CapeC2S.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(OrevistaNet.CapeS2C.TYPE, OrevistaNet.CapeS2C.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(OrevistaNet.CapeC2S.TYPE, (var0, var1) -> {
         ServerPlayer serverplayer = var1.player();
         byte[] abyte = var0.png() == null ? new byte[0] : var0.png();
         if (abyte.length <= 30000) {
            OrevistaNet.CapeS2C orevistanet$capes2c = new OrevistaNet.CapeS2C(serverplayer.getId(), abyte);

            for (ServerPlayer serverplayer1 : PlayerLookup.tracking(serverplayer)) {
               if (serverplayer1 != serverplayer && ServerPlayNetworking.canSend(serverplayer1, OrevistaNet.CapeS2C.TYPE)) {
                  ServerPlayNetworking.send(serverplayer1, orevistanet$capes2c);
               }
            }
         }
      });
      PayloadTypeRegistry.serverboundPlay().register(OrevistaNet.EmoteC2S.TYPE, OrevistaNet.EmoteC2S.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(OrevistaNet.EmoteS2C.TYPE, OrevistaNet.EmoteS2C.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(OrevistaNet.EmoteC2S.TYPE, (var0, var1) -> {
         ServerPlayer serverplayer = var1.player();
         String s = var0.id() == null ? "" : var0.id();
         if (s.length() <= 64) {
            OrevistaNet.EmoteS2C orevistanet$emotes2c = new OrevistaNet.EmoteS2C(serverplayer.getId(), s);

            for (ServerPlayer serverplayer1 : PlayerLookup.tracking(serverplayer)) {
               if (serverplayer1 != serverplayer && ServerPlayNetworking.canSend(serverplayer1, OrevistaNet.EmoteS2C.TYPE)) {
                  ServerPlayNetworking.send(serverplayer1, orevistanet$emotes2c);
               }
            }
         }
      });
   }

   public record CapeC2S(byte[] png) implements CustomPacketPayload {
      public static final Type<OrevistaNet.CapeC2S> TYPE = new Type<>(Identifier.fromNamespaceAndPath("orevista", "cape"));
      public static final StreamCodec<RegistryFriendlyByteBuf, OrevistaNet.CapeC2S> CODEC = StreamCodec.composite(
         ByteBufCodecs.BYTE_ARRAY, OrevistaNet.CapeC2S::png, OrevistaNet.CapeC2S::new
      );

      @Override
      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record CapeS2C(int entity, byte[] png) implements CustomPacketPayload {
      public static final Type<OrevistaNet.CapeS2C> TYPE = new Type<>(Identifier.fromNamespaceAndPath("orevista", "cape_show"));
      public static final StreamCodec<RegistryFriendlyByteBuf, OrevistaNet.CapeS2C> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT, OrevistaNet.CapeS2C::entity, ByteBufCodecs.BYTE_ARRAY, OrevistaNet.CapeS2C::png, OrevistaNet.CapeS2C::new
      );

      @Override
      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record EmoteC2S(String id) implements CustomPacketPayload {
      public static final Type<OrevistaNet.EmoteC2S> TYPE = new Type<>(Identifier.fromNamespaceAndPath("orevista", "emote"));
      public static final StreamCodec<RegistryFriendlyByteBuf, OrevistaNet.EmoteC2S> CODEC = StreamCodec.composite(
         ByteBufCodecs.STRING_UTF8, OrevistaNet.EmoteC2S::id, OrevistaNet.EmoteC2S::new
      );

      @Override
      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record EmoteS2C(int entity, String id) implements CustomPacketPayload {
      public static final Type<OrevistaNet.EmoteS2C> TYPE = new Type<>(Identifier.fromNamespaceAndPath("orevista", "emote_play"));
      public static final StreamCodec<RegistryFriendlyByteBuf, OrevistaNet.EmoteS2C> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT, OrevistaNet.EmoteS2C::entity, ByteBufCodecs.STRING_UTF8, OrevistaNet.EmoteS2C::id, OrevistaNet.EmoteS2C::new
      );

      @Override
      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }
}
