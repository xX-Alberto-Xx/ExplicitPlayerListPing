package org.mcplayerlist.explicitping.mixin;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.apache.commons.lang3.tuple.Pair;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.yggdrasil.response.MinecraftTexturesPayload;
import com.mojang.util.UUIDTypeAdapter;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import static net.minecraft.util.Formatting.*;

@Mixin(PlayerListHud.class)
public class PlayerListPingMixin {
  @Unique
  private static final Set<Pair<UUID, Long>> EXCEPTIONS = Set.of(
    uuidAtTime("b3b18345-35bf-4b75-8e0c-dbf0f820656e", 1455574119433L), // 101111: Uniform gray
    uuidAtTime("b3b18345-35bf-4b75-8e0c-dbf0f820656e", 1457992533103L), // 101111: Ping icon
    uuidAtTime("b3b18345-35bf-4b75-8e0c-dbf0f820656e", 1457992565681L), // 101111: Players icon
    uuidAtTime("50c8510b-5ea0-4d60-be9a-7d542d6cd156", 1618009452215L), // MHF_ArrowRight: Right arrow on wooden background
    uuidAtTime("059ebbf1-6a55-4173-804a-703c2bd05ec8", 1618009452224L), // lobwotscha: Wood
    uuidAtTime("fd47cb8b-8364-4bf7-ab2b-e186db25fc0d", 1644705116468L), // CUCFL12: Uniform gray
    uuidAtTime("6e309a20-ac35-43be-9ffd-f0982b06c01d", 1705156417120L), // SapnapKMC: Ping icon
    uuidAtTime("baddf21e-1f5a-4df3-8ecf-cd960ca4c09b", 1705156582512L), // AnderBT: Players icon
    uuidAtTime("50c8510b-5ea0-4d60-be9a-7d542d6cd156", 1706001067901L), // MHF_ArrowRight: Right arrow on wooden background
    uuidAtTime("05e4973e-99d9-44f6-b736-67e1337bcb39", 1759702578555L), // Mine_Skin: Wood
    uuidAtTime("11349011-57e1-4c84-915a-3c0f73dfc345", 1760386773979L), // Zoleeey: Right arrow on wooden background
    uuidAtTime("da05cd79-fdb7-402e-a7c6-33ccdff3028c", 1765041675365L)  // Fernand0al0ns0: Right arrow on gray background
  );
  @Unique
  private static final Gson GSON = new GsonBuilder().registerTypeAdapter(UUID.class, new UUIDTypeAdapter()).create();
  @Unique
  private static final String render_SIGNATURE =
    "render(Lnet/minecraft/client/gui/DrawContext;ILnet/minecraft/scoreboard/Scoreboard;Lnet/minecraft/scoreboard/ScoreboardObjective;)V";
  @Unique
  private static final String renderLatencyIcon_SIGNATURE =
    "renderLatencyIcon(Lnet/minecraft/client/gui/DrawContext;IIILnet/minecraft/client/network/PlayerListEntry;)V";
  @Unique
  private static final Formatting[] COLORS = { GREEN, YELLOW, GOLD, RED, DARK_RED };
  @Unique
  private int maxPingWidth;
  @Shadow
  @Final
  private MinecraftClient client;

  @Inject(
    method = render_SIGNATURE,
    at = @At(
      value = "INVOKE",
      target = "Ljava/util/List;size()I",
      ordinal = 0
    ),
    locals = LocalCapture.CAPTURE_FAILHARD
  )
  private void computeMaxPingWidth(
    DrawContext context, int scaledWindowWidth, Scoreboard scoreboard, ScoreboardObjective objective,
    CallbackInfo callbackInfo, List<PlayerListEntry> list
  ) {
    this.maxPingWidth = list.stream()
      .filter(this::shouldShowPing)
      .map(PlayerListPingMixin::getLatencyText)
      .mapToInt(this.client.textRenderer::getWidth)
      .max()
      .orElse(0);
  }

  @ModifyConstant(
    method = render_SIGNATURE,
    constant = @Constant(intValue = 13)
  )
  private int changeEntryPingWidth(int pingWidth) { return this.maxPingWidth; }

  @Inject(
    method = renderLatencyIcon_SIGNATURE,
    at = @At(
      value = "INVOKE",
      target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIII)V"
    ),
    cancellable = true,
    locals = LocalCapture.CAPTURE_FAILHARD
  )
  private void renderLatencyText(
    DrawContext context, int width, int x, int y, PlayerListEntry entry, CallbackInfo callbackInfo, Identifier identifier
  ) {
    if (this.shouldShowPing(entry)) {
      String path = identifier.getPath();
      char last = path.charAt(path.length() - 1);
      String text = (last >= '1' && last <= '5' ? COLORS['5' - last] : GRAY) + getLatencyText(entry);

      context.drawTextWithShadow(
        this.client.textRenderer, text, x + width - this.client.textRenderer.getWidth(text), y, 0xFFFFFFFF
      );
    }

    callbackInfo.cancel();
  }

  @Unique
  private boolean shouldShowPing(PlayerListEntry entry) {
    Property textures = this.client.getApiServices().sessionService().getPackedTextures(entry.getProfile());
    if (textures == null) return true;

    try {
      MinecraftTexturesPayload result = GSON.fromJson(
        new String(Base64.getDecoder().decode(textures.value()), StandardCharsets.UTF_8), MinecraftTexturesPayload.class
      );

      return result == null || !EXCEPTIONS.contains(Pair.of(result.profileId(), result.timestamp()));
    } catch (JsonParseException | IllegalArgumentException e) {
      return true;
    }
  }

  @Unique
  private static String getLatencyText(PlayerListEntry entry) {
    int latency = entry.getLatency();
    return latency < 0 ? " X" : (" " + latency);
  }

  @Unique
  private static Pair<UUID, Long> uuidAtTime(String profileId, long timestamp) {
    return Pair.of(UUID.fromString(profileId), timestamp);
  }
}
