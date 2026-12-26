package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.sun_pathway.PureWhiteLightEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class PureWhiteLightAbility extends SelectableAbility {

    private static final int FORM = 0, SURGE = 1, DISMISS = 2;
    private static final double FORM_DISTANCE = 10;
    private static final int TARGET_RANGE = 80;

    public PureWhiteLightAbility(String id) {
        super(id, 4, "purification", "purification_holy", "light_strong", "light_source");
        optimalDistance = 25f;
        canBeCopied = false;
        canBeReplicated = false;
        baseDamage = 44.8f;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(5330f, 1800f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1800;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.pure_white_light.form", "ability.lotmcraft.pure_white_light.surge", "ability.lotmcraft.pure_white_light.dismiss"};
    }

    private static boolean trueSun(int seq) { return seq <= 0; }

    private List<PureWhiteLightEntity> masses(ServerLevel level, LivingEntity owner) {
        List<PureWhiteLightEntity> out = new ArrayList<>();
        level.getEntities(EntityTypeTest.forClass(PureWhiteLightEntity.class),
                e -> e.mode() == PureWhiteLightEntity.MASS && owner.getUUID().equals(e.owner()), out);
        return out;
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        float damage = baseDamage * (float) multiplier(entity);
        if (selected == DISMISS) dismiss(serverLevel, entity);
        else if (selected == SURGE) surge(serverLevel, entity, damage);
        else form(serverLevel, entity, seq, damage);
    }

    private void form(ServerLevel level, LivingEntity entity, int seq, float damage) {
        int max = trueSun(seq) ? 9 : 3;
        if (masses(level, entity).size() >= max) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.pure_white_light.max_masses", max).withColor(0xffffff));
            return;
        }
        Vec3 pos = entity.getEyePosition().add(entity.getLookAngle().normalize().scale(FORM_DISTANCE));
        int lifetime = 20 * 60 * (trueSun(seq) ? 20 : 10);
        level.addFreshEntity(PureWhiteLightEntity.mass(ModEntities.PURE_WHITE_LIGHT.get(), level, entity, pos, damage, lifetime));
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 4f, .6f);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 4f, .5f);
    }

    private void dismiss(ServerLevel level, LivingEntity entity) {
        List<PureWhiteLightEntity> list = masses(level, entity);
        for (PureWhiteLightEntity mass : list) mass.discard();
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.pure_white_light.dismissed", list.size()).withColor(0xffffff));
        if (!list.isEmpty()) level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 2f, .8f);
    }

    @Override
    protected boolean shouldConsumeSpirituality(LivingEntity entity) {
        if (getCastSubAbilityIndex(entity) == DISMISS) return false;
        return super.shouldConsumeSpirituality(entity);
    }

    private void surge(ServerLevel level, LivingEntity entity, float damage) {
        Vec3 target = AbilityUtil.getTargetLocation(entity, TARGET_RANGE, 3);
        for (PureWhiteLightEntity mass : masses(level, entity)) {
            if (mass.position().distanceTo(entity.position()) > 160) continue;
            level.addFreshEntity(PureWhiteLightEntity.wave(ModEntities.PURE_WHITE_LIGHT.get(), level, entity, mass.position(), target, damage * 1.2f, 7f));
        }
        Vec3 from = entity.getEyePosition().add(entity.getLookAngle().normalize().scale(3));
        level.addFreshEntity(PureWhiteLightEntity.wave(ModEntities.PURE_WHITE_LIGHT.get(), level, entity, from, target, damage * 1.2f, 6f));
        level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 4f, .5f);
        level.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2f, 1.6f);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.worthy(entity, NPCAI.castRange(entity)) || !NPCAI.canSee(entity)) return -1;
        return level instanceof ServerLevel s && masses(s, entity).isEmpty() ? FORM : SURGE;
    }
}
