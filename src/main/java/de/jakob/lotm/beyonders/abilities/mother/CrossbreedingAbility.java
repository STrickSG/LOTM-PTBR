package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.mother.handler.HybridMobData;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.network.packets.toClient.HybridMobSyncPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

public class CrossbreedingAbility extends SelectableAbility {
    private static final int CROSS = 0, INFUSE = 1;
    private final HashMap<UUID, LivingEntity> marked = new HashMap<>();

    private record Graft(EntityType<?> from, net.minecraft.world.item.Item item, EntityType<? extends Mob> to) {}

    private static final List<Graft> GRAFTS = List.of(
            new Graft(EntityType.COW, Items.RED_MUSHROOM, EntityType.MOOSHROOM),
            new Graft(EntityType.COW, Items.BROWN_MUSHROOM, EntityType.MOOSHROOM),
            new Graft(EntityType.SPIDER, Items.FERMENTED_SPIDER_EYE, EntityType.CAVE_SPIDER),
            new Graft(EntityType.ZOMBIE, Items.SUNFLOWER, EntityType.HUSK),
            new Graft(EntityType.ZOMBIE, Items.KELP, EntityType.DROWNED),
            new Graft(EntityType.SKELETON, Items.WITHER_ROSE, EntityType.WITHER_SKELETON),
            new Graft(EntityType.SKELETON, Items.PACKED_ICE, EntityType.STRAY),
            new Graft(EntityType.SKELETON, Items.SNOWBALL, EntityType.STRAY),
            new Graft(EntityType.SQUID, Items.GLOW_INK_SAC, EntityType.GLOW_SQUID),
            new Graft(EntityType.SLIME, Items.MAGMA_CREAM, EntityType.MAGMA_CUBE),
            new Graft(EntityType.PIG, Items.CRIMSON_FUNGUS, EntityType.HOGLIN),
            new Graft(EntityType.HORSE, Items.BONE_BLOCK, EntityType.SKELETON_HORSE),
            new Graft(EntityType.HORSE, Items.ROTTEN_FLESH, EntityType.ZOMBIE_HORSE)
    );

    private static final Map<net.minecraft.world.item.Item, Holder<MobEffect>> TRAITS = Map.of(
            Items.SPIDER_EYE, ModEffects.VENOMOUS,
            Items.ROTTEN_FLESH, ModEffects.HARDENED,
            Items.BONE, ModEffects.BONE_PLATED,
            Items.GOLDEN_APPLE, ModEffects.VIGOR
    );

