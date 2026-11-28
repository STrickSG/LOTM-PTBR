package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class ArtificialLifeCreationAbility extends SelectableAbility {
    public static final String LIFE = "life", HUMAN = "human";
    public static final int MATERIALS_NEEDED = 5;

    private static final Map<Item, EntityType<?>> LOOT = new LinkedHashMap<>();
    private static final String[] NAMES = {"Adam", "Eve", "Abel", "Lilith", "Seth", "Enos", "Cain", "Ada", "Zillah", "Naamah",
            "Mara", "Ilsa", "Tobin", "Wren", "Hale", "Rue", "Clay", "Moss", "Fern", "Ash", "Rowan", "Linden", "Sorrel", "Bryony"};

    static {
        LOOT.put(Items.ROTTEN_FLESH, EntityType.ZOMBIE);
        LOOT.put(Items.BONE, EntityType.SKELETON);
        LOOT.put(Items.ARROW, EntityType.SKELETON);
        LOOT.put(Items.STRING, EntityType.SPIDER);
        LOOT.put(Items.SPIDER_EYE, EntityType.SPIDER);
        LOOT.put(Items.GUNPOWDER, EntityType.CREEPER);
        LOOT.put(Items.ENDER_PEARL, EntityType.ENDERMAN);
        LOOT.put(Items.BLAZE_ROD, EntityType.BLAZE);
        LOOT.put(Items.BREEZE_ROD, EntityType.BREEZE);
        LOOT.put(Items.GHAST_TEAR, EntityType.GHAST);
        LOOT.put(Items.SLIME_BALL, EntityType.SLIME);
        LOOT.put(Items.MAGMA_CREAM, EntityType.MAGMA_CUBE);
        LOOT.put(Items.PHANTOM_MEMBRANE, EntityType.PHANTOM);
        LOOT.put(Items.WITHER_SKELETON_SKULL, EntityType.WITHER_SKELETON);
        LOOT.put(Items.GOLD_NUGGET, EntityType.ZOMBIFIED_PIGLIN);
        LOOT.put(Items.SHULKER_SHELL, EntityType.SHULKER);
        LOOT.put(Items.PRISMARINE_SHARD, EntityType.GUARDIAN);
        LOOT.put(Items.PRISMARINE_CRYSTALS, EntityType.GUARDIAN);
        LOOT.put(Items.BEEF, EntityType.COW);
        LOOT.put(Items.LEATHER, EntityType.COW);
        LOOT.put(Items.PORKCHOP, EntityType.PIG);
        LOOT.put(Items.MUTTON, EntityType.SHEEP);
        LOOT.put(Items.CHICKEN, EntityType.CHICKEN);
        LOOT.put(Items.FEATHER, EntityType.CHICKEN);
        LOOT.put(Items.EGG, EntityType.CHICKEN);
        LOOT.put(Items.RABBIT, EntityType.RABBIT);
        LOOT.put(Items.RABBIT_HIDE, EntityType.RABBIT);
        LOOT.put(Items.INK_SAC, EntityType.SQUID);
        LOOT.put(Items.GLOW_INK_SAC, EntityType.GLOW_SQUID);
        LOOT.put(Items.COD, EntityType.COD);
        LOOT.put(Items.SALMON, EntityType.SALMON);
        LOOT.put(Items.PUFFERFISH, EntityType.PUFFERFISH);
        LOOT.put(Items.TROPICAL_FISH, EntityType.TROPICAL_FISH);
        LOOT.put(Items.TURTLE_SCUTE, EntityType.TURTLE);
        LOOT.put(Items.ARMADILLO_SCUTE, EntityType.ARMADILLO);
        LOOT.put(Items.HONEYCOMB, EntityType.BEE);
        LOOT.put(Items.SNOWBALL, EntityType.SNOW_GOLEM);
        LOOT.put(Items.IRON_INGOT, EntityType.IRON_GOLEM);
        LOOT.put(Items.NAUTILUS_SHELL, EntityType.DROWNED);
        LOOT.put(Items.GLOW_BERRIES, EntityType.FOX);
    }

    public ArtificialLifeCreationAbility(String id) {
        super(id, 6);
        hasOptimalDistance = false;
        canBeShared = false;
        canBeUsedByNPC = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(1800f, 1300f, 1000f, 800f, 600f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 600;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.artificial_life_creation.create_life", "ability.lotmcraft.artificial_life_creation.create_human"};
    }

    private static int lifeLimit(int seq) {
        return Math.max(4, 4 + (4 - seq) * 2);
    }

    private static int humanLimit(int seq) {
        return Math.max(2, 2 + (4 - seq));
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        boolean done = abilityIndex == 0 ? createLifeFromHand(serverLevel, entity, seq) : createHuman(serverLevel, entity, seq);
        if (!done && entity instanceof Player player) AbilityUtil.refund(player, this);
    }

    @Nullable
    public static EntityType<?> creatureOf(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.is(ItemTags.WOOL)) return EntityType.SHEEP;
        return LOOT.get(stack.getItem());
    }

    private boolean createLifeFromHand(ServerLevel level, LivingEntity entity, int seq) {
        ItemStack held = entity.getMainHandItem();
        EntityType<?> type = creatureOf(held);
        if (type == null) {
            MotherUtil.warn(entity, "ability.lotmcraft.artificial_life_creation.unknown_loot");
            return false;
        }
        boolean creative = entity instanceof Player player && player.getAbilities().instabuild;
        if (!creative && held.getCount() < MATERIALS_NEEDED) {
            MotherUtil.warn(entity, "ability.lotmcraft.artificial_life_creation.need_more", MATERIALS_NEEDED);
            return false;
        }
        if (MotherUtil.countServants(entity, LIFE) >= lifeLimit(seq)) {
            MotherUtil.warn(entity, "ability.lotmcraft.artificial_life_creation.limit", lifeLimit(seq));
            return false;
        }
        LivingEntity life = createLife(level, entity, type, spawnPoint(entity));
        if (life == null) return false;
        if (!creative) held.shrink(MATERIALS_NEEDED);
        MotherUtil.msg(entity, "ability.lotmcraft.artificial_life_creation.created", life.getType().getDescription());
        return true;
    }

    @Nullable
    public static LivingEntity createLife(ServerLevel level, LivingEntity creator, EntityType<?> type, Vec3 at) {
        Entity created = type.create(level);
        if (!(created instanceof LivingEntity life)) return null;
        life.moveTo(at.x, at.y, at.z, creator.getYRot() + 180, 0);
        if (life instanceof Mob mob)
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.MOB_SUMMONED, null);
        level.addFreshEntity(life);
        MotherUtil.makeServant(life, creator, LIFE);
        birth(level, life);
        return life;
    }

    private boolean createHuman(ServerLevel level, LivingEntity entity, int seq) {
        if (MotherUtil.countServants(entity, HUMAN) >= humanLimit(seq)) {
            MotherUtil.warn(entity, "ability.lotmcraft.artificial_life_creation.human_limit", humanLimit(seq));
            return false;
        }
        Vec3 at = spawnPoint(entity);
        BeyonderNPCEntity human = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, false, BeyonderNPCEntity.getRandomBeyonderSkin(), "none", -1, false, false);
        human.moveTo(at.x, at.y, at.z, entity.getYRot() + 180, 0);

        CompoundTag tag = new CompoundTag();
        human.saveWithoutId(tag);
        tag.putString("Pathway", "none");
        tag.putInt("Sequence", -1);
        human.load(tag);
        human.setShouldDrop(false);
        human.setCustomName(Component.literal(NAMES[level.getRandom().nextInt(NAMES.length)]));
        human.setCustomNameVisible(true);

        level.addFreshEntity(human);
        BeyonderData.clearBeyonderData(human);
        MotherUtil.makeServant(human, entity, HUMAN);
        birth(level, human);
        MotherUtil.msg(entity, "ability.lotmcraft.artificial_life_creation.human_created", human.getCustomName());
        return true;
    }

    private static Vec3 spawnPoint(LivingEntity entity) {
        Vec3 ahead = entity.position().add(entity.getLookAngle().multiply(1, 0, 1).normalize().scale(2));
        BlockPos pos = BlockPos.containing(ahead);
        Level level = entity.level();
        for (int i = 0; i < 4 && level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty(); i++) pos = pos.below();
        for (int i = 0; i < 4 && !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty(); i++) pos = pos.above();
        return Vec3.atBottomCenterOf(pos);
    }

    private static void birth(ServerLevel level, LivingEntity life) {
        FxHandler.play(level, "artificial_life", life.position().add(0, 0.05, 0), Math.max(0.6, life.getBbHeight() / 1.8));
        level.playSound(null, life.blockPosition(), SoundEvents.SNIFFER_EGG_HATCH, SoundSource.PLAYERS, 1.2f, 0.7f);
        level.playSound(null, life.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 0.6f);
    }
}
