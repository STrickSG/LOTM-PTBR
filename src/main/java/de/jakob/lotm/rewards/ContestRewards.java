package de.jakob.lotm.rewards;

import com.mojang.authlib.GameProfile;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.util.RandomSource;
import net.neoforged.fml.loading.FMLEnvironment;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class ContestRewards {

    public static final float SKIN_CHANCE = 0.05f;

    public static final List<RewardEffect> EFFECTS = List.of(
            // add winners' effects here
    );

    public static final List<RewardCosmetic> COSMETICS = List.of(
            RewardCosmetic.builder("glitch_crown", RewardCosmetic.Look.GLITCH_CROWN)
                    .owner("Liam_Theta", "2c08243f-2e6b-4a99-86a8-4a3e742bdcd1")
                    .pathways("error")
                    .replacesSunHalo()
                    .build(),
            RewardCosmetic.builder("chain_glasses", RewardCosmetic.Look.CHAIN_GLASSES)
                    .owner("PlayWithMaulana")
                    .build(),
            RewardCosmetic.builder("monocle_raven", RewardCosmetic.Look.MONOCLE_RAVEN)
                    .owner("_aromat_", "e76ebd80-5a87-46ac-8cc7-a4f9788432b2")
                    .build(),
            RewardCosmetic.builder("angel_wings", RewardCosmetic.Look.ANGEL_WINGS)
                    .owner("Rarws", "64fa1872-5fa3-4f2c-ba20-55fa808f3a3f")
                    .owner("_dscp", "4ee331aa-449b-4a17-af98-467deec1c579")
                    .build(),
            RewardCosmetic.builder("door_orbit", RewardCosmetic.Look.DOOR_ORBIT)
                    .owner("xSlash06", "b2b0a0a7-f2ab-4e49-9f6c-e9a32a150745")
                    .pathways("door")
                    .build()
    );

    public static final Set<UUID> ALL_ACCESS = Set.of(
            UUID.fromString("6c6e31d0-3785-4fed-8c4e-c9828751c890")
    );

    /** The runClient account name (see build.gradle); all-access only in a dev environment. */
    private static final String DEV_NAME = "Dev";

    public static final List<RewardSkin> SKINS = List.of(
            // add winners' skins here
    );

    private ContestRewards() {
    }

    public static List<RewardEffect> effectsOf(GameProfile profile, boolean onlineMode) {
        List<RewardEffect> result = new ArrayList<>();
        for (RewardEffect effect : EFFECTS) if (ownedBy(effect.owners, profile, onlineMode)) result.add(effect);
        return result;
    }

    public static boolean hasAllAccess(GameProfile profile) {
        if (profile.getId() != null && ALL_ACCESS.contains(profile.getId())) return true;
        return !FMLEnvironment.production && DEV_NAME.equals(profile.getName());
    }

    public static boolean ownedBy(List<RewardOwner> owners, GameProfile profile, boolean onlineMode) {
        for (RewardOwner owner : owners) if (owner.matches(profile, onlineMode)) return true;
        return false;
    }

    @Nullable
    public static RewardCosmetic cosmeticById(String id) {
        for (RewardCosmetic cosmetic : COSMETICS) if (cosmetic.id.equals(id)) return cosmetic;
        return null;
    }

    public static List<String> allIds() {
        List<String> ids = new ArrayList<>();
        for (RewardEffect effect : EFFECTS) ids.add(effect.id);
        for (RewardCosmetic cosmetic : COSMETICS) ids.add(cosmetic.id);
        return ids;
    }

    @Nullable
    public static RewardEffect effectById(String id) {
        for (RewardEffect effect : EFFECTS) if (effect.id.equals(id)) return effect;
        return null;
    }

    @Nullable
    public static RewardSkin skinById(String id) {
        for (RewardSkin skin : SKINS) if (skin.id().equals(id)) return skin;
        return null;
    }

    @Nullable
    public static String rollNpcSkin(RandomSource random, String pathway) {
        if (SKINS.isEmpty() || random.nextFloat() >= SKIN_CHANCE) return null;
        List<RewardSkin> eligible = SKINS.stream().filter(skin -> skin.allows(pathway)).toList();
        if (eligible.isEmpty()) return null;
        return eligible.get(random.nextInt(eligible.size())).skinName();
    }

    public static boolean isSlimSkin(String skinName) {
        if (!skinName.startsWith(RewardSkin.SKIN_PREFIX)) return false;
        RewardSkin skin = skinById(skinName.substring(RewardSkin.SKIN_PREFIX.length()));
        return skin != null && skin.slim();
    }

    public static void validate() {
        Set<String> ids = new HashSet<>();
        for (RewardEffect effect : EFFECTS) {
            if (!ids.add(effect.id)) LOTMCraft.LOGGER.warn("[ContestRewards] Duplicate effect id '{}'", effect.id);
            checkPathways("effect " + effect.id, effect.pathways);
            for (String ability : effect.activeAbilities) checkAbility(effect.id, ability);
            for (String ability : effect.triggerAbilities) checkAbility(effect.id, ability);
        }
        for (RewardCosmetic cosmetic : COSMETICS) {
            if (!ids.add(cosmetic.id)) LOTMCraft.LOGGER.warn("[ContestRewards] Duplicate effect/cosmetic id '{}'", cosmetic.id);
            checkPathways("cosmetic " + cosmetic.id, cosmetic.pathways);
        }
        ids.clear();
        for (RewardSkin skin : SKINS) {
            if (!ids.add(skin.id())) LOTMCraft.LOGGER.warn("[ContestRewards] Duplicate skin id '{}'", skin.id());
            checkPathways("skin " + skin.id(), skin.pathways());
        }
    }

    private static void checkPathways(String what, Set<String> pathways) {
        for (String pathway : pathways) {
            if (!BeyonderData.pathways.contains(pathway)) {
                LOTMCraft.LOGGER.warn("[ContestRewards] Unknown pathway '{}' on {}", pathway, what);
            }
        }
    }

    private static void checkAbility(String effectId, String abilityId) {
        if (LOTMCraft.abilityHandler != null && LOTMCraft.abilityHandler.getById(abilityId) == null) {
            LOTMCraft.LOGGER.warn("[ContestRewards] Unknown ability '{}' on effect {}", abilityId, effectId);
        }
    }
}
