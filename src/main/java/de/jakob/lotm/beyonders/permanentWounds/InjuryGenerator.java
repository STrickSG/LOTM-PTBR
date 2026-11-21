package de.jakob.lotm.beyonders.permanentWounds;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.damage.ModDamageTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

public final class InjuryGenerator {
    public static final List<BiFunction<LivingEntity, DamageSource, Float>> RESISTANCES = new ArrayList<>();
    public static final List<SeverityModifier> ORGAN_SEVERITY_MODIFIERS = new ArrayList<>();
    private static final float CHANCE_PER_FRACTION = 0.9f;
    private static final float MAX_CHANCE = 0.95f;
    private static final float LUCK_SCALE = 3000f;
    private static final float MAX_LUCK_MULTIPLIER = 2f;
    private static final float FIRE_RESISTANCE_MULTIPLIER = 0.1f;
    private static final float ORGAN_CHANCE = 0.35f;
    private static final float CONCUSSION_CHANCE = 0.4f;
    private static final float SEVER_CHANCE = 0.3f;
    private static final float SEVER_FRACTION = 1f;

    @FunctionalInterface
    public interface SeverityModifier {
        WoundData.Severity modify(LivingEntity entity, WoundData.Organ organ, WoundData.Severity severity);
    }

    private enum Kind {SHARP, BLUNT, PROJECTILE, FALL, FIRE, FROST, EXPLOSION, NONE}

    private InjuryGenerator() {
    }

    private static Kind kindOf(LivingEntity target, DamageSource source) {
        if (source.is(DamageTypeTags.IS_FALL)) return Kind.FALL;
        if (source.is(DamageTypeTags.IS_EXPLOSION)) return Kind.EXPLOSION;
        if (source.is(DamageTypeTags.IS_FIRE) || source.is(ModDamageTypes.FIRE) || source.is(ModDamageTypes.SOUL_FIRE) || source.is(ModDamageTypes.LIGHTNING) || source.is(DamageTypeTags.IS_LIGHTNING)) return Kind.FIRE;
        if (source.is(DamageTypeTags.IS_FREEZING)) return Kind.FROST;
        if (source.is(DamageTypeTags.IS_PROJECTILE) || source.getDirectEntity() instanceof Projectile) return Kind.PROJECTILE;
        if (source.is(ModDamageTypes.IMPACT) || source.is(ModDamageTypes.PHYSICAL_BASED)) return Kind.BLUNT;
        Entity attacker = source.getEntity();
        if (attacker instanceof LivingEntity living && source.getDirectEntity() == attacker && attacker != target) {
            ItemStack weapon = living.getMainHandItem();
            return weapon.is(ItemTags.SWORDS) || weapon.is(ItemTags.AXES) ? Kind.SHARP : Kind.BLUNT;
        }
        return Kind.NONE;
    }

    public static WoundData.Severity severityFor(float fraction) {
        if (fraction < 0.2f) return WoundData.Severity.MINOR;
        if (fraction < 0.45f) return WoundData.Severity.MODERATE;
        if (fraction < 0.7f) return WoundData.Severity.SEVERE;
        if (fraction < 1f) return WoundData.Severity.DANGEROUS;
        return WoundData.Severity.CRITICAL;
    }

    public static WoundData.Severity organSeverity(LivingEntity entity, WoundData.Organ organ, WoundData.Severity hit) {
        int ordinal = Math.max(0, Math.min(WoundData.Severity.values().length - 1, organ.baseSeverity.ordinal() + hit.ordinal() - WoundData.Severity.SEVERE.ordinal()));
        WoundData.Severity severity = WoundData.Severity.values()[ordinal];
        for (SeverityModifier modifier : ORGAN_SEVERITY_MODIFIERS) severity = modifier.modify(entity, organ, severity);
        return severity;
    }

