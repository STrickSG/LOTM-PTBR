package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.UUID;

public final class MotherUtil {
    public static final int COLOR = 0x8abd93;
    public static final int COLOR_WARN = 0xd9826b;

    public static final String SERVANT_KIND = "lotm_mother_servant";

    private MotherUtil() {
    }

    private static final int COMBAT_WINDOW = 20 * 10;

    /** Hurt by, or hurting, another living thing within the last ten seconds. */
    public static boolean inCombat(LivingEntity entity) {
        int now = entity.tickCount;
        boolean hurt = entity.getLastHurtByMob() != null && now - entity.getLastHurtByMobTimestamp() < COMBAT_WINDOW;
        boolean hit = entity.getLastHurtMob() != null && now - entity.getLastHurtMobTimestamp() < COMBAT_WINDOW;
        return hurt || hit;
    }

    public static void msg(LivingEntity entity, String key, Object... args) {
        AbilityUtil.sendActionBar(entity, Component.translatable(key, args).withColor(COLOR));
    }

    public static void warn(LivingEntity entity, String key, Object... args) {
        AbilityUtil.sendActionBar(entity, Component.translatable(key, args).withColor(COLOR_WARN));
    }

    public static boolean isSoil(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL)
                || state.is(Blocks.SUSPICIOUS_GRAVEL) || state.is(Blocks.SUSPICIOUS_SAND)
                || state.is(Blocks.FARMLAND) || state.is(Blocks.DIRT_PATH) || state.is(Blocks.CLAY)
                || state.is(Blocks.SOUL_SAND) || state.is(Blocks.SOUL_SOIL) || state.is(Blocks.SNOW_BLOCK)
                || state.is(Blocks.PACKED_MUD) || state.is(Blocks.MUDDY_MANGROVE_ROOTS);
    }

    public static boolean isPlant(BlockState state) {
        return state.is(BlockTags.CROPS) || state.is(BlockTags.FLOWERS) || state.is(BlockTags.LEAVES)
                || state.is(BlockTags.SAPLINGS) || state.is(BlockTags.LOGS) || state.is(BlockTags.REPLACEABLE_BY_TREES)
                || state.is(Blocks.SUGAR_CANE) || state.is(Blocks.CACTUS) || state.is(Blocks.BAMBOO)
                || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN)
                || state.is(Blocks.COCOA) || state.is(Blocks.NETHER_WART) || state.is(Blocks.VINE)
                || state.is(Blocks.BROWN_MUSHROOM) || state.is(Blocks.RED_MUSHROOM)
                || state.is(Blocks.BROWN_MUSHROOM_BLOCK) || state.is(Blocks.RED_MUSHROOM_BLOCK) || state.is(Blocks.MUSHROOM_STEM);
    }

    public static boolean isBoss(LivingEntity entity) {
        return entity instanceof EnderDragon || entity instanceof WitherBoss || entity instanceof Warden;
    }

    public static boolean isHumanoid(LivingEntity entity) {
        return entity instanceof Player || entity instanceof BeyonderNPCEntity || entity instanceof AbstractVillager
                || entity instanceof AbstractIllager || entity instanceof Witch || entity instanceof AbstractPiglin;
    }

    public static boolean ownedBySomeoneElse(LivingEntity target, LivingEntity caster) {
        UUID controller = SubordinateUtils.getControllerUUID(target);
        if (controller != null && !controller.equals(caster.getUUID())) return true;
        var marionette = target.getData(ModAttachments.MARIONETTE_COMPONENT.get());
        if (marionette.isMarionette() && !caster.getStringUUID().equals(marionette.getControllerUUID())) return true;
        if (target instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null && !ownable.getOwnerUUID().equals(caster.getUUID()))
            return true;
        return target.getPersistentData().hasUUID("PuppetSummonOwner") && !target.getPersistentData().getUUID("PuppetSummonOwner").equals(caster.getUUID());
    }

    public static boolean makeServant(LivingEntity servant, LivingEntity controller, String kind) {
        if (!SubordinateUtils.turnEntityIntoSubordinate(servant, controller)) return false;
        servant.getPersistentData().putString(SERVANT_KIND, kind);
        return true;
    }

    public static List<LivingEntity> servants(LivingEntity controller, String kind) {
        return SubordinateUtils.getLoadedSubordinates(controller).stream()
                .filter(e -> kind.equals(e.getPersistentData().getString(SERVANT_KIND)))
                .toList();
    }

    public static int countServants(LivingEntity controller, String kind) {
        return servants(controller, kind).size();
    }

    public static void addVisibleEffect(LivingEntity entity, MobEffectInstance instance) {
        entity.addEffect(instance);
        if (entity.level() instanceof ServerLevel level) {
            MobEffectInstance applied = entity.getEffect(instance.getEffect());
            if (applied != null)
                level.getChunkSource().broadcast(entity, new ClientboundUpdateMobEffectPacket(entity.getId(), applied, false));
        }
    }

    public static void removeVisibleEffect(LivingEntity entity, Holder<MobEffect> effect) {
        if (!entity.hasEffect(effect)) return;
        entity.removeEffect(effect);
        if (entity.level() instanceof ServerLevel level)
            level.getChunkSource().broadcast(entity, new ClientboundRemoveMobEffectPacket(entity.getId(), effect));
    }

    public static int clampSeq(int seq) {
        return Math.max(0, Math.min(9, seq));
    }
}
