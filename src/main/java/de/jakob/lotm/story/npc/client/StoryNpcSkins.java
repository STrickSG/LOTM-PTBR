package de.jakob.lotm.story.npc.client;

import com.mojang.authlib.properties.PropertyMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.ResolvableProfile;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@OnlyIn(Dist.CLIENT)
public final class StoryNpcSkins {

    public record Skin(ResourceLocation texture, boolean slim) {}

    private static final Map<String, Skin> CACHE = new ConcurrentHashMap<>();
    private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();

    private StoryNpcSkins() {}

    public static Skin get(String skin, boolean slim) {
        if (skin == null || skin.isBlank()) return new Skin(DefaultPlayerSkin.getDefaultTexture(), slim);
        Skin cached = CACHE.get(skin);
        if (cached != null) return cached;

        if (skin.startsWith("player:") || skin.startsWith("uuid:")) {
            if (LOADING.add(skin)) load(skin);
            return new Skin(DefaultPlayerSkin.getDefaultTexture(), slim);
        }

        ResourceLocation rl = ResourceLocation.tryParse(skin);
        if (rl == null) return new Skin(DefaultPlayerSkin.getDefaultTexture(), slim);
        if (!rl.getPath().endsWith(".png")) {
            rl = ResourceLocation.fromNamespaceAndPath(rl.getNamespace(), "textures/entity/story_npc/" + rl.getPath() + ".png");
        }
        Skin result = new Skin(rl, slim);
        CACHE.put(skin, result);
        return result;
    }

    private static void load(String skin) {
        Minecraft mc = Minecraft.getInstance();
        ResolvableProfile profile;
        if (skin.startsWith("uuid:")) {
            UUID uuid;
            try {
                uuid = UUID.fromString(skin.substring(5));
            } catch (IllegalArgumentException e) {
                return;
            }
            profile = new ResolvableProfile(Optional.empty(), Optional.of(uuid), new PropertyMap());
        } else {
            profile = new ResolvableProfile(Optional.of(skin.substring(7)), Optional.empty(), new PropertyMap());
        }
        profile.resolve().thenAccept(resolved -> mc.execute(() ->
                mc.getSkinManager().getOrLoad(resolved.gameProfile()).thenAccept(playerSkin ->
                        CACHE.put(skin, new Skin(playerSkin.texture(), playerSkin.model() == PlayerSkin.Model.SLIM)))));
    }
}
