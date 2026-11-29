package de.jakob.lotm.beyonders.corruption.effect.fool;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.util.ClientCorruptionCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;


//Fregoli delusion ONLY while Spirit Vision is on:
public final class FoolCorruptionClient {

    private static final long REROLL_MS = 5 * 60 * 1000L;
    private static final double RANGE_SQR = 30 * 30;

    private record CachedTexture(long bucket, ResourceLocation texture) {}

    private static final Map<Integer, CachedTexture> textureCache = new HashMap<>();

    private FoolCorruptionClient() {}

    public static boolean isActive() {
        return ClientCorruptionCache.getTier("fool").level() >= CorruptionTier.MINOR.level()
                && ClientCorruptionCache.isSpiritVisionActive();
    }

    //names
    public static String getFakeIdentity() {
        return "Klein Moretti";
    }

    //player skins (mixin)
    @Nullable
    public static PlayerSkin swappedSkin(AbstractClientPlayer target) {
        if (!isActive() || target == Minecraft.getInstance().player) return null;
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null) return null;
        List<PlayerInfo> others = connection.getOnlinePlayers().stream().filter(info -> !info.getProfile().getId().equals(target.getUUID())).sorted(Comparator.comparing(a -> a.getProfile().getId())).toList();
        if (others.isEmpty()) return null;
        Random random = new Random(target.getUUID().getLeastSignificantBits() ^ (System.currentTimeMillis() / REROLL_MS));
        return others.get(random.nextInt(others.size())).getSkin();
    }

    //mob textures (mixin)

    @Nullable
    @SuppressWarnings("unchecked")
    public static ResourceLocation borrowedTexture(LivingEntity target) {
        if (!isActive() || target instanceof Player) return null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        long bucket = System.currentTimeMillis() / REROLL_MS;
        CachedTexture cached = textureCache.get(target.getId());
        if (cached != null && cached.bucket() == bucket) return cached.texture();
        if (textureCache.size() > 512) textureCache.clear();
        List<Entity> others = new ArrayList<>();
        for (Entity e : mc.level.entitiesForRendering()) if (e != target && e instanceof LivingEntity && !(e instanceof Player) && e.distanceToSqr(target) < RANGE_SQR) others.add(e);
        ResourceLocation texture = null;
        if (!others.isEmpty()) {
            others.sort(Comparator.comparingInt(Entity::getId));
            Entity other = others.get(new Random(target.getUUID().getLeastSignificantBits() ^ bucket).nextInt(others.size()));
            try {
                EntityRenderer<Entity> renderer = (EntityRenderer<Entity>) mc.getEntityRenderDispatcher().getRenderer(other);
                texture = renderer.getTextureLocation(other);
            } catch (Exception ignored) {
            }
        }
        textureCache.put(target.getId(), new CachedTexture(bucket, texture));
        return texture;
    }
}