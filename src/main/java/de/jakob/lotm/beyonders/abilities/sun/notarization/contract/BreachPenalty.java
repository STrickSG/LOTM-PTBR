package de.jakob.lotm.beyonders.abilities.sun.notarization.contract;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class BreachPenalty {
    private BreachPenalty() {}

    private static void add(ServerPlayer p, Holder<MobEffect> e, int ticks, int amp) {
        if (ticks > 0) p.addEffect(new MobEffectInstance(e, ticks, Math.max(0, amp), false, true, true));
    }

    private static float strength(Contract c, int breakerSeq) {
        float f = ContractRules.scaling(c.notarySeq, breakerSeq, c.holy);
        if (c.holy && breakerSeq == 0) {
            if (c.notarySeq <= 1) return 1f;
            if (c.notarySeq == 2) return 0.66f;
            return 0.33f;
        }
        return f;
    }

    private static float sealStrength(Contract c, int breakerSeq) {
        if (c.holy && breakerSeq == 0) return c.notarySeq <= 2 ? 1f : 0.5f;
        return ContractRules.scaling(c.notarySeq, breakerSeq + 1, c.holy);
    }

    private static int sealTicks(Contract c) {
        return (c.holy ? ContractRules.HOLY_SEAL_SECONDS : ContractRules.SEAL_SECONDS) * 20;
    }

    public static void apply(ServerPlayer p, Contract c) {
        int seq = BeyonderData.getSequence(p);
        float f = strength(c, seq);
        if (f <= 0f) {
            AbilityUtil.sendActionBar(p, Component.translatable("contractnotary.msg.immune").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            return;
        }
        if (!c.penalty.kills()) {
            seal(p, c, f);
            return;
        }

        ContractFx.judgment(p, 10);
        if (f >= 1f) {
            if (c.penalty == ContractPenalty.DEATH_WITHOUT_RECOURSE) de.jakob.lotm.beyonders.abilities.sun.FinalDeath.mark(p, 20);
            AbilityUtil.sendActionBar(p, Component.translatable("contractnotary.msg.death").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().genericKill(), Float.MAX_VALUE);
            if (p.isAlive()) seal(p, c, 1f);
            return;
        }
        p.invulnerableTime = 0;
        p.hurt(p.damageSources().genericKill(), p.getMaxHealth() * f);
        AbilityUtil.sendActionBar(p, Component.translatable("contractnotary.msg.death_survived", Math.round(f * 100))
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        if (p.isAlive()) seal(p, c, sealStrength(c, seq));
    }

    private static void seal(ServerPlayer p, Contract c, float f) {
        if (f <= 0f) return;
        int ticks = Math.round(sealTicks(c) * f);
        long now = p.server.overworld().getGameTime();
        add(p, MobEffects.WEAKNESS, ticks, 1);
        add(p, MobEffects.MOVEMENT_SLOWDOWN, ticks, 1);
        add(p, MobEffects.GLOWING, ticks, 0);
        ContractSavedData.get(p.server).seal(p.getUUID(), now + ticks);
        ContractFx.judgment(p, 6);
        AbilityUtil.sendActionBar(p, Component.translatable("contractnotary.msg.judgment", ContractRules.formatDuration(ticks / 20))
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
    }

    public static void empower(ServerPlayer p, Contract c) {
        long now = p.server.overworld().getGameTime();
        int ticks = sealTicks(c);
        add(p, MobEffects.ABSORPTION, ticks, 1);
        add(p, MobEffects.REGENERATION, ticks, 1);
        add(p, MobEffects.MOVEMENT_SPEED, ticks, 1);
        add(p, MobEffects.DAMAGE_BOOST, ticks, 1);
        add(p, MobEffects.DAMAGE_RESISTANCE, ticks, 1);
        ContractSavedData.get(p.server).setEmpowered(p.getUUID(), now + ticks, 1);
        ContractFx.blessing(p);
        AbilityUtil.sendActionBar(p, Component.translatable("contractnotary.msg.blessing").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

}
