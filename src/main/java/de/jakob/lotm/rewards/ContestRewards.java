package de.jakob.lotm.rewards;

import com.mojang.authlib.GameProfile;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

    public static final List<RewardSkin> SKINS = List.of(
            // add winners' skins here
    );

    private ContestRewards() {
    }

    public static List<RewardEffect> effectsOf(GameProfile profile, boolean onlineMode) {
        List<RewardEffect> result = new ArrayList<>();
        for (RewardEffect effect : EFFECTS) {
            for (RewardOwner owner : effect.owners) {
                if (owner.matches(profile, onlineMode)) {
                    result.add(effect);
                    break;
                }
            }
        }
        return result;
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
