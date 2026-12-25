package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.acting.method.ActingDetectors;
import de.jakob.lotm.entity.custom.ability_entities.red_priest_pathway.HunterTrapEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class TrapAbility extends SelectableAbility {

    private static final int EXPLOSIVE = 0, SNARE = 1, POISON = 2;

    public TrapAbility(String id) {
        super(id, 6, "explosion");
        optimalDistance = 3.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 2, 3, 4, 5, 6, 7, 8));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(1200f, 455f, 260f, 160f, 150f, 84f, 64f, 62.5f, 16f, 14f));

        baseDamage = 5f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 9));
    }

    @Override
    protected float getSpiritualityCost() {
        return 10;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.trap_ability.explosive",
                "ability.lotmcraft.trap_ability.slowing",
                "ability.lotmcraft.trap_ability.poisonous"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        int seq = AbilityUtil.getSeqWithArt(entity, this);
        if (HunterTrapEntity.liveTraps(entity.getUUID()) >= maxTraps(seq)) {
            fail(entity, Component.translatable("ability.lotmcraft.trap_ability.out_of_traps"));
            return;
        }

        Item material = switch (selected) {
            case SNARE -> Items.STRING;
            case POISON -> Items.SPIDER_EYE;
            default -> Items.GUNPOWDER;
        };
        if (!consume(entity, material)) {
            fail(entity, Component.translatable("ability.lotmcraft.trap_ability.needs", new ItemStack(material).getHoverName()));
            return;
        }

        HunterTrapEntity.Kind kind = switch (selected) {
            case SNARE -> HunterTrapEntity.Kind.SNARE;
            case POISON -> HunterTrapEntity.Kind.POISON;
            default -> HunterTrapEntity.Kind.EXPLOSIVE;
        };
        HunterTrapEntity trap = new HunterTrapEntity(serverLevel, entity, kind, baseDamage, lifetime(seq));
        Vec3 pos = groundBelow(serverLevel, entity.position());
        trap.setPos(pos.x, pos.y, pos.z);
        serverLevel.addFreshEntity(trap);
        if (entity instanceof ServerPlayer sp && BeyonderData.isBeyonder(sp)) {
            ActingDetectors.event(sp, "trap_set", null);
        }

        serverLevel.playSound(null, BlockPos.containing(pos), kind == HunterTrapEntity.Kind.SNARE ? SoundEvents.TRIPWIRE_ATTACH : SoundEvents.CHAIN_PLACE,
                SoundSource.PLAYERS, 0.8f, 0.9f);
    }

    private static Vec3 groundBelow(ServerLevel level, Vec3 pos) {
        BlockPos at = BlockPos.containing(pos);
        for (int i = 0; i < 4; i++) {
            BlockPos below = at.below();
            if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
                double top = below.getY() + level.getBlockState(below).getCollisionShape(level, below).max(net.minecraft.core.Direction.Axis.Y);
                return new Vec3(pos.x, top, pos.z);
            }
            at = below;
        }
        return pos;
    }

    private void fail(LivingEntity entity, Component message) {
        AbilityUtil.sendActionBar(entity, message.copy().withColor(0xFFff124d));
        if (entity instanceof Player player) AbilityUtil.refund(player, this);
    }

    private static boolean consume(LivingEntity entity, Item material) {
        if (!(entity instanceof Player player) || player.hasInfiniteMaterials()) return true;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(material)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    private static int lifetime(int seq) {
        return 20 * (45 + 15 * (9 - Math.max(0, Math.min(9, seq))));
    }

    private static int maxTraps(int seq) {
        return switch (seq) {
            case 9 -> 3;
            case 8 -> 4;
            case 7 -> 5;
            case 6 -> 7;
            case 5 -> 8;
            case 4 -> 10;
            case 3 -> 11;
            case 2 -> 13;
            case 1 -> 14;
            default -> 15;
        };
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.within(entity, 8) || !NPCAI.chance(entity, 0.3f)) return -1;
        return npcPick(entity, EXPLOSIVE, SNARE, POISON);
    }
}
