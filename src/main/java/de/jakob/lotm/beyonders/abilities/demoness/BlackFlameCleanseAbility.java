package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.beyonders.abilities.demoness.common.Affliction;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonicDisease;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.BlackFlame;
import de.jakob.lotm.beyonders.abilities.demoness.common.CharmStacks;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.sun.SunPurity;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class BlackFlameCleanseAbility extends SelectableAbility {

    private static final List<Holder<MobEffect>> SPIRITUAL = List.of(ModEffects.MENTAL_PLAGUE, ModEffects.LOOSING_CONTROL,
            ModEffects.FEAR, ModEffects.FOOLING, ModEffects.ASLEEP, ModEffects.REVERSED_CONTROLS, ModEffects.SPIRIT_CALLED,
            ModEffects.PLEASURE, MobEffects.CONFUSION, MobEffects.DARKNESS, MobEffects.BAD_OMEN);
    private static final double RADIUS = 7;

    public BlackFlameCleanseAbility(String id) {
        super(id, 14, "cleansing");
        hasOptimalDistance = false;
        hasDynamicCooldown = true;
        canBeImitated = false;
        dynamicCooldown = new LinkedList<>(List.of(4, 6, 8, 10, 12));
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(1400f, 900f, 520f, 300f, 240f));
        baseDamage = 15.1f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 130;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.black_flame_cleanse.self", "ability.lotmcraft.black_flame_cleanse.others"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!(entity instanceof Player)) selectedAbility = 0;
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        if (selectedAbility == 0) {
            int removed = cleanse(serverLevel, entity);
            DemonessUtil.msg(entity, DemonessUtil.FLAME_COLOR, "ability.lotmcraft.black_flame_cleanse.cleansed", removed);
            return;
        }
        FxHandler.play(serverLevel, "black_flame_wave", entity.position().add(0, 0.2, 0), RADIUS / 7);
        int removed = cleanse(serverLevel, entity);
        for (LivingEntity other : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), RADIUS, false, true)) {
            if (!SunPurity.isSpiritCreature(other)) removed += cleanse(serverLevel, other);
        }
        for (LivingEntity ghost : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), RADIUS)) {
            if (!SunPurity.isSpiritCreature(ghost)) continue;
            ghost.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.BLACK_FLAME, entity), baseDamage * 2.5f);
            BlackFlame.ignite(ghost, entity, 20 * 5, baseDamage * 0.6f, sequence);
        }
        DemonessUtil.msg(entity, DemonessUtil.FLAME_COLOR, "ability.lotmcraft.black_flame_cleanse.cleansed", removed);
    }

    private static int cleanse(ServerLevel level, LivingEntity target) {
        int removed = 0;
        for (Holder<MobEffect> effect : SPIRITUAL) {
            if (target.hasEffect(effect)) {
                target.removeEffect(effect);
                removed++;
            }
        }
        if (CharmStacks.stacks(target) > 0) {
            CharmStacks.clear(target);
            removed++;
        }
        CharmAbility.getCharmed().remove(target.getUUID());
        if (DemonicDisease.cure(target)) removed++;
        if (DemonicDisease.cureRot(target)) removed++;
        if (Affliction.typeOf(target) == Affliction.Type.DISEASE && Affliction.cleanse(target, 0)) removed++;
        FxHandler.playOnBody(level, "black_flame_burn", target);
        level.sendParticles(ModParticles.BLACK_FLAME.get(), target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                24, target.getBbWidth() * 0.4, target.getBbHeight() * 0.4, target.getBbWidth() * 0.4, 0.02);
        level.playSound(null, target.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1f, 0.7f);
        return removed;
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return NPCAI.hasHarmfulEffect(entity) ? npcFirst(entity, 0) : -1;
    }
}
