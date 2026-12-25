package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorClones;
import de.jakob.lotm.beyonders.abilities.fool.HistoricalVoidSummoningAbility;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class MirrorEntitySummoningAbility extends HistoricalVoidSummoningAbility {

    private static final int[] SUBS = {1, 3, 4, 5};

    public MirrorEntitySummoningAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 1));
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.mirror_entity_summoning.summon",
                "ability.lotmcraft.mirror_entity_summoning.mark_entity",
                "ability.lotmcraft.mirror_entity_summoning.mark_self",
                "ability.lotmcraft.mirror_entity_summoning.return_all"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (abilityIndex < 0 || abilityIndex >= SUBS.length) return;
        super.castSelectedAbility(level, entity, SUBS[abilityIndex]);
    }

    private static final java.util.Set<String> OWN_TEXT = java.util.Set.of("select_entity", "entity_returned", "returned_all", "summoned_entity");

    @Override
    protected String textKey(String key) {
        return OWN_TEXT.contains(key) ? "ability.lotmcraft.mirror_entity_summoning." + key : super.textKey(key);
    }

    @Override
    protected boolean announcesProjection() {
        return false;
    }

    @Override
    protected void onEntitySummoned(ServerLevel level, Entity entity) {
        MirrorClones.markGlass(entity);
        if (entity instanceof LivingEntity living) MirrorClones.shine(living);
        MirrorClones.shatter(level, entity.position().add(0, entity.getBbHeight() * 0.5, 0), Math.max(0.6f, entity.getBbHeight() / 1.8f));
        level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.4f, 0.8f);
    }
}
