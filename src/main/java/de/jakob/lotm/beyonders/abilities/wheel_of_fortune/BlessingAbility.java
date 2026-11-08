package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.events.LuckHandler;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenBlessingMenuPacket;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import static de.jakob.lotm.events.LuckHandler.capForSequence;

public class BlessingAbility extends SelectableAbility {
    private static final String CONFIG = "lotm_blessing";
    public static final int KIND_COUNT = 6;
    private static final int[] PEOPLE = {3, 2};
    private static final int[] RECIPE = {9, 8, 7, 6, 5, 4, 3, 2, 1};
    private static final int[] MONEY = {9, 8, 7, 6, 5};
    private static final int[] CRAFT = {9, 8, 7, 6, 5, 4, 3, 2};
    private static final DustParticleOptions dust = new DustParticleOptions(
            new Vector3f(192 / 255f, 246 / 255f, 252 / 255f),
            1.75f
    );

    public BlessingAbility(String id) {
        super(id, 4, "cleansing");

        canBeUsedByNPC = false;
        postsUsedAbilityEventManually = true;
        interactionRadius = 2;
        canBeShared = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(8500f, 5000f, 3500f, 2350f, 2275f));

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(2, 2, 3, 3, 4));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 4));
    }

    @Override
    public float getSpiritualityCost() {
        return 750;
    }

    public static int best(int casterSequence) {
        return casterSequence + 1;
    }

    public static int[] sequences(int kind, int casterSequence) {
        int[] all = switch (kind) {
            case LuckHandler.GIFT_POUNDS, LuckHandler.GIFT_VALUABLES -> MONEY;
            case LuckHandler.GIFT_CHARACTERISTIC, LuckHandler.GIFT_SUPPLEMENTARY -> CRAFT;
            case LuckHandler.GIFT_RECIPE -> RECIPE;
            case LuckHandler.GIFT_BEYONDER -> PEOPLE;
            default -> new int[0];
        };
        int strongest = kind == LuckHandler.GIFT_CHARACTERISTIC
                ? Math.max(4, best(casterSequence))
                : best(casterSequence);
        int count = 0;
        for (int value : all) if (value >= strongest) count++;
        int[] kept = new int[count];
        int index = 0;
        for (int value : all) if (value >= strongest) kept[index++] = value;
        return kept;
    }

    public static boolean allowed(int kind, int sequence, int casterSequence) {
        for (int value : sequences(kind, casterSequence)) {
            if (value == sequence) return true;
        }
        return false;
    }

    public static String kindKey(int kind) {
        return switch (kind) {
            case LuckHandler.GIFT_POUNDS -> "ability.lotmcraft.blessing.kind.pounds";
            case LuckHandler.GIFT_VALUABLES -> "ability.lotmcraft.blessing.kind.valuables";
            case LuckHandler.GIFT_CHARACTERISTIC -> "ability.lotmcraft.blessing.kind.characteristic";
            case LuckHandler.GIFT_RECIPE -> "ability.lotmcraft.blessing.kind.recipe";
            case LuckHandler.GIFT_SUPPLEMENTARY -> "ability.lotmcraft.blessing.kind.supplementary";
            case LuckHandler.GIFT_BEYONDER -> "ability.lotmcraft.blessing.kind.beyonder";
            default -> "gui.lotmcraft.blessing.set";
        };
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.blessing.share",
                "ability.lotmcraft.blessing.group",
                "ability.lotmcraft.blessing.cleanse",
                "ability.lotmcraft.blessing.apply"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        switch (selectedAbility) {
            case 0 -> share(serverLevel, player, false, look(player));
            case 1 -> share(serverLevel, player, true, look(player));
            case 2 -> cleanse(serverLevel, player, look(player));
            case 3 -> PacketHandler.sendToPlayer(player, menu(player));
            default -> {
            }
        }
    }

    public void saveConfig(ServerPlayer player, int kind, int sequence) {
        if (!allowed(kind, sequence, casterSequence(player))) return;
        CompoundTag tag = new CompoundTag();
        tag.putInt("kind", kind);
        tag.putInt("sequence", sequence);
        player.getPersistentData().put(CONFIG, tag);
    }

    public static int luckCost(int sequence, int casterSequence) {
        if (casterSequence <= 0) return 0;
        int pool = capForSequence(casterSequence);
        if (pool <= 0) return 0;
        int strong = strongestOffered(casterSequence);
        int weak = weakestOffered(casterSequence);
        if (strong == Integer.MAX_VALUE || sequence <= strong) return pool;
        int span = weak - strong + 1;
        int steps = weak - sequence + 1;
        int cost = pool * steps / span;
        return cost <= 0 ? 1 : cost;
    }

    public static int strongestOffered(int casterSequence) {
        int strong = Integer.MAX_VALUE;
        for (int kind = LuckHandler.GIFT_POUNDS; kind < KIND_COUNT; kind++) {
            for (int value : sequences(kind, casterSequence)) strong = Math.min(strong, value);
        }
        return strong;
    }

    private static int weakestOffered(int casterSequence) {
        int weak = 0;
        for (int kind = LuckHandler.GIFT_POUNDS; kind < KIND_COUNT; kind++) {
            for (int value : sequences(kind, casterSequence)) weak = Math.max(weak, value);
        }
        return weak;
    }

    public void applyFromWheel(ServerPlayer player, int kind, int sequence, int amount, String pathway) {
        int caster = casterSequence(player);
        if (kind < LuckHandler.GIFT_POUNDS || kind >= KIND_COUNT) return;
        if (!allowed(kind, sequence, caster)) return;
        boolean named = kind == LuckHandler.GIFT_CHARACTERISTIC || kind == LuckHandler.GIFT_BEYONDER;
        if (named && !known(pathway)) return;
        if (kind == LuckHandler.GIFT_BEYONDER && !BeyonderData.implementedPathways.contains(pathway)) return;
        int luck = player.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck();
        int cost = luckCost(sequence, caster);
        if (cost > 0 && luck < cost) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.blessing.full_luck", cost).withColor(0xFFc0f6fc));
            return;
        }
        ServerLevel level = player.serverLevel();
        LivingEntity looked = look(player);
        saveConfig(player, kind, sequence);
        boolean chosen = caster <= 0;
        grant(level, player, looked == null ? player : looked, kind, chosen ? amount : 1, chosen, named ? pathway : "", sequence);
        if (cost <= 0) return;
        if (cost >= luck) AbilityUtil.setTargetLuck(player, player, 0);
        else AbilityUtil.addTargetLuck(player, player, -cost);
    }

    private void grant(ServerLevel level, LivingEntity caster, LivingEntity target, int kind, int amount, boolean chosen, String pathway, int sequence) {
        show(level, target);
        if (chosen || kind != LuckHandler.GIFT_POUNDS) LuckHandler.grantChosen(level, target, kind, amount, pathway, sequence, false);
        else LuckHandler.grantSelected(level, target, kind, sequence);
        posted(level, caster, target);
        AbilityUtil.sendActionBar(caster, Component.translatable(
                "ability.lotmcraft.blessing.given",
                Component.translatable("ability.lotmcraft.blessing.picked", Component.translatable(kindKey(kind)), sequence)
        ).withColor(0xFFc0f6fc));
    }

    private LivingEntity look(LivingEntity entity) {
        return AbilityUtil.getTargetEntity(entity, reach(entity), 2, true, true);
    }

    private int reach(LivingEntity entity) {
        int sequence = BeyonderData.getSequence(entity);
        return (int) (Math.clamp(1L << Math.max(0, 9 - sequence), 10, 200) * multiplier(entity));
    }

    private static CompoundTag config(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(CONFIG, Tag.TAG_COMPOUND)) return new CompoundTag();
        return data.getCompound(CONFIG);
    }

    private int casterSequence(LivingEntity entity) {
        return AbilityUtil.getSeqWithArt(entity, this);
    }

    private OpenBlessingMenuPacket menu(ServerPlayer player) {
        int caster = casterSequence(player);
        int kind = storedKind(player);
        if (sequences(kind, caster).length == 0) {
            for (int i = 0; i < KIND_COUNT; i++) {
                if (sequences(i, caster).length > 0) {
                    kind = i;
                    break;
                }
            }
        }
        int[] options = sequences(kind, caster);
        int sequence = storedSequence(player);
        boolean found = false;
        for (int value : options) {
            if (value == sequence) found = true;
        }
        if (!found && options.length > 0) sequence = options[options.length - 1];
        int luck = player.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck();
        return new OpenBlessingMenuPacket(kind, sequence, caster, Math.max(0, luck));
    }

    private static int storedKind(ServerPlayer player) {
        CompoundTag tag = config(player);
        int kind = tag.contains("kind") ? tag.getInt("kind") : LuckHandler.GIFT_POUNDS;
        return kind >= 0 && kind < KIND_COUNT ? kind : LuckHandler.GIFT_POUNDS;
    }

    private static int storedSequence(ServerPlayer player) {
        CompoundTag tag = config(player);
        return tag.contains("sequence") ? tag.getInt("sequence") : 9;
    }

    private void share(ServerLevel level, LivingEntity entity, boolean group, LivingEntity looked) {
        int luck = entity.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck();
        int share = luck / 2;
        if (share <= 0) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.blessing.no_luck").withColor(0xFFc0f6fc));
            return;
        }
        List<LivingEntity> targets = group ? groupTargets(level, entity) : single(looked);
        if (targets.isEmpty()) {
            AbilityUtil.sendActionBar(entity, Component.translatable(group
                    ? "ability.lotmcraft.blessing.none"
                    : "ability.lotmcraft.misfortune_gifting.no_target").withColor(0xFFc0f6fc));
            return;
        }
        int each = share / targets.size();
        int extra = share % targets.size();
        AbilityUtil.addTargetLuck(entity, entity, -share);
        for (int i = 0; i < targets.size(); i++) {
            int given = each + (i < extra ? 1 : 0);
            LivingEntity target = targets.get(i);
            show(level, target);
            AbilityUtil.addTargetLuckWithMax(entity, target, given, capForSequence(BeyonderData.getSequence(entity)));
        }
        posted(level, entity, targets.get(0));
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.blessing.shared").withColor(0xFFc0f6fc));
    }

    private void cleanse(ServerLevel level, LivingEntity entity, LivingEntity target) {
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.misfortune_gifting.no_target").withColor(0xFFc0f6fc));
            return;
        }
        int luck = target.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck();
        if (luck >= 0) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.blessing.clear_none").withColor(0xFFc0f6fc));
            return;
        }
        int cost = -luck;
        int held = entity.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck();
        if (held < cost) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.blessing.full_luck", cost).withColor(0xFFc0f6fc));
            return;
        }
        AbilityUtil.addTargetLuck(entity, entity, -cost);
        show(level, target);
        AbilityUtil.setTargetLuck(entity, target, 0);
        posted(level, entity, target);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.blessing.cleared").withColor(0xFFc0f6fc));
    }

    private static boolean known(String pathway) {
        return pathway != null && !pathway.isEmpty() && !pathway.equals("none") && !pathway.equals("placeholder")
                && BeyonderData.pathwayInfos.containsKey(pathway);
    }

    private List<LivingEntity> single(LivingEntity target) {
        List<LivingEntity> targets = new ArrayList<>();
        if (target != null) targets.add(target);
        return targets;
    }

    private List<LivingEntity> groupTargets(ServerLevel level, LivingEntity entity) {
        List<LivingEntity> targets = new ArrayList<>();
        for (LivingEntity targetentity : AbilityUtil.getNearbyEntities(entity, level, entity.position(), 12, false, true)) {
            if (targetentity instanceof Player && AllyUtil.areAllies(entity, targetentity)) targets.add(targetentity);
        }
        return targets;
    }

    private void show(ServerLevel level, LivingEntity target) {
        EffectManager.playEffect(EffectIds.BLESSING, target.getX(), target.getY(), target.getZ(), level);
        double eyeHeight = target.getEyeHeight();
        ParticleUtil.spawnParticles(level, dust, target.position().add(0, eyeHeight / 2, 0), 120, .3, eyeHeight / 2, .3, 0);
    }

    private void posted(ServerLevel level, LivingEntity entity, LivingEntity target) {
        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(level, target.position(), entity, target, this, interactionFlags, interactionRadius, interactionCacheTicks));
    }
}
