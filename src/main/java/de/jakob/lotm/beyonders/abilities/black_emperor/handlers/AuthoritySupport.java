package de.jakob.lotm.beyonders.abilities.black_emperor.handlers;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.black_emperor.BlackEmperorEloquenceAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


public final class AuthoritySupport {

    public static final int AUTHORITY_COLOR = 0xFF3D2A9C;

    private static final ResourceLocation AUTHORITY_DEFINED_HEALTH_ID =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "authority_defined_health");

    private static final float LAW_DAMAGE = 6.0f;
    private static final Set<Integer> BREAKING = new HashSet<>();

    private AuthoritySupport() {
    }

    public static boolean breaking(LivingEntity entity) {
        return entity != null && BREAKING.contains(entity.getId());
    }

    public static void brokenLaw(@Nullable LivingEntity breaker, @Nullable LivingEntity writer) {
        if (breaker == null || breaker.level().isClientSide()) return;
        if (!(breaker.level() instanceof ServerLevel level)) return;
        if (!BREAKING.add(breaker.getId())) return;

        try {
            DamageSource source = writer instanceof ServerPlayer writerPlayer && writerPlayer.level() == level
                    ? level.damageSources().indirectMagic(breaker, writerPlayer)
                    : breaker.damageSources().magic();
            if (writer != null && BeyonderData.isBeyonder(breaker) && BeyonderData.isBeyonder(writer)
                    && BeyonderData.getSequence(breaker) < BeyonderData.getSequence(writer)) return;

            breaker.hurt(source, LAW_DAMAGE);
            negationBurst(breaker);
            if (breaker instanceof ServerPlayer player) {
                bar(player, "lotm.black_emperor.authority_support.law_turns_on_breaker");
            }
        } finally {
            BREAKING.remove(breaker.getId());
        }
    }

    public static void bar(LivingEntity entity, String text, Object... args) {
        AbilityUtil.sendActionBar(entity, message(text, args).withColor(AUTHORITY_COLOR));
    }

    public static void bar(LivingEntity entity, MutableComponent text) {
        AbilityUtil.sendActionBar(entity, text.withColor(AUTHORITY_COLOR));
    }

    public static MutableComponent message(String text, Object... args) {
        return text.startsWith("lotm.") ? Component.translatable(text, args) : Component.literal(text);
    }

    public static void sendAuthorityMessage(ServerPlayer sender, ServerPlayer recipient, String text) {
        CommandSourceStack senderSource = sender.createCommandSourceStack();
        ChatType.Bound boundChat = ChatType.bind(ChatType.CHAT, senderSource);
        Component formatted = boundChat.decorate(message(text).withColor(AUTHORITY_COLOR));
        recipient.sendSystemMessage(formatted);
    }

    public static boolean atCrown(LivingEntity entity) {
        return entity != null
                && BeyonderData.isBeyonder(entity)
                && "black_emperor".equals(BeyonderData.getPathway(entity, true))
                && BeyonderData.getSequence(entity, false, true) <= 0;
    }

    public static int reach(LivingEntity entity, int base) {
        return atCrown(entity) ? Math.max(base, 40) : base;
    }

    public static double reach(LivingEntity entity, double base) {
        return atCrown(entity) ? Math.max(base, 40.0) : base;
    }

    public static int targets(LivingEntity entity, int base) {
        return atCrown(entity) ? Math.max(base, 3) : base;
    }

    
    public static boolean resists(LivingEntity player, LivingEntity target) {
        if (target == player) return false;
        if (!BeyonderData.isBeyonder(target)) return false;

        int playerSeq = BeyonderData.getSequence(player);
        int targetSeq = BeyonderData.getSequence(target);
        if (targetSeq < playerSeq) return true;

        return !(target.level().random.nextDouble() < BlackEmperorEloquenceAbility.calculateMultiplier(playerSeq, targetSeq));
    }

    public static boolean peerResists(LivingEntity player, LivingEntity target) {
        if (target == player) return false;
        if (!BeyonderData.isBeyonder(target)) return false;

        int playerSeq = BeyonderData.getSequence(player);
        int targetSeq = BeyonderData.getSequence(target);
        boolean sameSequence = playerSeq == targetSeq;
        boolean sameRank = definitionRank(playerSeq) == definitionRank(targetSeq) && definitionRank(playerSeq) <= 1;
        if (!sameSequence && !sameRank) return false;

        double chance = BlackEmperorEloquenceAbility.calculateMultiplier(playerSeq, targetSeq) * (sameSequence ? 0.2 : 0.5);
        return !(target.level().random.nextDouble() < chance);
    }

    private static int definitionRank(int sequence) {
        if (sequence <= 0) return 0;
        if (sequence <= 2) return 1;
        if (sequence <= 4) return 2;
        return 3;
    }

    public static List<LivingEntity> enemiesNear(LivingEntity player, ServerLevel level, Vec3 center, double radius) {
        return AbilityUtil.getNearbyEntities(player, level, center, radius, false, false);
    }

    public static List<MobEffectInstance> effectsOf(LivingEntity target, MobEffectCategory category) {
        List<MobEffectInstance> found = new ArrayList<>();
        for (MobEffectInstance instance : target.getActiveEffects()) {
            if (instance.getEffect().value().getCategory() == category) {
                found.add(instance);
            }
        }
        return found;
    }

    public static void defineMaxHealth(LivingEntity target, double fraction, int ticks) {
        if (!(target.level() instanceof ServerLevel level)) return;

        AttributeInstance attribute = target.getAttribute(Attributes.MAX_HEALTH);
        if (attribute == null) return;

        attribute.removeModifier(AUTHORITY_DEFINED_HEALTH_ID);
        if (fraction != 0.0) {
            attribute.addTransientModifier(new AttributeModifier(
                    AUTHORITY_DEFINED_HEALTH_ID, fraction, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        clampHealth(target);

        ServerScheduler.scheduleDelayed(ticks, () -> {
            AttributeInstance current = target.getAttribute(Attributes.MAX_HEALTH);
            if (current != null) current.removeModifier(AUTHORITY_DEFINED_HEALTH_ID);
            clampHealth(target);
        }, level);
    }

    private static void clampHealth(LivingEntity target) {
        target.setHealth(Mth.clamp(target.getHealth(), 1.0f, target.getMaxHealth()));
    }

    public static void defined(LivingEntity author, LivingEntity target) {
        if (!(target.level() instanceof ServerLevel level)) return;
        FxHandler.playAtFeet(level, author == target ? "definition_self" : "definition_mark", target);
    }

    // Quick burst used when an authority negates something.
    public static void negationBurst(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        FxHandler.playOnBody(level, "emperor_negation", entity);
    }

    // Distorts a projectile's heading, keeping its speed.
    public static void bendProjectile(net.minecraft.world.entity.projectile.Projectile projectile, Vec3 awayFrom) {
        Vec3 motion = projectile.getDeltaMovement();
        double speed = motion.length();
        if (speed < 0.01) return;

        Vec3 away = projectile.position().subtract(awayFrom);
        if (away.lengthSqr() < 0.01) {
            away = new Vec3(projectile.getRandom().nextGaussian(), projectile.getRandom().nextGaussian(),
                    projectile.getRandom().nextGaussian());
        }

        Vec3 bent = away.normalize().scale(0.75).add(motion.normalize().scale(0.25));
        Vec3 direction = bent.lengthSqr() < 1.0E-4 ? away.normalize() : bent.normalize();

        projectile.setDeltaMovement(direction.scale(speed));
        projectile.hurtMarked = true;
    }
}
