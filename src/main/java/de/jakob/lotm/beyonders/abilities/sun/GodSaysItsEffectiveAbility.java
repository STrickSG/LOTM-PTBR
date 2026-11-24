package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.sun.notarization.decree.Decrees;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.*;

public class GodSaysItsEffectiveAbility extends SelectableAbility {

    private static final int GENERAL = 0, LIGHT = 1, PURIFICATION = 2, FLIGHT = 3, HEALING = 4;
    private static final int DEMIGOD = 4;
    private static final int COOLDOWN_SECONDS = 20;
    private static final double RANGE = 20;

    public GodSaysItsEffectiveAbility(String id) {
        super(id, COOLDOWN_SECONDS);
        hasOptimalDistance = false;
        canAlwaysBeUsed = true;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(3000f, 1100f, 670f, 420f, 410f, 270f, 240f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 25;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.god_says_effective.general", "ability.lotmcraft.god_says_effective.light",
                "ability.lotmcraft.god_says_effective.purification", "ability.lotmcraft.god_says_effective.flight",
                "ability.lotmcraft.god_says_effective.healing"};
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        String[] all = getAllAbilityNames();
        return sequence <= DEMIGOD ? all : new String[]{all[GENERAL]};
    }

    @Override
    public boolean canUse(LivingEntity entity, boolean hasToHaveAbility, boolean doesConsumeSpirituality, boolean isCopied) {
        return !Decrees.isSilenced(entity) && super.canUse(entity, hasToHaveAbility, doesConsumeSpirituality, isCopied);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        boolean demigod = seq <= DEMIGOD;
        level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1, 1.2f);
        level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5f, 1.4f);
        FxHandler.play(serverLevel, "notary_proclaim", entity.position().add(0, .05, 0), 1);

        if (!demigod) {
            LivingEntity aimed = AbilityUtil.getTargetEntity(entity, (int) RANGE, 2, true, true);
            LivingEntity target = aimed != null && Decrees.isAlly(entity, aimed) ? aimed : entity;
            Decrees.empower(target, seq, false, Decrees.WINDOW_TICKS);
            bless(serverLevel, target, Decrees.WINDOW_TICKS);
            return;
        }

        FxHandler.play(serverLevel, "notary_decree_cone", entity.getEyePosition().subtract(0, .3, 0), 1, FxHandler.facing(entity, 0));
        int buffTicks = COOLDOWN_SECONDS * 20;
        List<LivingEntity> blessed = new ArrayList<>();
        blessed.add(entity);
        for (LivingEntity e : Decrees.cone(entity, RANGE)) {
            if (Decrees.isAlly(entity, e) && Decrees.inReach(seq, BeyonderData.getSequence(e), true)) blessed.add(e);
        }
        for (LivingEntity e : blessed) {
            switch (selected) {
                case LIGHT -> {
                    SunCombat.addOutgoing(e, "god_says_light", buffTicks, 2f, (a, v, s) -> s.is(ModDamageTypes.LIGHT));
                    SunCombat.addIncoming(e, "god_says_light", buffTicks, 0.7f,
                            (a, v, s) -> a != null && BeyonderData.isBeyonder(a) && "darkness".equals(BeyonderData.getPathway(a)));
                }
                case PURIFICATION -> SunCombat.addOutgoing(e, "god_says_purification", buffTicks, 2f,
                        (a, v, s) -> s.is(ModDamageTypes.PURIFICATION) && SunPurity.isEvil(v));
                case FLIGHT -> boostFlight(serverLevel, e, 20 * 20);
                case HEALING -> Decrees.doubleHealing(e, 10 * 20);
                default -> Decrees.empower(e, seq, true, buffTicks);
            }
            bless(serverLevel, e, selected == HEALING ? 10 * 20 : selected == FLIGHT ? 20 * 20 : buffTicks);
        }
    }

    private static void bless(ServerLevel level, LivingEntity target, int ticks) {
        UUID fx = FxHandler.playOnBody(level, "notary_blessing", target);
        ServerScheduler.scheduleDelayed(ticks, () -> FxHandler.cancelOnEntity(level, fx), level);
    }

    private static void boostFlight(ServerLevel level, LivingEntity e, int ticks) {
        if (!(e instanceof ServerPlayer player)) return;
        var abilities = player.getAbilities();
        float base = abilities.getFlyingSpeed();
        abilities.setFlyingSpeed(base * 2f);
        player.onUpdateAbilities();
        ServerScheduler.scheduleDelayed(ticks, () -> {
            player.getAbilities().setFlyingSpeed(base);
            player.onUpdateAbilities();
        }, level);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return NPCAI.hasTarget(entity) && NPCAI.worthy(entity) && !Decrees.isEmpowered(entity) ? GENERAL : -1;
    }
}
