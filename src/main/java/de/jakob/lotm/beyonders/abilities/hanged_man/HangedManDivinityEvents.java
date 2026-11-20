package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.hanged_man.passives.FleshBloodImmortalityAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;
import java.util.Set;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class HangedManDivinityEvents {

    private static final Set<String> PURIFYING = Set.of("purification", "purification_holy", "cleansing");
    private static final double REVIVE_RANGE = 12;

    private HangedManDivinityEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (SinBearingAbility.redirect(level, victim, event.getSource(), event.getAmount())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (entity.hasData(ModAttachments.HANGED_MAN_COMPONENT) && HangedSacrificeAbility.tryWard(level, entity)) {
            event.setCanceled(true);
            return;
        }
        if (entity.getTags().contains(HangedManUtil.REVIVE_TAG) && reviveCorrupted(level, entity)) {
            event.setCanceled(true);
        }
    }

    private static boolean reviveCorrupted(ServerLevel level, LivingEntity monster) {
        Entity flesh = null;
        double best = REVIVE_RANGE * REVIVE_RANGE;
        AABB area = monster.getBoundingBox().inflate(REVIVE_RANGE);
        for (Entity other : level.getEntities(monster, area)) {
            boolean candidate = other instanceof ItemEntity item ? FleshBloodImmortalityAbility.MEAT.contains(item.getItem().getItem())
                    : other instanceof LivingEntity living && living.isAlive() && !(living instanceof Player)
                    && !HangedManUtil.isCorrupted(living) && !living.isInvertedHealAndHarm();
            if (!candidate) continue;
            double dist = other.distanceToSqr(monster);
            if (dist < best) {
                best = dist;
                flesh = other;
            }
        }
        if (flesh == null) return false;
        monster.removeTag(HangedManUtil.REVIVE_TAG);
        if (flesh instanceof ItemEntity item) {
            ItemStack stack = item.getItem();
            stack.shrink(1);
            if (stack.isEmpty()) item.discard();
        } else {
            FxHandler.play(level, "blood_melt", flesh.position(), Math.max(0.6, flesh.getBbHeight() / 1.8));
            flesh.discard();
        }
        HangedManUtil.playLine(level, "blood_bolt_puff", flesh.position().add(0, 0.5, 0), monster.position().add(0, monster.getBbHeight() * 0.5, 0),
                (int) Math.max(3, flesh.distanceTo(monster) * 1.5), 1);
        monster.setHealth(monster.getMaxHealth());
        monster.removeAllEffects();
        FxHandler.play(level, "flesh_revive", monster.position(), FxHandler.bodyScale(monster));
        level.playSound(null, monster.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.5f, 0.3f);
        level.playSound(null, monster.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.5f, 0.6f);
        return true;
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity) || !(entity.level() instanceof ServerLevel level)) return;
        if (entity.tickCount % 20 != 0 || !entity.hasData(ModAttachments.HANGED_MAN_COMPONENT)) return;
        HangedManComponent data = entity.getData(ModAttachments.HANGED_MAN_COMPONENT);
        if (data.isDegenerate()) DegenerateNatureAbility.tick(level, entity);
        if (data.getSeedOwner() != null) SeedOfFilthAbility.tick(level, entity, data);
        MutationAbility.tick(level, entity, data);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) HangedSacrificeAbility.tick(player);
    }

    @SubscribeEvent
    public static void onAbilityUsed(AbilityUsedEvent event) {
        LivingEntity caster = event.getEntity();
        if (caster == null || event.getInteractionFlags().stream().noneMatch(PURIFYING::contains) || !BeyonderData.isBeyonder(caster)) return;
        int sequence = BeyonderData.getSequence(caster);
        if (sequence > 2) return;
        ServerLevel level = event.getLevel();
        double radius = Math.max(3, event.getInteractionRadius());
        List<LivingEntity> touched = level.getEntitiesOfClass(LivingEntity.class, new AABB(event.getPosition(), event.getPosition()).inflate(radius),
                other -> other.hasData(ModAttachments.HANGED_MAN_COMPONENT));
        if (event.getAbilityTarget() != null && !touched.contains(event.getAbilityTarget())) touched.add(event.getAbilityTarget());
        if (!touched.contains(caster)) touched.add(caster);
        for (LivingEntity entity : touched) {
            if (!entity.hasData(ModAttachments.HANGED_MAN_COMPONENT)) continue;
            SeedOfFilthAbility.cleanse(level, entity);
            if (sequence <= 1) DegenerateNatureAbility.cleanse(level, entity);
        }
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        if (DivineProfaneLanguageAbility.onChat(event.getPlayer(), event.getMessage())) event.setCanceled(true);
    }
}
