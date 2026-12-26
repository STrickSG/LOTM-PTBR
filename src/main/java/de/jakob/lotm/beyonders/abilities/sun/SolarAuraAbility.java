package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;

import java.util.*;

public abstract class SolarAuraAbility extends ToggleAbility {

    private static final int BUFF_TICKS = 40;
    private final Map<UUID, List<UUID>> fx = new HashMap<>();

    protected record Buff(Holder<MobEffect> effect, int amplifier) {}

    protected SolarAuraAbility(String id) {
        super(id, "purification", "light_weak", "morale_boost");
        hasOptimalDistance = false;
        canBeCopied = false;
        tickRate = 10;
        canBeImitated = false;
    }

    protected abstract SunCombat.State state();
    protected abstract List<Buff> selfBuffs();
    protected abstract List<Buff> allyBuffs();
    protected abstract double radius();
    protected abstract float fieldDamage(LivingEntity caster);
    protected abstract String[] auraFx();
    protected Set<SunCombat.State> exclusive() { return Set.of(); }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!level.isClientSide && !isActiveForEntity(entity)) {
            for (SunCombat.State other : exclusive()) {
                if (SunCombat.has(entity, other)) {
                    AbilityUtil.sendActionBar(entity, net.minecraft.network.chat.Component.translatable("ability.lotmcraft.solar_aura.exclusive").withColor(0xffd04f));
                    return;
                }
            }
        }
        super.onAbilityUse(level, entity);
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        SunCombat.set(entity, state(), true);
        List<UUID> ids = new ArrayList<>();
        for (String name : auraFx()) ids.add(FxHandler.playOnBody(serverLevel, name, entity));
        fx.put(entity.getUUID(), ids);
        FxHandler.playOnBody(serverLevel, "holy_oath_start", entity);
        level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.4f, 1.1f);
        level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2f, .9f);
    }

    private void applyBuff(LivingEntity target, Buff b) {
        if (b.effect.equals(MobEffects.REGENERATION)) {
            AbilityUtil.refreshRegeneration(target, BUFF_TICKS, b.amplifier, true, false, false, tickRate);
        } else {
            target.addEffect(new MobEffectInstance(b.effect, BUFF_TICKS, b.amplifier, true, false, false));
        }
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        for (Buff b : selfBuffs()) applyBuff(entity, b);
        SunPurity.purify(entity, entity, BUFF_TICKS);
        SunPurity.grantMorale(entity, BUFF_TICKS, 1);

        double r = radius();
        float damage = fieldDamage(entity);
        for (LivingEntity e : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), r, false, true)) {
            if (AllyUtil.areAllies(entity, e)) {
                for (Buff b : allyBuffs()) applyBuff(e, b);
                SunPurity.purify(e, entity, BUFF_TICKS);
                SunPurity.grantMorale(e, BUFF_TICKS, 1);
            } else {
                SunPurity.purify(e, entity, BUFF_TICKS);
                if (SunPurity.isEvil(e) && damage > 0) {
                    e.hurt(ModDamageTypes.source(level, ModDamageTypes.PURIFICATION, entity), damage);
                }
            }
        }
        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, entity.position(), entity, this, new String[]{"purification"}, r, 20));
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        SunCombat.set(entity, state(), false);
        if (!(level instanceof ServerLevel serverLevel)) return;
        List<UUID> ids = fx.remove(entity.getUUID());
        if (ids != null) ids.forEach(id -> FxHandler.cancelOnEntity(serverLevel, id));
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity);
    }
}