    public CrossbreedingAbility(String id) {
        super(id, 1);
        canBeUsedByNPC = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(1200f, 800f, 470f, 280f, 260f, 160f, 134f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 6));
    }

    @Override
    public float getSpiritualityCost() {
        return 220;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.crossbreeding.creature", "ability.lotmcraft.crossbreeding.infuse"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (abilityIndex) {
            case CROSS -> crossBreed(serverLevel, entity);
            case INFUSE -> infuse(serverLevel, entity);
        }
    }

    private static boolean validCreature(LivingEntity target) {
        return target != null && !(target instanceof BeyonderNPCEntity) && !(target instanceof Player) && !MotherUtil.isBoss(target);
    }

    private void crossBreed(ServerLevel level, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 20, 2, false, true);
        if (!validCreature(target)) {
            MotherUtil.warn(entity, "ability.lotmcraft.crossbreeding.not_valid_mob");
            return;
        }

        LivingEntity first = marked.remove(entity.getUUID());
        if (first == null || !first.isAlive()) {
            marked.put(entity.getUUID(), target);
            FxHandler.playOnBody(level, "crossbreed_mark", target);
            MotherUtil.msg(entity, "ability.lotmcraft.crossbreeding.marked");
            return;
        }
        if (first == target) {
            MotherUtil.warn(entity, "ability.lotmcraft.crossbreeding.not_same_mob");
            return;
        }

        FxHandler.playOnBody(level, "crossbreed_mark", first);
        FxHandler.playOnBody(level, "crossbreed_fuse", target);
        spawnHybrid(level, first, target);
        MotherUtil.msg(entity, "ability.lotmcraft.crossbreeding.success");
    }

    private void spawnHybrid(ServerLevel level, LivingEntity bodyDonor, LivingEntity host) {
        Entity created = host.getType().create(level);
        if (!(created instanceof LivingEntity hybrid)) return;

        Vec3 pos = host.position();
        hybrid.moveTo(pos.x, pos.y, pos.z, host.getYRot(), host.getXRot());
        CompoundTag tag = new HybridMobData(EntityType.getKey(bodyDonor.getType()), bodyDonor.getDimensions(bodyDonor.getPose())).save();
        hybrid.getPersistentData().put("HybridMobData", tag);
        level.addFreshEntity(hybrid);
        hybrid.refreshDimensions();
        PacketDistributor.sendToPlayersTrackingEntity(hybrid, new HybridMobSyncPacket(hybrid.getId(), tag));
    }

    private void infuse(ServerLevel level, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 20, 2, false, true);
        if (!validCreature(target)) {
            MotherUtil.warn(entity, "ability.lotmcraft.crossbreeding.not_valid_mob");
            return;
        }
        ItemStack held = entity.getMainHandItem();
        if (held.isEmpty()) {
            MotherUtil.warn(entity, "ability.lotmcraft.crossbreeding.hold_item");
            return;
        }

        boolean done = false;
        for (Graft graft : GRAFTS) {
            if (graft.from() == target.getType() && held.is(graft.item()) && target instanceof Mob mob) {
                done = transform(level, entity, mob, graft, held);
                break;
            }
        }
        if (!done) {
            Holder<MobEffect> trait = TRAITS.get(held.getItem());
            if (trait == null) {
                MotherUtil.warn(entity, "ability.lotmcraft.crossbreeding.no_reaction");
                return;
            }
            if (target.hasEffect(trait)) {
                MotherUtil.warn(entity, "ability.lotmcraft.crossbreeding.already_infused");
                return;
            }
            MotherUtil.addVisibleEffect(target, new MobEffectInstance(trait, MobEffectInstance.INFINITE_DURATION, 0, false, false, true));
            if (trait == ModEffects.VIGOR) target.setHealth(target.getMaxHealth());
            FxHandler.playOnBody(level, "crossbreed_fuse", target);
            done = true;
        }

        if (done) {
            if (!(entity instanceof Player player) || !player.getAbilities().instabuild) held.shrink(1);
            level.playSound(null, target.blockPosition(), SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.PLAYERS, 1.4f, 1.3f);
            level.playSound(null, target.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1f, 0.7f);
            MotherUtil.msg(entity, "ability.lotmcraft.crossbreeding.infused");
        }
    }

    private boolean transform(ServerLevel level, LivingEntity caster, Mob mob, Graft graft, ItemStack held) {
        UUID controller = SubordinateUtils.getControllerUUID(mob);
        String servantKind = mob.getPersistentData().getString(MotherUtil.SERVANT_KIND);
        FxHandler.playOnBody(level, "crossbreed_fuse", mob);
        Mob reborn = mob.convertTo(graft.to(), true);
        if (reborn == null) return false;
        if (reborn instanceof MushroomCow cow)
            cow.setVariant(held.is(Items.BROWN_MUSHROOM) ? MushroomCow.MushroomType.BROWN : MushroomCow.MushroomType.RED);
        if (reborn instanceof MagmaCube cube && mob instanceof Slime slime) cube.setSize(slime.getSize(), true);
        if (controller != null && level.getEntity(controller) instanceof LivingEntity owner) {
            SubordinateUtils.turnEntityIntoSubordinate(reborn, owner);
            if (!servantKind.isEmpty()) reborn.getPersistentData().putString(MotherUtil.SERVANT_KIND, servantKind);
        }
        return true;
    }
}
