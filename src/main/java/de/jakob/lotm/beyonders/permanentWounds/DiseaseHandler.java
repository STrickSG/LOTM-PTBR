package de.jakob.lotm.beyonders.permanentWounds;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class DiseaseHandler {
    public static final List<ToDoubleFunction<LivingEntity>> RESISTANCES = new ArrayList<>();
    private static final int EFFECT_INTERVAL = 40;
    private static final int EFFECT_DURATION = 60;
    private static final float CONTACT_MELEE_MULTIPLIER = 3f;
    private static final double CONTACT_RANGE = 0.2;
    private static final float ENVIRONMENT_CHANCE = 0.01f;
    private static final float DEMONESS_CHANCE = 0.1f;

    private DiseaseHandler() {
    }

    public static float plagueAuthority(LivingEntity entity) {
        if (!"demoness".equals(BeyonderData.getPathway(entity))) return 0f;
        int sequence = BeyonderData.getSequence(entity);
        if (sequence == 5) return 0.1f;
        if (sequence > 4) return 0f;
        return Math.min(1f, (5 - sequence) * 0.2f);
    }

    private static float resistance(LivingEntity entity) {
        float chance = 1f - plagueAuthority(entity);
        for (ToDoubleFunction<LivingEntity> source : RESISTANCES) chance *= (float) source.applyAsDouble(entity);
        return Math.max(0f, chance);
    }

    public static boolean infect(LivingEntity entity, DiseaseType type, WoundData.Severity severity, float chance) {
        if (!(entity instanceof ServerPlayer player) || player.isCreative() || player.isSpectator() || !Wounds.enabled(player.level())) return false;
        if (Wounds.get(player).diseases().stream().anyMatch(disease -> disease.type().equals(type.id()))) return false;
        if (player.getRandom().nextFloat() >= chance * resistance(player)) return false;
        int incubation = Math.round(type.incubation * (1f + plagueAuthority(player) * 2f));
        Wounds.update(player, data -> data.diseases().add(new WoundData.Disease(type.id(), incubation, severity)));
        return true;
    }

    private static WoundData.Severity lower(WoundData.Severity severity) {
        return WoundData.Severity.values()[Math.max(0, severity.ordinal() - 1)];
    }

    public static void onInjuries(ServerPlayer player, List<WoundData.Injury> injuries) {
        for (WoundData.Injury injury : injuries) {
            InjuryType type = injury.kind();
            if (type == null) continue;
            float scale = (injury.severity().ordinal() + 1) * 0.05f;
            switch (type) {
                case CUT, LACERATION -> infect(player, DiseaseType.INFECTION, lower(injury.severity()), scale);
                case PUNCTURE -> {
                    infect(player, DiseaseType.INFECTION, lower(injury.severity()), scale);
                    infect(player, DiseaseType.TETANUS, WoundData.Severity.MODERATE, scale * 0.5f);
                }
                case BURN -> infect(player, DiseaseType.INFECTION, lower(injury.severity()), scale * 0.8f);
                case FROSTBITE -> infect(player, DiseaseType.PNEUMONIA, WoundData.Severity.MODERATE, scale);
                case ORGAN_PUNCTURE, ORGAN_RUPTURE -> infect(player, DiseaseType.INFECTION, injury.severity(), scale);
                default -> {
                }
            }
        }
    }

    private static void transmit(ServerPlayer from, ServerPlayer to, float multiplier) {
        for (WoundData.Disease disease : Wounds.get(from).diseases()) {
            DiseaseType type = DiseaseType.byId(disease.type());
            if (type == null || type.contagion <= 0f || !disease.active()) continue;
            infect(to, type, disease.severity(), type.contagion * multiplier);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0 || !Wounds.enabled(player.level())) return;
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.IS_FREEZING)) infect(player, DiseaseType.COMMON_COLD, WoundData.Severity.MINOR, ENVIRONMENT_CHANCE);
        if (source.is(ModDamageTypes.PLAGUE) && source.getEntity() instanceof LivingEntity attacker && "demoness".equals(BeyonderData.getPathway(attacker))) {
            int sequence = BeyonderData.getSequence(attacker);
            RandomSource random = player.getRandom();
            WoundData.Severity severity = sequence <= 4 ? WoundData.Severity.DANGEROUS : WoundData.Severity.SEVERE;
            if (sequence <= 4) infect(player, DiseaseType.BLACK_PLAGUE, severity, DEMONESS_CHANCE);
            infect(player, random.nextBoolean() ? DiseaseType.FEVER : DiseaseType.DYSENTERY, severity, DEMONESS_CHANCE);
        }
        if (source.getEntity() instanceof ServerPlayer attacker && source.getDirectEntity() == attacker && attacker != player) {
            transmit(attacker, player, CONTACT_MELEE_MULTIPLIER);
            transmit(player, attacker, CONTACT_MELEE_MULTIPLIER);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0 || !Wounds.enabled(player.level())) return;
        WoundData data = Wounds.get(player);
        if (data.diseases().isEmpty()) return;
        Wounds.update(player, wounds -> {
            List<WoundData.Disease> progressed = new ArrayList<>();
            for (WoundData.Disease disease : wounds.diseases()) {
                DiseaseType type = DiseaseType.byId(disease.type());
                int incubation = disease.incubation() - 1;
                WoundData.Severity severity = disease.severity();
                int elapsed = -incubation;
                if (type != null && elapsed > 0) {
                    if (type.recovery > 0 && elapsed >= type.recovery) continue;
                    if (type.worsening > 0 && elapsed % type.worsening == 0 && severity != WoundData.Severity.CRITICAL) severity = WoundData.Severity.values()[severity.ordinal() + 1];
                }
                progressed.add(new WoundData.Disease(disease.type(), incubation, severity));
            }
            wounds.diseases().clear();
            wounds.diseases().addAll(progressed);
        });
        if (player.tickCount % EFFECT_INTERVAL != 0) return;
        Map<Holder<MobEffect>, Integer> effects = new HashMap<>();
        float damage = 0f;
        for (WoundData.Disease disease : Wounds.get(player).diseases()) {
            DiseaseType type = DiseaseType.byId(disease.type());
            if (type == null || !disease.active()) continue;
            int level = disease.severity().ordinal() / 2;
            for (Holder<MobEffect> effect : type.effects) effects.merge(effect, level, Math::max);
            if (disease.severity().ordinal() >= WoundData.Severity.SEVERE.ordinal()) damage += type.damage;
        }
        for (Map.Entry<Holder<MobEffect>, Integer> entry : effects.entrySet()) {
            player.addEffect(new MobEffectInstance(entry.getKey(), EFFECT_DURATION, entry.getValue(), true, false, true));
        }
        if (damage > 0f) player.hurt(player.damageSources().magic(), damage);
        for (ServerPlayer other : player.serverLevel().getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(CONTACT_RANGE), other -> other != player)) {
            transmit(player, other, 1f);
        }
    }
}
