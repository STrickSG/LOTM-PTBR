package de.jakob.lotm.beyonders.abilities.hanged_man.passives;

import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.FleshServantEntity;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class FleshBloodImmortalityAbility extends PassiveAbility {

    private static final double RANGE = 16;
    private static final int REBUILD = 100;
    public static final Set<Item> MEAT = Set.of(Items.BEEF, Items.PORKCHOP, Items.MUTTON, Items.CHICKEN, Items.RABBIT, Items.ROTTEN_FLESH,
            Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_MUTTON, Items.COOKED_CHICKEN);

    public FleshBloodImmortalityAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 3));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @Nullable
    private static Entity findSource(ServerLevel level, LivingEntity entity) {
        Entity best = null;
        double bestDist = RANGE * RANGE;
        for (Entity other : level.getEntities(entity, entity.getBoundingBox().inflate(RANGE))) {
            boolean flesh = other instanceof ItemEntity item ? MEAT.contains(item.getItem().getItem())
                    : other instanceof FleshServantEntity || (other instanceof LivingEntity living && living.isAlive()
                    && !(living instanceof Player) && !living.isInvertedHealAndHarm());
            if (!flesh) continue;
            double dist = other.distanceToSqr(entity);
            if (dist < bestDist) {
                bestDist = dist;
                best = other;
            }
        }
        return best;
    }

    public static boolean tryRebuild(ServerLevel level, LivingEntity entity, DamageSource source) {
        if (!(entity instanceof ServerPlayer player) || !HangedManUtil.isHangedMan(player, 3)) return false;
        HangedManComponent data = HangedManUtil.data(player);
        if (source.is(ModDamageTypes.SOUL) || level.getGameTime() - data.getLastCullHit() < 20) return false;
        if (data.getForm() != HangedManComponent.FORM_NORMAL) return false;
        if (data.getFleshReserve() < 50 * HangedManUtil.costMultiplier(HangedManUtil.seq(player)) || findSource(level, player) == null) return false;

        data.consumeFleshReserve(50 * HangedManUtil.costMultiplier(HangedManUtil.seq(player)));
        data.setForm(HangedManComponent.FORM_REBUILDING);
        data.sync(player);
        player.setHealth(1f);
        Vec3 fallPos = player.position();
        FxHandler.play(level, "blood_melt", fallPos, FxHandler.bodyScale(player));
        level.playSound(null, player.blockPosition(), SoundEvents.SLIME_DEATH, SoundSource.PLAYERS, 1.5f, 0.3f);
        ServerScheduler.scheduleForDuration(0, 1, REBUILD, () -> {
            if (!player.isAlive()) return;
            player.teleportTo(fallPos.x, fallPos.y, fallPos.z);
            player.setDeltaMovement(Vec3.ZERO);
        }, () -> finish(level, player, fallPos), level);
        return true;
    }

    private static void finish(ServerLevel level, ServerPlayer player, Vec3 fallPos) {
        HangedManComponent data = HangedManUtil.data(player);
        Entity source = findSource(level, player);
        Vec3 at = source != null ? source.position() : fallPos;
        if (source instanceof ItemEntity item) {
            item.getItem().shrink(1);
            if (item.getItem().isEmpty()) item.discard();
        } else if (source instanceof LivingEntity living) {
            FxHandler.play(level, "blood_melt", living.position(), Math.max(0.6, living.getBbHeight() / 1.8));
            living.discard();
        }
        player.teleportTo(at.x, at.y, at.z);
        data.setForm(HangedManComponent.FORM_NORMAL);
        data.sync(player);
        player.setHealth(Math.max(1f, player.getMaxHealth() * (source != null ? 0.5f : 0.1f)));
        FxHandler.play(level, "flesh_revive", at, FxHandler.bodyScale(player));
        level.playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 2f, 0.3f);
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2f, 0.5f);
    }
}
