package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class SteelSkinAbility extends ToggleAbility {

    public static final String ID = "steel_skin";
    public static final Set<UUID> set = ConcurrentHashMap.newKeySet();

    public SteelSkinAbility(String id) {
        super(id);
        hasOptimalDistance = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        cannotBeStolen = true;
        canBeShared = false;
        shouldBeHidden = true;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(150f, 85f, 55f, 35f, 20f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 5;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        set.add(entity.getUUID());
        level.playSound(null, entity.blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.7f, 1.3f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        set.remove(entity.getUUID());
        level.playSound(null, entity.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 0.8f, 0.7f);
    }

    public static boolean isActive(LivingEntity entity) {
        return LOTMCraft.abilityHandler.getById(ID) instanceof ToggleAbility toggle && toggle.isActiveForEntity(entity);
    }

    public static boolean canBlock(DamageSource source) {
        return !source.is(ModDamageTypes.MIND) && !source.is(ModDamageTypes.SOUL) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    public static float damageTakenFactor(int seq) {
        return switch (seq) {
            case 4 -> 0.65f;
            case 3 -> 0.60f;
            case 2 -> 0.45f;
            case 1 -> 0.40f;
            case 0 -> 0.35f;
            default -> 1.0f;
        };
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level) || !set.contains(entity.getUUID())) return;
        if (!canBlock(event.getSource()) || event.getAmount() <= 0) return;

        event.setAmount(event.getAmount() * damageTakenFactor(BeyonderData.getSequence(entity)));
        if (entity.invulnerableTime <= 10) {
            boolean heavy = event.getAmount() > 8;
            level.playSound(null, entity.getX(), entity.getY() + 1, entity.getZ(), heavy ? SoundEvents.ANVIL_LAND : SoundEvents.ANVIL_USE,
                    SoundSource.PLAYERS, heavy ? 0.55f : 0.45f, 1.15f + entity.getRandom().nextFloat() * 0.35f);
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity);
    }
}
