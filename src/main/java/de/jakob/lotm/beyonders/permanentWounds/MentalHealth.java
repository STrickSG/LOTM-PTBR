package de.jakob.lotm.beyonders.permanentWounds;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.MentalEnhancementsTyrantAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;


@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class MentalHealth {
    private static final float DETERIORATION_THRESHOLD = 0.2f;
    private static final float BASE_DETERIORATION = 0.0005f;
    private static final float LOW_SANITY_DETERIORATION = 0.005f;
    private static final float RECOVERY_FACTOR = 0.1f;
    private static final float CRITICAL = 0.25f;
    private static final float INJURY_DRAIN = 0.0001f;
    private static final float INJURY_DRAIN_FLOOR = 0.3f;
    private static final float ILLNESS_CHANCE = 0.4f;
    private static final float INJURY_RECOVERY_THRESHOLD = 0.6f;
    private static final float INJURY_RECOVERY_CHANCE = 0.1f;
    private static final float MIND_LEAK_START_SANITY = 0.7f;// leak begins here
    private static final float MIND_LEAK_AT_START = 0.2f;// 20% at 70% sanity
    private static final float MIND_LEAK_MID_SANITY = 0.35f;
    private static final float MIND_LEAK_AT_MID = 0.5f;// 50% at 35% sanity
    private static final float MIND_LEAK_AT_ZERO = 1.0f;
    private static final float MENTAL_DAMAGE_PER_HP = 0.01f;

    private static boolean isMindDamage(DamageSource source) {
        return source.is(ModDamageTypes.MIND);
    }
    private MentalHealth() {
    }

    public static float capReduction(LivingEntity entity) {
        if (!entity.level().isClientSide() && !Wounds.enabled(entity.level())) return 0f;
        float mental = Wounds.get(entity).mentalHealth();
        if (mental < 0.1f) return 0.3f;
        if (mental < CRITICAL) return 0.15f;
        if (mental < 0.5f) return 0.05f;
        return 0f;
    }

    public static void onSanityChange(LivingEntity entity, float before, float amount, boolean restoresMind) {
        if (!(entity instanceof ServerPlayer player) || !Wounds.enabled(player.level()) || player.isCreative() || player.isSpectator()) return;
        if (amount < 0f) {
            float overflow = -(before + amount);
            if (overflow > 0f) damage(player, overflow);
        }
        else if (amount > 0f && restoresMind) {
            Wounds.update(player, data -> data.setMentalHealth(data.mentalHealth() + amount * RECOVERY_FACTOR));
        }
    }

    public static void damage(LivingEntity entity, float amount) {
        if (amount <= 0f) return;
        Wounds.update(entity, data -> data.setMentalHealth(data.mentalHealth() - amount));
        if (Wounds.get(entity).mentalHealth() <= 0f && entity.getServer() != null) {
            entity.getServer().execute(() -> {
                if (entity.isAlive()) entity.hurt(ModDamageTypes.source(entity.level(), ModDamageTypes.LOOSING_CONTROL), Float.MAX_VALUE);
            });
        }
    }

    private static WoundData.Severity illnessSeverity(float mental, RandomSource random) {
        if (mental < 0.1f) return random.nextBoolean() ? WoundData.Severity.DANGEROUS : WoundData.Severity.SEVERE;
        return random.nextBoolean() ? WoundData.Severity.SEVERE : WoundData.Severity.MODERATE;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        if (!Wounds.enabled(player.level()) || player.isCreative() || player.isSpectator()) return;
        float sanity = player.getData(ModAttachments.SANITY_COMPONENT).getSanity();
        WoundData data = Wounds.get(player);
        float loss = 0f;
        if (sanity <= DETERIORATION_THRESHOLD) loss += BASE_DETERIORATION + (DETERIORATION_THRESHOLD - sanity) * LOW_SANITY_DETERIORATION;
        float injuryLoss = 0f;
        for (WoundData.MentalInjury injury : data.mentalInjuries()) injuryLoss += INJURY_DRAIN * (injury.severity().ordinal() + 1);
        loss += Math.min(injuryLoss, Math.max(0f, data.mentalHealth() - INJURY_DRAIN_FLOOR));
        damage(player, loss);
        if (player.tickCount % 1200 == 0) rollIllness(player, Wounds.get(player));
    }
    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || !Wounds.enabled(entity.level())) return;
        if (entity instanceof Player p && (p.isCreative() || p.isSpectator())) return;

        DamageSource source = event.getSource();
        if (!source.is(ModDamageTypes.MIND)) return;

        float sanity = entity.getData(ModAttachments.SANITY_COMPONENT).getSanity();
        float passThrough = mindPassThrough(sanity);
        if (passThrough <= 0f) return;

        damage(entity, event.getNewDamage() * passThrough * MENTAL_DAMAGE_PER_HP);
    }
    private static float mindPassThrough(float sanity) {
        if (sanity > MIND_LEAK_START_SANITY) return 0f;
        if (sanity > MIND_LEAK_MID_SANITY) {
            float t = (MIND_LEAK_START_SANITY - sanity) / (MIND_LEAK_START_SANITY - MIND_LEAK_MID_SANITY);
            return MIND_LEAK_AT_START + (MIND_LEAK_AT_MID - MIND_LEAK_AT_START) * t;
        }
        float t = (MIND_LEAK_MID_SANITY - Math.max(sanity, 0f)) / MIND_LEAK_MID_SANITY;
        return MIND_LEAK_AT_MID + (MIND_LEAK_AT_ZERO - MIND_LEAK_AT_MID) * t;
    }

    private static void rollIllness(ServerPlayer player, WoundData data) {
        RandomSource random = player.getRandom();
        float mental = data.mentalHealth();
        if (mental < CRITICAL) {
            if (random.nextFloat() >= (CRITICAL - mental) * ILLNESS_CHANCE) return;
            MentalInjuryType[] types = MentalInjuryType.values();
            MentalInjuryType type = types[random.nextInt(types.length)];
            if (type == MentalInjuryType.DEMENTIA && MentalEnhancementsTyrantAbility.resistsDementia(player)) return;
            WoundData.Severity severity = illnessSeverity(mental, random);
            Wounds.update(player, wounds -> {
                wounds.mentalInjuries().removeIf(injury -> injury.type().equals(type.id()) && injury.severity().ordinal() <= severity.ordinal());
                if (wounds.mentalInjuries().stream().noneMatch(injury -> injury.type().equals(type.id()))) wounds.mentalInjuries().add(new WoundData.MentalInjury(type.id(), severity));
            });
            return;
        }
        if (mental < INJURY_RECOVERY_THRESHOLD || data.mentalInjuries().isEmpty() || random.nextFloat() >= INJURY_RECOVERY_CHANCE) return;
        Wounds.update(player, wounds -> {
            int index = random.nextInt(wounds.mentalInjuries().size());
            WoundData.MentalInjury injury = wounds.mentalInjuries().get(index);
            if (injury.severity() == WoundData.Severity.MINOR) wounds.mentalInjuries().remove(index);
            else wounds.mentalInjuries().set(index, new WoundData.MentalInjury(injury.type(), WoundData.Severity.values()[injury.severity().ordinal() - 1]));
        });
    }
}
