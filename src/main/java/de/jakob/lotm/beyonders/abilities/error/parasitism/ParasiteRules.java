package de.jakob.lotm.beyonders.abilities.error.parasitism;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.EntityControllingComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.entity.custom.AvatarEntity;
import de.jakob.lotm.entity.custom.ability_entities.ControlBodyDouble;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.Tags;

public final class ParasiteRules {

    private ParasiteRules() {
    }

    public static final int TRANSFORM_TICKS = 45 * 20;
    public static final double MAIN_RANGE = 6;
    public static final float SIPHON_COST = 0.25f;
    public static final int SIPHON_COOLDOWN = 20 * 20;
    public static final int FAIL_COOLDOWN = 8 * 20;
    public static final int EJECT_COOLDOWN = 30 * 20;
    public static final float MAIN_SPIRITUALITY = 900f;
    public static final float WORM_SPIRITUALITY = 1200f;

    public static int sequenceOf(LivingEntity entity) {
        return BeyonderData.isBeyonder(entity) ? BeyonderData.getSequence(entity) : LOTMCraft.NON_BEYONDER_SEQ;
    }

    public static boolean immune(int parasiteSeq, int targetSeq) {
        if (parasiteSeq >= 3 && targetSeq <= 2) return true;      // angels shrug off Sequence 3 and 4
        if (targetSeq == 0 && parasiteSeq > 0) return true;       // only a true god reaches a god
        return targetSeq < parasiteSeq - 1;                       // two or more sequences above
    }

    public static float entryChance(int parasiteSeq, int targetSeq, boolean worm) {
        if (immune(parasiteSeq, targetSeq)) return 0f;
        int gap = targetSeq - parasiteSeq;
        float chance;
        if (gap >= 3) chance = 0.95f;
        else if (gap == 2) chance = 0.85f;
        else if (gap == 1) chance = 0.65f;
        else if (gap == 0) chance = 0.35f;
        else chance = 0.12f;
        if (worm && parasiteSeq <= 2) chance += 0.15f;           // Sequence 2 worms bite deeper
        return Math.min(0.98f, chance);
    }

    public static float struggleChance(int parasiteSeq, int hostSeq) {
        int gap = hostSeq - parasiteSeq;
        if (gap >= 1) return 0f;
        if (gap == 0) return 0.015f;                             // roughly a coin flip over 45 seconds
        return 0.04f;                                            // a stronger host wins about 5 times in 6
    }

    public static int wormRange(int seq) {
        return 24 + Math.max(0, 4 - seq) * 8;
    }

    public static int maxAvatars(int seq) {
        return switch (seq) {
            case 4 -> 40;
            case 3 -> 100;
            case 2 -> 250;
            case 1 -> 500;
            default -> seq <= 0 ? 1024 : 0;
        };
    }

    public static int inventoryRange(int seq) {
        return switch (seq) {
            case 4 -> 100;
            case 3 -> 250;
            case 2 -> 600;
            case 1 -> 1500;
            default -> seq <= 0 ? -1 : 0;
        };
    }

    public static boolean avatarsUnlocked(Player player) {
        if (!BeyonderData.isBeyonder(player)) return false;
        return avatarsUnlocked(player, BeyonderData.getSequence(player));
    }

    public static boolean avatarsUnlocked(Player player, int seq) {
        if (seq <= 3) return true;
        return seq == 4 && seq == BeyonderData.getSequence(player) && BeyonderData.getDigestionProgress(player) >= 0.999f;
    }

    public static boolean isAnimal(LivingEntity entity) {
        return entity instanceof Animal || entity instanceof WaterAnimal || entity instanceof AmbientCreature;
    }

    public enum Refusal {
        NONE, INVALID, ALREADY_HOST, IMMUNE, BUSY
    }

    public static Refusal check(LivingEntity parasite, LivingEntity target) {
        if (target == null || target == parasite || !target.isAlive() || target.isRemoved()) return Refusal.INVALID;
        if (target.getType().is(Tags.EntityTypes.BOSSES)) return Refusal.IMMUNE;
        if (target instanceof ControlBodyDouble || target instanceof AvatarEntity) return Refusal.INVALID;
        if (!(target instanceof Mob) && !(target instanceof Player)) return Refusal.INVALID;
        if (ParasiteApi.hostData(target) != null) return Refusal.ALREADY_HOST;

        if (target instanceof Player player) {
            if (player.isCreative() || player.isSpectator()) return Refusal.INVALID;
            if (ParasiteApi.state(player).isHidden() || ParasiteApi.state(player).isSpectating()) return Refusal.INVALID;
            if (target instanceof ServerPlayer serverPlayer) {
                EntityControllingComponent control = serverPlayer.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);
                if (control.isControlling() || control.isControlled()) return Refusal.BUSY;
            }
        }
        if (immune(sequenceOf(parasite), sequenceOf(target))) return Refusal.IMMUNE;
        return Refusal.NONE;
    }
}