    private static float chance(LivingEntity target, DamageSource source, Kind kind, float fraction) {
        float chance = Math.min(MAX_CHANCE, fraction * CHANCE_PER_FRACTION);
        int luck = target.getData(ModAttachments.LUCK_COMPONENT).getLuck();
        chance *= Math.max(0f, Math.min(MAX_LUCK_MULTIPLIER, 1f - luck / LUCK_SCALE));
        if (kind == Kind.FIRE && target.hasEffect(MobEffects.FIRE_RESISTANCE)) chance *= FIRE_RESISTANCE_MULTIPLIER;
        for (BiFunction<LivingEntity, DamageSource, Float> resistance : RESISTANCES) chance *= resistance.apply(target, source);
        return chance;
    }

    private static <T> T pick(RandomSource random, List<T> options) {
        return options.get(random.nextInt(options.size()));
    }

    public static WoundData.Injury roll(LivingEntity target, DamageSource source, WoundData.BodyPart part, float damage) {
        Kind kind = kindOf(target, source);
        if (kind == Kind.NONE) return null;
        float fraction = damage / Math.max(1f, target.getMaxHealth() * part.share);
        RandomSource random = target.getRandom();
        if (random.nextFloat() >= chance(target, source, kind, fraction)) return null;
        WoundData.Severity severity = severityFor(fraction);
        boolean limb = !part.vital;
        if (limb && (kind == Kind.SHARP || kind == Kind.EXPLOSION) && fraction >= SEVER_FRACTION && random.nextFloat() < SEVER_CHANCE) {
            return WoundData.Injury.create(InjuryType.SEVERED.id(), part, null, WoundData.Severity.CRITICAL);
        }
        if (part == WoundData.BodyPart.HEAD && (kind == Kind.BLUNT || kind == Kind.EXPLOSION || kind == Kind.FALL) && random.nextFloat() < CONCUSSION_CHANCE) {
            return organInjury(target, InjuryType.CONCUSSION, WoundData.Organ.BRAIN, severity);
        }
        if (part == WoundData.BodyPart.TORSO && random.nextFloat() < ORGAN_CHANCE) {
            List<WoundData.Organ> organs = List.of(WoundData.Organ.HEART, WoundData.Organ.LUNGS, WoundData.Organ.LIVER, WoundData.Organ.KIDNEYS, WoundData.Organ.STOMACH);
            InjuryType organType = switch (kind) {
                case PROJECTILE, SHARP -> InjuryType.ORGAN_PUNCTURE;
                case EXPLOSION -> InjuryType.ORGAN_RUPTURE;
                case BLUNT -> InjuryType.INTERNAL_BLEEDING;
                default -> null;
            };
            if (organType != null) return organInjury(target, organType, pick(random, organs), severity);
        }
        InjuryType type = switch (kind) {
            case SHARP -> pick(random, List.of(InjuryType.CUT, InjuryType.CUT, InjuryType.LACERATION));
            case BLUNT -> fraction >= 0.5f ? pick(random, List.of(InjuryType.FRACTURE, InjuryType.BRUISE)) : InjuryType.BRUISE;
            case PROJECTILE -> InjuryType.PUNCTURE;
            case FALL -> fraction >= 0.5f ? InjuryType.FRACTURE : pick(random, List.of(InjuryType.SPRAIN, InjuryType.BRUISE));
            case FIRE -> InjuryType.BURN;
            case FROST -> InjuryType.FROSTBITE;
            case EXPLOSION -> pick(random, List.of(InjuryType.BURN, InjuryType.LACERATION, InjuryType.FRACTURE));
            default -> null;
        };
        return type == null ? null : WoundData.Injury.create(type.id(), part, null, severity);
    }

    private static WoundData.Injury organInjury(LivingEntity target, InjuryType type, WoundData.Organ organ, WoundData.Severity hit) {
        return WoundData.Injury.create(type.id(), organ.part, organ, organSeverity(target, organ, hit));
    }
}
