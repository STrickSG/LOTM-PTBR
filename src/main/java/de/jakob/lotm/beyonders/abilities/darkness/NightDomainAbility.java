package de.jakob.lotm.beyonders.abilities.darkness;

import java.util.concurrent.ConcurrentHashMap;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.darkness.bloodline.DarknessBloodline;
import de.jakob.lotm.beyonders.abilities.darkness.passives.NocturnalityAbility;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class NightDomainAbility extends SelectableAbility {
    private static final Map<UUID, UUID> SURGES = new ConcurrentHashMap<>();

    public NightDomainAbility(String id) {
        super(id, 30, "darkness");
        optimalDistance = 12.0f;
        autoClear = false;
        interactionRadius = 35;
        interactionCacheTicks = 20 * 25;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(10, 13, 15, 20, 25));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(15000f, 5500f, 3000f, 2150f, 1800f));


        baseDamage = 30;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("darkness", 4));
    }

    @Override
    public float getSpiritualityCost() {
        return 1800;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.night_domain.domain", "ability.lotmcraft.night_domain.surge"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
        if (selected == 1) {
            toggleSurge(level, entity);
            return;
        }
        castDomain(level, entity);
    }

    private void toggleSurge(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel) || !(entity instanceof ServerPlayer player)) return;
        BeyonderData.incrementSpirituality(player, getInflatedSpiritualityCost(player, (ServerLevel) level, AbilityUtil.getSeqWithArt(player, this)) * BeyonderData.getSpiritualityCostMultiplier());
        player.getData(ModAttachments.COOLDOWN_COMPONENT).setCooldown(getId(), 0);
        AbilityCooldownComponent.syncToClient(player);
        clearArtifactScaling(player);
        if (stopSurge(player)) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.night_domain.surge_off").withColor(0xFF3300b5));
            return;
        }
        SURGES.put(player.getUUID(), FxHandler.playAtFeet((ServerLevel) level, "shadow_body_wisps", player, 1.3));
        level.playSound(null, player.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.8f, 0.6f);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.night_domain.surge_on").withColor(0xFF3300b5));
    }

    public static boolean surging(LivingEntity entity) {
        return SURGES.containsKey(entity.getUUID());
    }

    private static boolean stopSurge(ServerPlayer player) {
        UUID fx = SURGES.remove(player.getUUID());
        if (fx == null) return false;
        FxHandler.cancelOnEntity(player.serverLevel(), fx);
        return true;
    }

    @SubscribeEvent
    public static void onSurgeTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0 || !SURGES.containsKey(player.getUUID())) return;
        if (BeyonderData.getSpirituality(player) < 40 || BeyonderData.getSequence(player) > 4 || !"darkness".equals(BeyonderData.getPathway(player))) {
            stopSurge(player);
            return;
        }
        BeyonderData.reduceSpirituality(player, 120);
    }

    @SubscribeEvent
    public static void onSurgeHit(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !SURGES.containsKey(player.getUUID())) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == player) return;
        if (BeyonderData.getSpirituality(player) < 150) {
            stopSurge(player);
            return;
        }
        BeyonderData.reduceSpirituality(player, 1500);
        event.setCanceled(true);
        attacker.hurt(ModDamageTypes.source(player.level(), ModDamageTypes.DARKNESS, player), 8f);
        FxHandler.play(player.serverLevel(), "shadow_curse_pulse", player.position().add(0, 1, 0), 1.4);
        player.level().playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.5f, 1.6f);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) stopSurge(player);
    }

    private void castDomain(Level level, LivingEntity entity) {
        if(!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 startPos = entity.position();
        BlockPos center = BlockPos.containing(startPos);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-35, -35, -35), center.offset(35, 35, 35))) {
            if (pos.distSqr(center) <= 35 * 35 && serverLevel.getBlockState(pos).is(Blocks.LIGHT)) serverLevel.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }

        UUID fxId = FxHandler.playCancellable(serverLevel, "night_domain", startPos, 1);
        NocturnalityAbility.Shroud shroud = NocturnalityAbility.shroud(serverLevel, startPos, 35, 20 * 10);
        float multiplier = multiplier(entity);
        float damage = baseDamage / 10f;
        final UUID[] taskIdHolder = new UUID[1];
        int seq = AbilityUtil.getSeqWithArt(entity, this);

        taskIdHolder[0] = ServerScheduler.scheduleForDuration(0, 2, 20 * 10, () -> {
            Location currentLoc = new Location(entity.position(), serverLevel);

            // Night Domain is completely cancelled by light_strong if the caster is at least 1 sequence higher
            if(InteractionHandler.isInteractionPossibleStrictlyHigher(currentLoc, "light_strong", seq, 1)) {
                FxHandler.cancel(serverLevel, fxId);
                NocturnalityAbility.lift(shroud);
                if(taskIdHolder[0] != null) ServerScheduler.cancel(taskIdHolder[0]);
                return;
            }

            // Night Domain is weakened by purification interactions
            boolean purified = InteractionHandler.isInteractionPossible(currentLoc, "purification", seq);

            if(!purified) {
                AbilityUtil.addPotionEffectToNearbyEntities(serverLevel, entity, 35, startPos, new MobEffectInstance(MobEffects.BLINDNESS, 20, 20, false, false, false));
                AbilityUtil.addPotionEffectToNearbyEntities(serverLevel, entity, 35, startPos, new MobEffectInstance(MobEffects.DARKNESS, 20, 20, false, false, false));
            }

            AbilityUtil.addPotionEffectToNearbyEntities(serverLevel, entity, 35, startPos, new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, purified ? 1 : 5, false, false, false));

            AbilityUtil.damageNearbyEntities(serverLevel, entity, 35, damage,
                    startPos, true, false,
                    ModDamageTypes.source(level, ModDamageTypes.DARKNESS, entity));

            AbilityUtil.getNearbyEntities(entity, serverLevel, startPos, 35).forEach(e -> {
                DarknessBloodline.onDomainHit(entity, e);
                AbilityUtil.addTargetLuckWithMin(entity, e, -60, purified ? -240 : -960);
                e.removeEffect(MobEffects.GLOWING);

                BeyonderData.addModifierWithTimeLimit(e, "night_domain_debuff", .8, 2000);
            });

            BeyonderData.addModifierWithTimeLimit(entity, "night_domain_buff", 1.2f, 2000);

            for (Projectile projectile : serverLevel.getEntitiesOfClass(Projectile.class, new AABB(startPos, startPos).inflate(35),
                    projectile -> projectile.position().distanceTo(startPos) <= 35 && !(projectile.getOwner() instanceof LivingEntity owner && (owner == entity || AllyUtil.areAllies(entity, owner))))) {
                FxHandler.play(serverLevel, "shadow_bolt_puff", projectile.position(), 0.6);
                projectile.discard();
            }

            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 2, 2, false, false, false));
        }, () -> {
            FxHandler.cancel(serverLevel, fxId);
            NocturnalityAbility.lift(shroud);
            this.clearArtifactScaling(entity);
        }, serverLevel, () -> AbilityUtil.getTimeInArea(entity, new Location(startPos, level)));
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.worthy(entity, 30);
    }
}
