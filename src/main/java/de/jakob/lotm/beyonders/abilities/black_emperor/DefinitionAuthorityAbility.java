package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthorityHandler;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.error.handler.ErrorUtil;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class DefinitionAuthorityAbility extends SelectableAbility {

    private static final long REAL_DURATION = 20L * 15L;
    private static final String PROJECTION_OWNER_TAG = "DevilProjectionOwner";
    private static final int PRUNE_INTERVAL = 40;

    private record Link(UUID substitute, UUID realBody, UUID owner, long until) {}

    private static final List<Link> LINKS = new ArrayList<>();
    private static final Set<UUID> APPLYING = new HashSet<>();
    /** Incoming damage of every substitute before any reduction, so the mirror carries the raw hit. */
    private static final Map<UUID, Float> RAW_DAMAGE = new HashMap<>();

    public DefinitionAuthorityAbility(String id) {
        super(id, 40f);

        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        cannotBeStolen = true;
        canBeShared = false;
        canBeUsedByNPC = false;

        hasDynamicCooldown = true;
        hasDynamicSpirituality = true;
        dynamicCooldown = new LinkedList<>(List.of(10, 13));
        dynamicSpirituality = new LinkedList<>(List.of(14000f, 7000f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("black_emperor", 1);
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.definition_authority.frailty",
                "ability.lotmcraft.definition_authority.nothingness",
                "ability.lotmcraft.definition_authority.mortality",
                "ability.lotmcraft.definition_authority.real",
                "ability.lotmcraft.definition_authority.sovereignty"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;

        switch (selectedAbility) {
            case 0 -> frailty(serverLevel, player);
            case 1 -> nothingness(serverLevel, player);
            case 2 -> mortality(serverLevel, player);
            case 3 -> defineAsReal(serverLevel, player);
            case 4 -> sovereignty(serverLevel, player);
        }
    }

    private void frailty(ServerLevel level, ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, 30, 3f);
        if (target == null) {
            noTarget(player);
            return;
        }
        if (AuthoritySupport.resists(player, target)) {
            resist(player);
            return;
        }

        int stripped = AuthoritySupport.stripBeneficial(target);
        AuthoritySupport.warpHealth(target, 0.30, 20 * 12);

        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 12, 2, false, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 12, 1, false, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 20 * 12, 2, false, true, true));

        AuthoritySupport.ring(level, target.position(), 3f, 22);
        AuthoritySupport.sphere(level, target.position().add(0, target.getBbHeight() * 0.5, 0), 1.5,
                ModParticles.DARKER_FLAME.get(), 30);
        level.sendParticles(ParticleTypes.SQUID_INK, target.getX(), target.getY() + 1, target.getZ(),
                22, 0.5, 0.7, 0.5, 0.03);
        level.playSound(null, target.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.2f, 0.5f);

        if (target instanceof ServerPlayer targetPlayer) {
            AuthoritySupport.bar(targetPlayer, Component.translatableWithFallback("lotmcraft.msg.definition_authority_ability.you_have_been_defined_as_frail", "You have been defined as frail. Your body obeys."));
        }
        AuthoritySupport.bar(player, (stripped > 0 ? Component.translatableWithFallback("lotmcraft.msg.definition_authority_ability.defined_as_frail_s_blessing_s", "Defined as frail. %s blessing(s) would not agree with the definition.", String.valueOf(stripped)) : Component.translatableWithFallback("lotmcraft.msg.definition_authority_ability.defined_as_frail", "Defined as frail.")));
    }

    private void nothingness(ServerLevel level, ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, 30, 3f);
        if (target == null) {
            noTarget(player);
            return;
        }
        if (AuthoritySupport.resists(player, target)) {
            resist(player);
            return;
        }

        AuthorityHandler.nullifyAttacks(target, 20 * 10);
        AuthoritySupport.stripBeneficial(target);
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 6, 1, false, true, true));

        AuthoritySupport.ring(level, target.position(), 3.5f, 24);
        AuthoritySupport.pillar(level, target.position(), 4.0, 26);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, target.getX(), target.getY() + 1, target.getZ(),
                34, 0.7, 1.0, 0.7, 0.09);
        level.playSound(null, target.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 1.2f, 0.5f);

        if (target instanceof ServerPlayer targetPlayer) {
            AuthoritySupport.bar(targetPlayer, Component.translatableWithFallback("lotmcraft.msg.definition_authority_ability.your_violence_has_been_defined_as", "Your violence has been defined as nothing. It lands as nothing."));
        }
        AuthoritySupport.bar(player, Component.translatableWithFallback("lotmcraft.msg.definition_authority_ability.their_violence_is_defined_as_nothing", "Their violence is defined as nothing for ten seconds."));
    }

    private void mortality(ServerLevel level, ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, 34, 3f);
        if (target == null) {
            noTarget(player);
            return;
        }
        if (AuthoritySupport.resists(player, target)) {
            resist(player);
            return;
        }

        int gap = BeyonderData.getSequence(target) - BeyonderData.getSequence(player);
        float damage = target.getMaxHealth() * (gap >= 2 ? 0.78f : 0.42f) + 12f;

        AuthoritySupport.stripBeneficial(target);
        target.hurt(player.damageSources().mobAttack(player), damage);
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 20 * 8, 2, false, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 10, 2, false, true, true));

        EffectManager.playEffect(EffectIds.SPACE_FRAGMENTATION, target.getX(), target.getY() + 1, target.getZ(),
                level, EffectParams.ofDuration(50));
        AuthoritySupport.sphere(level, target.position().add(0, 1, 0), 2.2, ModParticles.BLACK_FLAME.get(), 44);
        level.sendParticles(ParticleTypes.SOUL, target.getX(), target.getY() + 1, target.getZ(),
                26, 0.5, 0.9, 0.5, 0.04);
        level.playSound(null, target.blockPosition(), SoundEvents.WITHER_DEATH, SoundSource.PLAYERS, 0.8f, 0.6f);

        if (target instanceof ServerPlayer targetPlayer) {
            AuthoritySupport.bar(targetPlayer, Component.translatableWithFallback("lotmcraft.msg.definition_authority_ability.you_have_been_defined_as_mortal", "You have been defined as mortal. The definition is being enforced."));
        }
    }

    private void defineAsReal(ServerLevel level, ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, 30, 3f);
        if (target == null) {
            noTarget(player);
            return;
        }

        LivingEntity realBody = realBodyOf(level, target);
        if (realBody == null || realBody == target || realBody.getUUID().equals(player.getUUID())) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.definition_authority_ability.that_shape_is_already_a_true", "That shape is already a true body of its own.").withColor(0xFF5555));
            AbilityUtil.refund(player, this);
            return;
        }
        if (AuthoritySupport.resists(player, realBody)) {
            resist(player);
            return;
        }

        defineReal(player, target, realBody);

        Vec3 shape = target.position().add(0, target.getBbHeight() * 0.5, 0);
        AuthoritySupport.ring(level, target.position(), 2.5f, 20);
        AuthoritySupport.sphere(level, shape, 1.4, ModParticles.PURPLE_FLAME.get(), 26);
        level.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1, target.getZ(),
                18, 0.4, 0.7, 0.4, 0.02);
        level.playSound(null, target.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.1f, 0.6f);

        if (target instanceof ServerPlayer shapePlayer) {
            AuthoritySupport.bar(shapePlayer,
                    Component.translatableWithFallback("lotmcraft.msg.definition_authority_ability.you_have_been_defined_as_real", "You have been defined as real. Attacks will apply to your real body."));
        }
        if (realBody instanceof ServerPlayer bodyPlayer) {
            AuthoritySupport.bar(bodyPlayer,
                    Component.translatableWithFallback("lotmcraft.msg.definition_authority_ability.you_have_been_defined_as_real", "You have been defined as real. Attacks will apply to your real body."));
        }
        AuthoritySupport.bar(player, Component.translatableWithFallback("lotmcraft.msg.definition_authority_ability.defined_as_real_for_fifteen_seconds", "Defined as real. For fifteen seconds, every attack that shape takes lands on %s as well.", realBody.getName().getString()));
    }

    private void sovereignty(ServerLevel level, ServerPlayer player) {
        AuthoritySupport.stripHarmful(player);

        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 15, 4, false, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 20 * 15, 3, false, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 15, 2, false, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 15, 3, false, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 15, 1, false, true, true));

        EffectManager.playEffect(EffectIds.ROTATING_RINGS, player.getX(), player.getY() + 1, player.getZ(),
                level, EffectParams.ofDuration(20 * 15));
        AuthoritySupport.ring(level, player.position(), 6f, 30);
        level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.2, player.getZ(),
                60, 1.2, 1.6, 1.2, 0.35);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.4f, 0.7f);

        for (LivingEntity target : AuthoritySupport.enemiesNear(player, level, player.position(), 14)) {
            if (!target.isAlive()) continue;
            if (AuthoritySupport.resists(player, target)) continue;

            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 6, 3, false, true, true));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 6, 2, false, true, true));
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 5, 0, false, true, true));

            Vec3 away = target.position().subtract(player.position());
            if (away.lengthSqr() > 0.01) {
                away = away.normalize();
                target.push(away.x * 1.2, 0.4, away.z * 1.2);
                target.hurtMarked = true;
            }
        }

        AuthoritySupport.bar(player, Component.translatableWithFallback("lotmcraft.msg.definition_authority_ability.you_have_defined_yourself_as_the", "You have defined yourself as the sovereign of this ground."));
    }

    private void noTarget(ServerPlayer player) {
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.definition_authority_ability.no_one_in_range_to_be", "No one in range to be defined.").withColor(0xFF5555));
        AbilityUtil.refund(player, this);
    }

    private void resist(ServerPlayer player) {
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.definition_authority_ability.their_definition_was_written_before_yours", "Their definition was written before yours.").withColor(0xFF5555));
        AbilityUtil.refund(player, this, true, false);
    }

    private static LivingEntity realBodyOf(ServerLevel level, LivingEntity substitute) {
        LivingEntity body = ErrorUtil.getMainBody(level, substitute);
        if (body != null) return body;

        if (substitute.getPersistentData().hasUUID(PROJECTION_OWNER_TAG)) {
            UUID owner = substitute.getPersistentData().getUUID(PROJECTION_OWNER_TAG);
            return findBody(level, owner);
        }

        return null;
    }

    private static void defineReal(ServerPlayer player, LivingEntity substitute, LivingEntity realBody) {
        long now = substitute.level().getGameTime();
        LINKS.removeIf(link -> link.substitute().equals(substitute.getUUID()));
        RAW_DAMAGE.remove(substitute.getUUID());
        LINKS.add(new Link(substitute.getUUID(), realBody.getUUID(), player.getUUID(), now + REAL_DURATION));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    private static void captureRawDamage(LivingIncomingDamageEvent event) {
        LivingEntity substitute = event.getEntity();
        if (!(substitute.level() instanceof ServerLevel level)) return;
        if (linkOf(substitute.getUUID()) == null) return;

        float amount = event.getAmount();
        if (amount <= 0) return;

        RAW_DAMAGE.put(substitute.getUUID(), amount);
    }

    @SubscribeEvent
    private static void onRealDamage(LivingDamageEvent.Post event) {
        LivingEntity substitute = event.getEntity();
        if (!(substitute.level() instanceof ServerLevel level)) return;

        Link link = linkOf(substitute.getUUID());
        if (link == null) return;

        long now = level.getGameTime();
        if (now >= link.until()) {
            LINKS.remove(link);
            return;
        }

        Float raw = RAW_DAMAGE.remove(substitute.getUUID());
        float amount = raw != null ? raw : event.getNewDamage();
        if (amount <= 0) return;

        LivingEntity realBody = findBody(level, link.realBody());
        if (realBody == null || realBody == substitute || !realBody.isAlive()) return;
        if (!APPLYING.add(realBody.getUUID())) return;

        try {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(link.owner());
            var source = player != null
                    ? player.damageSources().indirectMagic(substitute, player)
                    : level.damageSources().magic();

            realBody.invulnerableTime = 0;
            realBody.hurt(source, amount);
        } finally {
            APPLYING.remove(realBody.getUUID());
        }

        drawLink(level, substitute, realBody);

    }

    @SubscribeEvent
    private static void onRealTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % PRUNE_INTERVAL != 0) return;
        if (LINKS.isEmpty()) return;

        long now = event.getServer().overworld().getGameTime();
        LINKS.removeIf(link -> link.until() <= now);
        RAW_DAMAGE.keySet().removeIf(id -> linkOf(id) == null);
    }

    private static LivingEntity findBody(ServerLevel level, UUID id) {
        if (id == null) return null;
        ServerPlayer online = level.getServer().getPlayerList().getPlayer(id);
        return online != null ? online : ErrorUtil.findLiving(level, id);
    }

    private static Link linkOf(UUID substitute) {
        for (Link link : LINKS) {
            if (link.substitute().equals(substitute)) return link;
        }
        return null;
    }

    private static void drawLink(ServerLevel level, LivingEntity substitute, LivingEntity realBody) {
        if (!realBody.level().dimension().equals(level.dimension())) return;

        Vec3 from = substitute.position().add(0, substitute.getBbHeight() * 0.5, 0);
        Vec3 to = realBody.position().add(0, realBody.getBbHeight() * 0.5, 0);
        Vec3 step = to.subtract(from).scale(1.0 / 8);

        for (int i = 0; i <= 8; i++) {
            Vec3 point = from.add(step.scale(i));
            level.sendParticles(ModParticles.PURPLE_FLAME.get(), point.x, point.y, point.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
        AuthoritySupport.sphere(level, to, 0.8, ModParticles.PURPLE_FLAME.get(), 12);
    }
}
