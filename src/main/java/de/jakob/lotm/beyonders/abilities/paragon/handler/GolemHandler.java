package de.jakob.lotm.beyonders.abilities.paragon.handler;

import java.util.ArrayList;
import net.minecraft.ChatFormatting;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.gui.custom.marionettes.MarionetteMenuProvider;
import de.jakob.lotm.gui.custom.marionettes.MarionetteMenu;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.entity.custom.uniqueness.UniquenessEntity;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.entity.goals.AbilityUseGoal;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class GolemHandler {
    public static final String OWNER_KEY = "lotm_golem_owner";
    private static final String EXPIRES_KEY = "lotm_golem_expires";
    private static final String BEYONDER_MOB_FLAG = "lotmcraft_beyonder_mob_rolled";
    private static final long IMPERFECT_LIFESPAN = 20L * 60 * 20;
    private static final double ASSIST_RANGE = 32;
    private static final double UNIQUENESS_RANGE = 16;
    private static final int ARMY_SIZE = 5;
    private static final ResourceLocation ENHANCED_HEALTH = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "golem_enhanced_health");
    private static final ResourceLocation ENHANCED_DAMAGE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "golem_enhanced_damage");

    public record Tier(String id, int minCasterSequence, int casterSequence, int golemSequence, boolean beyonder, boolean imperfect, List<BodyModifications.Requirement> requirements) {}

    private static List<Tier> tiers;

    private GolemHandler() {
    }

    public static List<Tier> tiers() {
        if (tiers == null) {
            tiers = List.of(
                    new Tier("standard", 0, 4, 10, false, false, List.of(BodyModifications.Requirement.item(Items.IRON_BLOCK, 1))),
                    new Tier("enhanced", 0, 4, 8, false, false, List.of(BodyModifications.Requirement.item(Items.IRON_BLOCK, 3), BodyModifications.Requirement.gems(1))),
                    new Tier("beyonder_5", 0, 4, 5, true, false, List.of(BodyModifications.Requirement.item(Items.IRON_BLOCK, 3), BodyModifications.Requirement.item(Items.GOLD_BLOCK, 1),
                            BodyModifications.Requirement.gems(5), BodyModifications.Requirement.characteristic(5))),
                    new Tier("beyonder_4", 0, 4, 4, true, false, List.of(BodyModifications.Requirement.item(Items.IRON_BLOCK, 3), BodyModifications.Requirement.item(Items.GOLD_BLOCK, 2),
                            BodyModifications.Requirement.gems(10), BodyModifications.Requirement.characteristic(4))),
                    new Tier("beyonder_3", 0, 4, 3, true, false, List.of(BodyModifications.Requirement.item(Items.GOLD_BLOCK, 3), BodyModifications.Requirement.item(Items.DIAMOND_BLOCK, 1),
                            BodyModifications.Requirement.gems(20), BodyModifications.Requirement.characteristic(3))),
                    new Tier("beyonder_2", 0, 3, 2, true, false, List.of(BodyModifications.Requirement.item(Items.NETHERITE_BLOCK, 3),
                            BodyModifications.Requirement.gems(40), BodyModifications.Requirement.characteristic(2))),
                    new Tier("imperfect_1", 3, 3, 1, true, true, List.of(BodyModifications.Requirement.item(Items.NETHERITE_BLOCK, 3),
                            BodyModifications.Requirement.gems(40), BodyModifications.Requirement.characteristic(1))),
                    new Tier("beyonder_1", 0, 2, 1, true, false, List.of(BodyModifications.Requirement.item(Items.NETHERITE_BLOCK, 3), BodyModifications.Requirement.item(Items.BEACON, 1),
                            BodyModifications.Requirement.gems(64), BodyModifications.Requirement.characteristic(1))),
                    new Tier("army", 0, 0, 3, false, false, List.of(BodyModifications.Requirement.item(Items.IRON_BLOCK, 15), BodyModifications.Requirement.gems(20)))
            );
        }
        return tiers;
    }

    public static boolean available(ServerPlayer player, Tier tier) {
        if (player.isCreative()) return true;
        int sequence = BeyonderData.isBeyonder(player) ? BeyonderData.getSequence(player, false, true) : 10;
        return sequence <= tier.casterSequence() && sequence >= tier.minCasterSequence();
    }

    public static boolean isOwnedBy(LivingEntity entity, ServerPlayer player) {
        return entity instanceof IronGolem golem && player.getUUID().equals(owner(golem));
    }

    private static boolean nearUniqueness(ServerPlayer player) {
        return !player.serverLevel().getEntitiesOfClass(UniquenessEntity.class, player.getBoundingBox().inflate(UNIQUENESS_RANGE)).isEmpty();
    }

    public static void create(ServerPlayer player, Tier tier, ItemStack characteristic) {
        if (tier.id().equals("army")) {
            for (int i = 0; i < ARMY_SIZE; i++) spawn(player, tier, characteristic, (i - (ARMY_SIZE - 1) / 2.0) * 2);
            return;
        }
        spawn(player, tier, characteristic, 0);
    }

    private static void spawn(ServerPlayer player, Tier tier, ItemStack characteristic, double sideOffset) {
        ServerLevel level = player.serverLevel();
        IronGolem golem = EntityType.IRON_GOLEM.create(level);
        if (golem == null) return;
        Vec3 forward = player.getLookAngle().multiply(1, 0, 1).normalize();
        Vec3 side = new Vec3(-forward.z, 0, forward.x);
        Vec3 position = player.position().add(forward.scale(2)).add(side.scale(sideOffset));
        golem.moveTo(position.x, player.getY(), position.z, player.getYRot() + 180, 0);
        golem.setPlayerCreated(true);
        golem.setCustomName(Component.translatable("entity.lotmcraft.mythical_golem"));
        golem.getPersistentData().putUUID(OWNER_KEY, player.getUUID());
        golem.getPersistentData().putBoolean(BEYONDER_MOB_FLAG, true);
        if (tier.imperfect()) golem.getPersistentData().putLong(EXPIRES_KEY, level.getGameTime() + IMPERFECT_LIFESPAN);
        if (tier.id().equals("enhanced")) {
            addPermanent(golem.getAttribute(Attributes.MAX_HEALTH), ENHANCED_HEALTH, 50);
            addPermanent(golem.getAttribute(Attributes.ATTACK_DAMAGE), ENHANCED_DAMAGE, 7);
            golem.setHealth(golem.getMaxHealth());
        }
        if (tier.id().equals("army")) {
            List<String> pathways = BeyonderData.implementedPathways.stream().distinct()
                    .filter(pathway -> !pathway.equals("paragon") && BeyonderData.getHighestImplementedSequence(pathway) <= 3).toList();
            if (!pathways.isEmpty()) {
                BeyonderData.setBeyonder(golem, pathways.get(level.random.nextInt(pathways.size())), 3, true, true, true, false);
                golem.goalSelector.addGoal(4, new AbilityUseGoal(golem));
                golem.setHealth(golem.getMaxHealth());
            }
        }
        if (tier.beyonder() && characteristic.getItem() instanceof BeyonderCharacteristicItem item) {
            int sequence = tier.golemSequence() == 1 && nearUniqueness(player) ? 0 : tier.golemSequence();
            BeyonderData.setBeyonder(golem, item.getPathway(), sequence, true, true, true, false);
            golem.goalSelector.addGoal(4, new AbilityUseGoal(golem));
            golem.setHealth(golem.getMaxHealth());
        }
        level.addFreshEntity(golem);
        AllyUtil.makeAllies(player, golem, false);
        level.sendParticles(ParticleTypes.WAX_ON, golem.getX(), golem.getY() + 1.4, golem.getZ(), 40, 0.6, 1, 0.6, 0.1);
        level.playSound(null, golem.blockPosition(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.PLAYERS, 1f, 0.8f);
    }

    private static final ResourceLocation ANCHOR = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "golem_anchor");

    private static List<IronGolem> golems(ServerPlayer player) {
        List<IronGolem> golems = new ArrayList<>();
        for (ServerLevel level : player.server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof IronGolem golem && golem.isAlive() && player.getUUID().equals(owner(golem))) golems.add(golem);
            }
        }
        return golems;
    }

    private static IronGolem find(ServerPlayer player, UUID id) {
        for (ServerLevel level : player.server.getAllLevels()) {
            if (level.getEntity(id) instanceof IronGolem golem && golem.isAlive() && player.getUUID().equals(owner(golem))) return golem;
        }
        return null;
    }

    private static boolean anchored(LivingEntity golem) {
        AttributeInstance speed = golem.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(ANCHOR);
    }

    public static void manage(ServerPlayer player) {
        List<MarionetteMenu.ServantRow> rows = new ArrayList<>();
        for (IronGolem golem : golems(player)) {
            String detail = Math.round(golem.getHealth()) + "/" + Math.round(golem.getMaxHealth()) + " HP  "
                    + golem.level().dimension().location() + "  "
                    + golem.blockPosition().getX() + " " + golem.blockPosition().getY() + " " + golem.blockPosition().getZ();
            boolean beyonder = BeyonderData.isBeyonder(golem);
            rows.add(new MarionetteMenu.ServantRow(golem.getUUID(), golem.getName().getString(), detail, beyonder,
                    beyonder ? BeyonderData.getPathway(golem) : "", beyonder ? BeyonderData.getSequence(golem) : 10, anchored(golem)));
        }
        player.openMenu(MarionetteMenuProvider.golems(), buf -> MarionetteMenu.writeGolems(buf, rows));
    }

    public static void anchor(ServerPlayer player, UUID id) {
        IronGolem golem = find(player, id);
        AttributeInstance speed = golem == null ? null : golem.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        if (speed.hasModifier(ANCHOR)) {
            speed.removeModifier(ANCHOR);
            return;
        }
        speed.addPermanentModifier(new AttributeModifier(ANCHOR, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        golem.getNavigation().stop();
    }

    public static void possess(ServerPlayer player, UUID id) {
        IronGolem golem = find(player, id);
        if (golem == null) return;
        if (golem.level() != player.level()) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.golem_creation.other_dimension").withStyle(ChatFormatting.RED));
            return;
        }
        if (ControllingUtils.isControlling(player)) ControllingUtils.cancel(player, 0, true, false);
        ControllingUtils.startControlling(player, golem, false, true);
    }

    private static void addPermanent(AttributeInstance instance, ResourceLocation id, double amount) {
        if (instance != null && !instance.hasModifier(id)) instance.addPermanentModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
    }

    public static ItemStack shrink(IronGolem golem) {
        ItemStack figurine = new ItemStack(ModItems.GOLEM_FIGURINE.get());
        CompoundTag data = new CompoundTag();
        golem.save(data);
        figurine.set(ModDataComponents.GOLEM_DATA, CustomData.of(data));
        golem.discard();
        return figurine;
    }

    public static boolean isParagonGolem(Entity entity) {
        return entity instanceof IronGolem golem && owner(golem) != null;
    }

    public static UUID owner(IronGolem golem) {
        return golem.getPersistentData().hasUUID(OWNER_KEY) ? golem.getPersistentData().getUUID(OWNER_KEY) : null;
    }

    private static boolean friendly(IronGolem golem, LivingEntity target) {
        UUID owner = owner(golem);
        if (owner == null || target == null) return false;
        return owner.equals(target.getUUID()) || AllyUtil.areAllies(golem, target)
                || SubordinateUtils.isSubordinateOf(target, owner)
                || (target instanceof IronGolem other && owner.equals(owner(other)));
    }

    private static void rally(ServerLevel level, UUID owner, LivingEntity center, LivingEntity enemy) {
        for (IronGolem golem : level.getEntitiesOfClass(IronGolem.class, center.getBoundingBox().inflate(ASSIST_RANGE), golem -> owner.equals(owner(golem)))) {
            if (golem != enemy && !friendly(golem, enemy)) golem.setTarget(enemy);
        }
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof IronGolem golem && friendly(golem, event.getNewAboutToBeSetTarget())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;
        LivingEntity victim = event.getEntity();
        Entity source = event.getSource().getEntity();
        if (!(source instanceof LivingEntity attacker) || attacker == victim) return;
        if (victim instanceof IronGolem golem && friendly(golem, attacker)) {
            event.setCanceled(true);
            return;
        }
        if (victim instanceof Player owner) rally(level, owner.getUUID(), owner, attacker);
        if (attacker instanceof Player owner) rally(level, owner.getUUID(), owner, victim);
    }

    @SubscribeEvent
    public static void onGolemTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof IronGolem golem) || !(golem.level() instanceof ServerLevel level) || golem.tickCount % 20 != 0) return;
        if (golem.getTarget() != null && friendly(golem, golem.getTarget())) golem.setTarget(null);
        if (!golem.getPersistentData().contains(EXPIRES_KEY) || level.getGameTime() < golem.getPersistentData().getLong(EXPIRES_KEY)) return;
        level.sendParticles(ParticleTypes.LARGE_SMOKE, golem.getX(), golem.getY() + 1.4, golem.getZ(), 30, 0.6, 1, 0.6, 0.05);
        golem.discard();
    }
}
