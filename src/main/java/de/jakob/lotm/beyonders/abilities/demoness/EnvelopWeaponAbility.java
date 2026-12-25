package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.BlackFlame;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class EnvelopWeaponAbility extends SelectableAbility {

    private static final String TAG = "lotm_black_flame_weapon";
    private static final int HITS = 5;
    private static final double DETONATE_RANGE = 48;

    public EnvelopWeaponAbility(String id) {
        super(id, 1.5f, "burning", "soul_burn");
        hasOptimalDistance = false;
        postsUsedAbilityEventManually = true;
        hasDynamicCooldown = true;
        canBeImitated = false;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 2, 2, 3, 4, 5));
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2500f, 1000f, 670f, 330f, 260f, 130f, 80f, 52f));
        baseDamage = 12.5f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 52;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.envelop_weapon.enchant", "ability.lotmcraft.envelop_weapon.detonate"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (selectedAbility) {
            case 0 -> enchant(serverLevel, entity);
            case 1 -> detonate(serverLevel, entity);
        }
    }

    private void enchant(ServerLevel level, LivingEntity entity) {
        ItemStack weapon = entity.getItemInHand(InteractionHand.MAIN_HAND);
        if (weapon.isEmpty() && HairFightingAbility.active(entity)) {
            int sequence = AbilityUtil.getSeqWithArt(entity, this);
            CompoundTag tag = new CompoundTag();
            tag.putInt("hits", HITS);
            tag.putInt("seq", sequence);
            tag.putFloat("power", baseDamage * 0.5f);
            entity.getPersistentData().put(TAG, tag);
            level.playSound(null, entity.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9f, 0.5f);
            DemonessUtil.msg(entity, DemonessUtil.FLAME_COLOR, "ability.lotmcraft.envelop_weapon.enchanted", HITS);
            return;
        }
        if (weapon.isEmpty()) {
            DemonessUtil.msg(entity, DemonessUtil.FLAME_COLOR, "ability.lotmcraft.envelop_weapon.no_weapon");
            return;
        }
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        CompoundTag tag = new CompoundTag();
        tag.putInt("hits", HITS);
        tag.putInt("seq", sequence);
        tag.putFloat("power", baseDamage * 0.5f);
        tag.putBoolean("glint", weapon.has(DataComponents.ENCHANTMENT_GLINT_OVERRIDE));
        CustomData.update(DataComponents.CUSTOM_DATA, weapon, data -> data.put(TAG, tag));
        weapon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);

        Vec3 hand = handPosition(entity);
        level.sendParticles(ModParticles.BLACK_FLAME.get(), hand.x, hand.y, hand.z, 25, 0.25, 0.35, 0.25, 0.02);
        level.playSound(null, entity.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9f, 0.5f);
        level.playSound(null, entity.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1f, 0.6f);
        DemonessUtil.msg(entity, DemonessUtil.FLAME_COLOR, "ability.lotmcraft.envelop_weapon.enchanted", HITS);
    }

    private void detonate(ServerLevel level, LivingEntity entity) {
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        List<LivingEntity> burning = BlackFlame.burningFrom(level, entity.getUUID()).stream()
                .filter(target -> target.distanceTo(entity) <= DETONATE_RANGE).toList();
        if (burning.isEmpty()) {
            DemonessUtil.msg(entity, DemonessUtil.FLAME_COLOR, "ability.lotmcraft.envelop_weapon.nothing_burning");
            return;
        }
        float damage = baseDamage;
        for (LivingEntity target : burning) {
            Vec3 center = target.position().add(0, target.getBbHeight() * 0.5, 0);
            float bonus = 1f + Math.min(1.5f, BlackFlame.remainingSeconds(target) * 0.12f);
            BlackFlame.extinguish(target);
            target.hurt(ModDamageTypes.source(level, ModDamageTypes.BLACK_FLAME, entity), damage * 1.6f * bonus);
            for (LivingEntity near : AbilityUtil.getNearbyEntities(entity, level, center, 4)) {
                if (near != target) near.hurt(ModDamageTypes.source(level, ModDamageTypes.BLACK_FLAME, entity), damage * 0.6f);
                BlackFlame.ignite(near, entity, 20 * 6, damage * 0.4f, sequence);
            }
            BlackFlame.spreadFire(level, target.position(), 3.5, 10, griefing);
            FxHandler.play(level, "black_flame_hit", center, 1.6);
            FxHandler.play(level, "black_flame_burn", target.position().add(0, 0.1, 0), 1.2);
            level.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.4f, 0.55f);
            level.playSound(null, target.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.5f, 0.4f);
            NeoForge.EVENT_BUS.post(new AbilityUsedEvent(level, center, entity, this, interactionFlags, 4, 20));
        }
        DemonessUtil.msg(entity, DemonessUtil.FLAME_COLOR, "ability.lotmcraft.envelop_weapon.detonated", burning.size());
    }

    private static Vec3 handPosition(LivingEntity entity) {
        Vec3 look = entity.getLookAngle();
        Vec3 side = new Vec3(-look.z, 0, look.x).normalize().scale(0.4);
        return entity.getEyePosition().add(look.scale(0.6)).add(side).subtract(0, 0.45, 0);
    }

    /** Player melee: Beyonder fists land their own hit before vanilla's, so the swing itself is the reliable moment. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSwing(AttackEntityEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide || !(event.getTarget() instanceof LivingEntity target)) return;
        if (target == event.getEntity() || !target.isAlive() || target.isInvulnerable()) return;
        strike(event.getEntity(), target);
    }

    @SubscribeEvent
    public static void onHit(LivingDamageEvent.Post event) {
        Entity source = event.getSource().getDirectEntity();
        if (!(source instanceof LivingEntity attacker) || attacker instanceof Player || attacker.level().isClientSide || event.getNewDamage() <= 0) return;
        if (event.getSource().getEntity() == attacker) strike(attacker, event.getEntity());
    }

    private static void strike(LivingEntity attacker, LivingEntity victim) {
        ItemStack weapon = attacker.getItemInHand(InteractionHand.MAIN_HAND);
        CustomData data = weapon.get(DataComponents.CUSTOM_DATA);
        if ((data == null || !data.contains(TAG)) && weapon.isEmpty() && HairFightingAbility.active(attacker) && attacker.getPersistentData().contains(TAG)) {
            CompoundTag hair = attacker.getPersistentData().getCompound(TAG);
            BlackFlame.ignite(victim, attacker, 20 * 8, hair.getFloat("power"), hair.getInt("seq"));
            int left = hair.getInt("hits") - 1;
            if (left <= 0) {
                attacker.getPersistentData().remove(TAG);
                DemonessUtil.msg(attacker, DemonessUtil.FLAME_COLOR, "ability.lotmcraft.envelop_weapon.faded");
            } else {
                hair.putInt("hits", left);
                DemonessUtil.msg(attacker, DemonessUtil.FLAME_COLOR, "ability.lotmcraft.envelop_weapon.hits_left", left);
            }
            return;
        }
        if (data == null || !data.contains(TAG)) return;
        CompoundTag tag = data.copyTag().getCompound(TAG);
        BlackFlame.ignite(victim, attacker, 20 * 8, tag.getFloat("power"), tag.getInt("seq"));
        int hits = tag.getInt("hits") - 1;
        if (hits <= 0) {
            boolean glint = tag.getBoolean("glint");
            CustomData.update(DataComponents.CUSTOM_DATA, weapon, d -> d.remove(TAG));
            if (!glint) weapon.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
            DemonessUtil.msg(attacker, DemonessUtil.FLAME_COLOR, "ability.lotmcraft.envelop_weapon.faded");
            attacker.level().playSound(null, attacker.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.6f, 0.7f);
        } else {
            CustomData.update(DataComponents.CUSTOM_DATA, weapon, d -> d.getCompound(TAG).putInt("hits", hits));
            DemonessUtil.msg(attacker, DemonessUtil.FLAME_COLOR, "ability.lotmcraft.envelop_weapon.hits_left", hits);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 4 != 0) return;
        CustomData data = player.getMainHandItem().get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.contains(TAG)) return;
        Vec3 hand = handPosition(player);
        player.serverLevel().sendParticles(ModParticles.BLACK_FLAME.get(), hand.x, hand.y, hand.z, 2, 0.08, 0.15, 0.08, 0.01);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.hasTarget(entity)) return -1;
        LivingEntity target = NPCAI.target(entity);
        if (target != null && BlackFlame.isBurningFrom(target, entity.getUUID()) && npcHasSub(entity, 1)) return 1;
        CustomData data = entity.getMainHandItem().get(DataComponents.CUSTOM_DATA);
        return NPCAI.within(entity, 6) && (data == null || !data.contains(TAG)) && !entity.getMainHandItem().isEmpty() ? 0 : -1;
    }
}
