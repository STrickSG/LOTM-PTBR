package de.jakob.lotm.util;

import net.minecraft.world.entity.MobSpawnType;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.beyonders.potions.PotionRecipeItem;
import de.jakob.lotm.beyonders.potions.PotionRecipeItemHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.goals.AbilityUseGoal;
import de.jakob.lotm.entity.goals.BeyonderCombatGoal;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class BeyonderMobData {
    public static final BeyonderMobData beyonderMobConfig = new BeyonderMobData();
    private static final int RECIPE_DROP_CHANCE = 10;
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static {
        BUILDER.comment("""
                Mobs that spawn as beyonders. Use the entity id from any mod, namespace:id.
                Fixed makes every spawn of that mob the same pathway and sequence.
                Chance lines are percents from 0 to 100.
                A mob listed in fixed ignores its chance lines.
                Chance example for a zombie that is usually normal, and otherwise Death from sequence 9 down to 4:
                "minecraft:zombie,15,death,9"
                "minecraft:zombie,10,death,8"
                "minecraft:zombie,8,death,7"
                "minecraft:zombie,5,death,6"
                "minecraft:zombie,3,death,5"
                "minecraft:zombie,1,death,4"
                """).push("beyonder_mobs");
    }

    private static final ModConfigSpec.ConfigValue<List<? extends String>> FIXED = BUILDER
            .comment("Format: \"namespace:id,pathway,sequence\". Example: \"minecraft:skeleton,death,8\".")
            .defineListAllowEmpty("fixed", List.of(), () -> "", object -> object instanceof String);
    private static final ModConfigSpec.ConfigValue<List<? extends String>> CHANCE = BUILDER
            .comment("Format: \"namespace:id,chance,pathway,sequence\". Example: \"minecraft:zombie,15,death,9\".")
            .defineListAllowEmpty("chance", List.of(), () -> "", object -> object instanceof String);
    private static final ModConfigSpec.BooleanValue SAVEZONE = BUILDER
            .comment("Outside Savezone_radius of that dimension's spawn, in the overworld, nether and end, mobs spawn as aggressive beyonders with Savezone_chance.")
            .define("Savezone", false);
    private static final ModConfigSpec.IntValue SAVEZONE_RADIUS = BUILDER
            .comment("Horizontal radius, in blocks, around the dimension spawn. Past this edge the mobs spawn as aggressive beyonders.")
            .defineInRange("Savezone_radius", 1000, 0, 30000000);
    private static final ModConfigSpec.DoubleValue SAVEZONE_CHANCE = BUILDER
            .comment("Chance in percent that a mob spawning outside the savezone becomes an aggressive beyonder.")
            .defineInRange("Savezone_chance", 25.0, 0.0, 100.0);
    private static final ModConfigSpec.IntValue SAVEZONE_MIN_SEQ = BUILDER
            .comment("One end of the sequence range. 0 is the strongest. A spawn rolls from the lower number to the higher one.")
            .defineInRange("Savezone_min_seq", 4, 0, 9);
    private static final ModConfigSpec.IntValue SAVEZONE_MAX_SEQ = BUILDER
            .comment("The other end of the sequence range.")
            .defineInRange("Savezone_max_seq", 9, 0, 9);
    private static final ModConfigSpec.ConfigValue<List<? extends String>> SAVEZONE_BLACKLISTED = BUILDER
            .comment("Pathway ids that the outside spawn will not roll. Example: \"wheel_of_fortune\".")
            .defineListAllowEmpty("savezone_blacklisted", List.of(), () -> "", object -> object instanceof String);
    private static final ModConfigSpec.BooleanValue ALLOW_PLAYABLE_MYTHICAL_CREATURES = BUILDER
            .comment("After picking a starting characteristic a player can choose to become a mythical creature of that pathway.")
            .define("allow_playable_mythical_creatures", false);
    public static final ModConfigSpec SPEC = BUILDER.pop().build();

    private static final String AGGRO = "lotmcraft_savezone_aggro";
    private static final Map<UUID, Zone> zoneState = new HashMap<>();

    private final Map<ResourceLocation, Variant> fixed = new HashMap<>();
    private final Map<ResourceLocation, List<Variant>> chance = new HashMap<>();
    private final Set<String> blacklist = new HashSet<>();

    private BeyonderMobData() {
    }

    private record Variant(String pathway, int sequence, float chance) {
    }

    @SubscribeEvent
    public static void onConfig(ModConfigEvent event) {
        if (event.getConfig().getSpec() != SPEC) return;
        beyonderMobConfig.reload();
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide()) return;
        if (player.tickCount % 10 != 0) return;
        Zone now = beyonderMobConfig.zone(player);
        UUID id = player.getUUID();
        if (now == Zone.NONE) {
            zoneState.remove(id);
            return;
        }
        Zone was = zoneState.put(id, now);
        if (was == Zone.IN && now == Zone.OUT) showLeave(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        zoneState.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onSpawn(FinalizeSpawnEvent event) {
        MobSpawnType type = event.getSpawnType();
        beyonderMobConfig.apply(event.getEntity(), type != MobSpawnType.MOB_SUMMONED && type != MobSpawnType.EVENT);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Mob mob)) return;
        if (!event.loadedFromDisk()) beyonderMobConfig.apply(mob, false);
        if (mob instanceof BeyonderNPCEntity || !mob.getPersistentData().getBoolean("lotmcraft_beyonder_mob_rolled") || !BeyonderData.isBeyonder(mob)) return;
        allowBeyonderAbilities(mob);
        if (mob.getPersistentData().getBoolean(AGGRO)) aggro(mob);
        if (!event.loadedFromDisk() && mob.tickCount == 0) mob.setHealth(mob.getMaxHealth());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof Mob attacker) || source.getDirectEntity() != attacker) return;
        if (!source.is(DamageTypes.MOB_ATTACK)) return;
        if (!(attacker.level() instanceof ServerLevel level)) return;
        if (attacker instanceof BeyonderNPCEntity || !attacker.getPersistentData().getBoolean("lotmcraft_beyonder_mob_rolled") || !BeyonderData.isBeyonder(attacker)) return;
        float amount = event.getAmount();
        event.setCanceled(true);
        event.getEntity().hurt(ModDamageTypes.source(level, ModDamageTypes.PHYSICAL_BASED, attacker), amount);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof Mob mob) || mob instanceof BeyonderNPCEntity) return;
        if (!mob.getPersistentData().getBoolean("lotmcraft_beyonder_mob_rolled") || !BeyonderData.isBeyonder(mob)) return;
        if (mob.getPersistentData().contains("VoidSummoned")) return;
        String pathway = BeyonderData.getPathway(mob);
        int sequence = BeyonderData.getSequence(mob);
        if (BeyonderData.playerMap == null || !BeyonderData.playerMap.check(pathway, sequence)) return;

        BeyonderCharacteristicItem characteristicItem = BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(pathway, sequence);
        if (characteristicItem != null) event.getDrops().add(drop(mob, new ItemStack(characteristicItem)));
        if (mob.getRandom().nextInt(RECIPE_DROP_CHANCE) == 0) {
            PotionRecipeItem recipeItem = PotionRecipeItemHandler.selectRecipeOfPathwayAndSequence(pathway, sequence);
            if (recipeItem != null) event.getDrops().add(drop(mob, new ItemStack(recipeItem)));
        }
    }

    private static ItemEntity drop(Mob mob, ItemStack stack) {
        return new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), stack);
    }

    private void reload() {
        fixed.clear();
        chance.clear();
        blacklist.clear();
        for (String line : FIXED.get()) readFixed(line);
        for (String line : CHANCE.get()) readChance(line);
        for (String line : SAVEZONE_BLACKLISTED.get()) {
            String pathway = pathway(line);
            if (pathway != null) blacklist.add(pathway);
        }
    }

    private void readFixed(String line) {
        String[] parts = split(line);
        if (parts.length != 3) return;
        ResourceLocation id = id(parts[0]);
        String pathway = pathway(parts[1]);
        Integer sequence = sequence(parts[2]);
        if (id == null || pathway == null || sequence == null) return;
        fixed.put(id, new Variant(pathway, sequence, 100.0F));
    }

    private void readChance(String line) {
        String[] parts = split(line);
        if (parts.length != 4) return;
        ResourceLocation id = id(parts[0]);
        String pathway = pathway(parts[2]);
        Integer sequence = sequence(parts[3]);
        if (id == null || pathway == null || sequence == null) return;
        float percent;
        try {
            percent = Float.parseFloat(parts[1]);
        } catch (NumberFormatException ignored) {
            return;
        }
        if (percent <= 0.0F || percent > 100.0F) return;
        chance.computeIfAbsent(id, key -> new ArrayList<>()).add(new Variant(pathway, sequence, percent));
    }

    private void apply(Mob mob, boolean savezone) {
        if (mob.level().isClientSide() || mob instanceof BeyonderNPCEntity || BeyonderData.isBeyonder(mob)) return;
        if (mob.getPersistentData().getBoolean("lotmcraft_beyonder_mob_rolled")) return;
        if (savezone && outsideSavezone(mob) && assignSavezone(mob)) return;
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        if (!fixed.containsKey(id) && !chance.containsKey(id)) return;
        mob.getPersistentData().putBoolean("lotmcraft_beyonder_mob_rolled", true);
        Variant fixedVariant = fixed.get(id);
        if (fixedVariant != null) {
            BeyonderData.setBeyonder(mob, fixedVariant.pathway, fixedVariant.sequence, true, true, true, false);
            allowBeyonderAbilities(mob);
            return;
        }
        float roll = mob.getRandom().nextFloat() * 100.0F;
        float cursor = 0.0F;
        for (Variant variant : chance.getOrDefault(id, List.of())) {
            cursor += variant.chance;
            if (roll < cursor) {
                BeyonderData.setBeyonder(mob, variant.pathway, variant.sequence, true, true, true, false);
                allowBeyonderAbilities(mob);
                return;
            }
        }
    }

    public static void allowBeyonderAbilities(Mob mob) {
        if (!hasGoal(mob, AbilityUseGoal.class)) mob.goalSelector.addGoal(4, new AbilityUseGoal(mob));
        if (mob instanceof PathfinderMob pathfinder && AbilityUseGoal.hasRangedOption(mob) && !hasGoal(mob, BeyonderCombatGoal.class)) {
            mob.goalSelector.removeAllGoals(goal -> goal instanceof MeleeAttackGoal);
            mob.goalSelector.addGoal(3, new BeyonderCombatGoal(pathfinder, 1.0D));
        }
        retaliate(mob);
    }

    private boolean outsideSavezone(Mob mob) {
        return zone(mob) == Zone.OUT;
    }

    public static boolean playableMythicalCreatures() {
        return ALLOW_PLAYABLE_MYTHICAL_CREATURES.get();
    }

    public static boolean savezoneActive(Level level) {
        return SAVEZONE.get() && !emptyWorld(level)
                && (level.dimension() == Level.OVERWORLD || level.dimension() == Level.NETHER || level.dimension() == Level.END);
    }

    private static boolean emptyWorld(Level level) {
        return level instanceof ServerLevel server && server.getChunkSource().getGenerator() instanceof FlatLevelSource flat
                && flat.settings().getLayersInfo().stream().allMatch(layer -> layer.getBlockState().isAir());
    }

    public static int savezoneRadius() {
        return SAVEZONE_RADIUS.get();
    }

    public static boolean insideSavezone(LivingEntity entity) {
        return beyonderMobConfig.zone(entity) == Zone.IN;
    }

    private Zone zone(LivingEntity entity) {
        if (!SAVEZONE.get() || !(entity.level() instanceof ServerLevel level)) return Zone.NONE;
        if (level.dimension() != Level.OVERWORLD && level.dimension() != Level.NETHER && level.dimension() != Level.END) return Zone.NONE;
        BlockPos spawn = level.getSharedSpawnPos();
        double dx = entity.getX() - (spawn.getX() + 0.5);
        double dz = entity.getZ() - (spawn.getZ() + 0.5);
        double radius = SAVEZONE_RADIUS.get();
        return Math.max(Math.abs(dx), Math.abs(dz)) > radius ? Zone.OUT : Zone.IN;
    }

    private static void showLeave(ServerPlayer player) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.translatable("lotmcraft.savezone.left.subtitle").withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC)));
        player.connection.send(new ClientboundSetTitleTextPacket(
                Component.translatable("lotmcraft.savezone.left").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)));
    }

    private enum Zone { IN, OUT, NONE }

    private boolean assignSavezone(Mob mob) {
        if (mob.getRandom().nextDouble() * 100.0 >= SAVEZONE_CHANCE.get()) return false;
        String pathway = randomPathway(mob);
        if (pathway == null) return false;
        mob.getPersistentData().putBoolean("lotmcraft_beyonder_mob_rolled", true);
        mob.getPersistentData().putBoolean(AGGRO, true);
        BeyonderData.setBeyonder(mob, pathway, randomSequence(mob), true, true, true, false);
        allowBeyonderAbilities(mob);
        aggro(mob);
        return true;
    }

    private String randomPathway(Mob mob) {
        List<String> pool = new ArrayList<>();
        for (String pathway : BeyonderData.pathwayInfos.keySet()) {
            if (pathway(pathway) == null || blacklist.contains(pathway)) continue;
            pool.add(pathway);
        }
        if (pool.isEmpty()) return null;
        return pool.get(mob.getRandom().nextInt(pool.size()));
    }

    private static int randomSequence(Mob mob) {
        int low = Math.min(SAVEZONE_MIN_SEQ.get(), SAVEZONE_MAX_SEQ.get());
        int high = Math.max(SAVEZONE_MIN_SEQ.get(), SAVEZONE_MAX_SEQ.get());
        return low + mob.getRandom().nextInt(high - low + 1);
    }

    private static void aggro(Mob mob) {
        if (!(mob instanceof PathfinderMob pathfinder)) return;
        mob.goalSelector.removeAllGoals(goal -> goal instanceof PanicGoal || goal instanceof AvoidEntityGoal);
        if (!hasTargetGoal(mob, HurtByTargetGoal.class)) pathfinder.targetSelector.addGoal(1, new HurtByTargetGoal(pathfinder));
        if (!hasTargetGoal(mob, NearestAttackableTargetGoal.class)) {
            pathfinder.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(pathfinder, Player.class, true));
        }
        if (hasGoal(mob, MeleeAttackGoal.class) || hasGoal(mob, RetaliateGoal.class)) return;
        if (mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)) {
            mob.goalSelector.addGoal(2, new MeleeAttackGoal(pathfinder, 1.2D, true));
        } else {
            mob.goalSelector.addGoal(2, new RetaliateGoal(pathfinder));
        }
    }

    private static void retaliate(Mob mob) {
        if (!(mob instanceof PathfinderMob pathfinder) || mob instanceof Monster || mob instanceof NeutralMob) return;
        if (hasTargetGoal(mob, HurtByTargetGoal.class)) return;
        mob.goalSelector.removeAllGoals(goal -> goal instanceof PanicGoal || goal instanceof AvoidEntityGoal);
        pathfinder.targetSelector.addGoal(1, new HurtByTargetGoal(pathfinder));
        if (hasGoal(mob, MeleeAttackGoal.class) || hasGoal(mob, RetaliateGoal.class)) return;
        if (mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)) {
            mob.goalSelector.addGoal(2, new MeleeAttackGoal(pathfinder, 1.2D, true));
        } else {
            mob.goalSelector.addGoal(2, new RetaliateGoal(pathfinder));
        }
    }

    private static boolean hasTargetGoal(Mob mob, Class<? extends Goal> type) {
        return mob.targetSelector.getAvailableGoals().stream().anyMatch(wrapped -> type.isInstance(wrapped.getGoal()));
    }

    private static final class RetaliateGoal extends Goal {
        private final PathfinderMob mob;
        private int cooldown;

        private RetaliateGoal(PathfinderMob mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = mob.getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null) return;
            mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            mob.getNavigation().moveTo(target, 1.2D);
            if (cooldown > 0) {
                cooldown--;
                return;
            }
            double reach = mob.getBbWidth() * 2.0F + target.getBbWidth();
            if (mob.distanceToSqr(target) > reach * reach) return;
            cooldown = 20;
            mob.swing(InteractionHand.MAIN_HAND);
            target.hurt(mob.damageSources().mobAttack(mob), 2.0F);
        }
    }

    private static boolean hasGoal(Mob mob, Class<? extends Goal> type) {
        return mob.goalSelector.getAvailableGoals().stream().anyMatch(wrapped -> type.isInstance(wrapped.getGoal()));
    }

    private static String[] split(String line) {
        String[] parts = line.split(",");
        for (int i = 0; i < parts.length; i++) parts[i] = parts[i].trim();
        return parts;
    }

    private static ResourceLocation id(String text) {
        return ResourceLocation.tryParse(text);
    }

    private static String pathway(String text) {
        if (!BeyonderData.pathwayInfos.containsKey(text) || text.equals("none") || text.equals("placeholder") || text.isEmpty()) return null;
        return text;
    }

    private static Integer sequence(String text) {
        try {
            int sequence = Integer.parseInt(text);
            return sequence >= 0 && sequence <= 9 ? sequence : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
