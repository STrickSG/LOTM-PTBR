package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.beyonders.abilities.demoness.common.BlackFlame;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryLoosingControlHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.SubstitutionHelper;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class CurseAbility extends Ability {

    public static final String LAST_OWNER = "lotm_last_owner";
    private static final int WINDOW = 60;

    public CurseAbility(String id) {
        super(id, 80f, "curse");
        canBeUsedByNPC = false;
        autoClear = false;
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(2, 3, 4, 5, 7, 10, 15, 20));
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(5000f, 2300f, 1400f, 800f, 780f, 475f, 400f, 390f));
        baseDamage = 6f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 7));
    }

    @Override
    public float getSpiritualityCost() {
        return 300;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        ItemStack offhand = player.getItemInHand(InteractionHand.OFF_HAND);

        LivingEntity target = null;
        boolean usedBlood = false;
        if (offhand.is(ModItems.BLOOD)) {
            target = find(serverLevel, offhand.getOrDefault(ModDataComponents.BLOOD_OWNER, ""));
            usedBlood = true;
        } else if (sequence <= 3 && lastOwner(offhand) != null) {
            target = find(serverLevel, lastOwner(offhand));
        } else if (sequence <= 3) {
            target = AbilityUtil.getTargetEntity(entity, 48, 1.5f);
        }

        if (target == null || target == entity) {
            DemonessUtil.msg(entity, usedBlood ? "ability.lotmcraft.curse.no_target" : sequence <= 3 ? "ability.lotmcraft.curse.nothing_to_curse" : "ability.lotmcraft.curse.no_blood");
            if (usedBlood) offhand.consume(1, player);
            clearArtifactScaling(entity);
            return;
        }
        if (usedBlood) offhand.consume(1, player);

        if (AbilityUtil.isTargetSignificantlyStronger(sequence, BeyonderData.getSequence(target))) {
            VisionaryLoosingControlHandler.applyEffect(target, entity, this);
            DemonessUtil.msg(entity, "ability.lotmcraft.curse.backlash");
            clearArtifactScaling(entity);
            return;
        }

        descend(serverLevel, player, target, sequence);
    }

    private void descend(ServerLevel level, ServerPlayer caster, LivingEntity target, int sequence) {
        float power = sequence <= 4 ? 1f : 0.7f;
        float damage = baseDamage;
        FxHandler.playAtHeadFor(caster, "profane_curse_mark", target);
        if (target.level() instanceof ServerLevel targetLevel) {
            targetLevel.playSound(null, target.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.2f, 0.6f);
            targetLevel.sendParticles(ModParticles.BLACK_FLAME.get(), target.getX(), target.getEyeY() + 0.6, target.getZ(), 10, 0.3, 0.1, 0.3, 0.005);
        }
        DemonessUtil.msg(caster, "ability.lotmcraft.curse.descending", target.getName());
        if (target instanceof ServerPlayer victim) DemonessUtil.msg(victim, "ability.lotmcraft.curse.felt");

        ServerScheduler.scheduleDelayed(WINDOW, () -> {
            clearArtifactScaling(caster);
            if (!target.isAlive() || !(target.level() instanceof ServerLevel targetLevel)) return;
            Location location = new Location(target.position(), targetLevel);
            boolean intercepted = SubstitutionHelper.substitutedWithin(target, WINDOW + 5)
                    || target.hasEffect(ModEffects.PURIFICATION)
                    || InteractionHandler.isInteractionPossible(location, "cleansing", sequence)
                    || InteractionHandler.isInteractionPossible(location, "purification", sequence);
            if (intercepted) {
                DemonessUtil.msg(caster, "ability.lotmcraft.curse.intercepted", target.getName());
                targetLevel.playSound(null, target.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1f, 0.6f);
                return;
            }
            land(targetLevel, caster, target, sequence, damage * power);
        }, level, () -> AbilityUtil.getTimeInArea(target, new Location(target.position(), target.level())));
    }

    private void land(ServerLevel level, LivingEntity caster, LivingEntity target, int sequence, float damage) {
        target.hurt(ModDamageTypes.source(level, ModDamageTypes.CURSE, caster), damage * 2.2f);
        BlackFlame.ignite(target, caster, 20 * 8, damage * 0.55f, sequence);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 6, 2));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 6, 1));
        FxHandler.playOnBody(level, "black_flame_hit", target);
        level.playSound(null, target.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.5f, 0.4f);
        level.playSound(null, target.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.2f, 0.5f);
        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(level, target.position(), caster, this, interactionFlags, 3, 20));
        DemonessUtil.msg(caster, "ability.lotmcraft.curse.cursed_target");
    }

    @Nullable
    private static LivingEntity find(ServerLevel level, @Nullable String uuid) {
        if (uuid == null || uuid.isEmpty()) return null;
        UUID id;
        try {
            id = UUID.fromString(uuid);
        } catch (IllegalArgumentException e) {
            return null;
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
        if (player != null) return player;
        Entity entity = level.getEntity(id);
        return entity instanceof LivingEntity living ? living : null;
    }

    @Nullable
    private static String lastOwner(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        CompoundTag tag = data.copyTag();
        return tag.contains(LAST_OWNER) ? tag.getString(LAST_OWNER) : null;
    }

    private static void stamp(ItemStack stack, UUID owner) {
        if (stack.isEmpty()) return;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(LAST_OWNER, owner.toString()));
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (!event.getPlayer().level().isClientSide) stamp(event.getEntity().getItem(), event.getPlayer().getUUID());
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) return;
        for (ItemEntity drop : event.getDrops()) stamp(drop.getItem(), player.getUUID());
    }

    @SubscribeEvent
    public static void onPickup(ItemEntityPickupEvent.Pre event) {
        ItemStack stack = event.getItemEntity().getItem();
        String owner = lastOwner(stack);
        if (owner != null && owner.equals(event.getPlayer().getUUID().toString())) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(LAST_OWNER));
        }
    }
}
