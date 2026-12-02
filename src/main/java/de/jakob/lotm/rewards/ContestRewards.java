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

/**
 * Contest rewards. This is the only file to edit when adding a winner.
 *
 * <h2>Personal photon effect</h2>
 * Add a {@link RewardEffect} to {@link #EFFECTS}. The fx name is the file name in {@code assets/lotmcraft/fx/} without
 * ".fx". Effects only play on beyonders, are visible to everyone nearby, and the owner switches theirs on/off with
 * {@code /cosmetic effect}. Ops can try any effect on themselves with {@code /cosmetic preview <id>}.
 * <pre>{@code
 * RewardEffect.builder("steve_halo", "sun_halo")      // reward id, fx name
 *         .owner("Steve", "8667ba71-b85a-4004-af54-457a9734eed7")   // or .owner("Steve") without a UUID
 *         .atHead().offset(0.3).scale(0.5)             // anchor: atFeet() (default) / atBody() / atHead()
 *         .loop()                                      // loop() (default) / every(ticks) / onAbilityUse("ability_id", ...)
 *         .pathways("sun").sequences(5, 0)             // optional: pathway(s), sequence range (5 or stronger)
 *         .whileActive("sun_halo")                     // optional: only while a toggle ability is active
 *         .build(),
 * }</pre>
 * Use {@code loop()} for fx authored to loop forever, {@code every(ticks)} or {@code onAbilityUse(...)} for one-shots.
 *
 * <h2>Worn cosmetic</h2>
 * Code-rendered extras (crowns, glasses, wings, pets...) go in {@link #COSMETICS}; each picks a
 * {@link RewardCosmetic.Look} drawn by {@code rendering.cosmetics.CosmeticLayer}. They show on anyone, beyonder or not,
 * unless {@code pathways(...)} narrows them. Owners switch them with {@code /cosmetic wear|remove <id>} ({@code /cosmetic
 * mine} lists them); new looks need a renderer there too.
 * <pre>{@code
 * RewardCosmetic.builder("steve_wings", RewardCosmetic.Look.ANGEL_WINGS)
 *         .owner("Steve", "8667ba71-b85a-4004-af54-457a9734eed7")
 *         .pathways("sun")                             // optional
 *         .build(),
 * }</pre>
 *
 * <h2>All-access</h2>
 * Players in {@link #ALL_ACCESS} (and the {@code Dev} account of a {@code runClient} dev launch, never in a built jar)
 * may wear every effect and cosmetic and switch them freely. Their pathway conditions are skipped unless they turn
 * them on with {@code /cosmetic conditions on}.
 *
 * <h2>NPC skin</h2>
 * Put the 64x64 skin at {@code assets/lotmcraft/textures/entity/npc/contest/<id>.png} and add a {@link RewardSkin} to
 * {@link #SKINS}. Every beyonder NPC that would get a random skin has a {@link #SKIN_CHANCE} chance to pick one of the
 * contest skins allowed for its pathway instead. Ops can spawn an NPC wearing one with {@code /cosmetic spawnskin <id>}.
 * <pre>{@code
 * RewardSkin.of("steve", "Steve"),                         // any pathway
 * RewardSkin.of("alex", "Alex").slimArms().pathways("fool"), // Alex model, only fool NPCs
 * }</pre>
 */
public final class ContestRewards {

    public static final float SKIN_CHANCE = 0.05f;

    public static final List<RewardEffect> EFFECTS = List.of(
            // add winners' effects here
    );

    public static final List<RewardCosmetic> COSMETICS = List.of(
            // TODO: replace the placeholder owner with the winner's real name + UUID
            RewardCosmetic.builder("glitch_crown", RewardCosmetic.Look.GLITCH_CROWN)
                    .owner("TODO-error-crown", "00000000-0000-0000-0000-000000000000")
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
