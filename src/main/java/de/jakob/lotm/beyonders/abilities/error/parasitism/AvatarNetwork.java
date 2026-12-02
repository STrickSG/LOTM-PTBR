package de.jakob.lotm.beyonders.abilities.error.parasitism;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.error.handler.ErrorUtil;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public final class AvatarNetwork {

    public static final String KEY = "parasite_network";

    private AvatarNetwork() {
    }

    private static boolean has(ServerPlayer player, String abilityId) {
        Ability ability = LOTMCraft.abilityHandler.getById(abilityId);
        return ability != null && ability.hasAbility(player, false);
    }

    public static boolean mayUse(ServerPlayer player) {
        return (has(player, "host_controlling_ability") || has(player, "avatar_creation_ability"))
                && ParasiteRules.avatarsUnlocked(player);
    }

    public static void open(ServerPlayer player) {
        if (!mayUse(player)) {
            ParasiteManager.bar(player, "ability.lotmcraft.parasitism.not_digested", ParasiteManager.WARN_COLOR);
            return;
        }
        AvatarManager.pruneLost(player);
        ErrorUtil.send(player, KEY, snapshot(player));
    }

    private static CompoundTag snapshot(ServerPlayer player) {
        ParasiteState state = ParasiteManager.state(player);
        int seq = BeyonderData.getSequence(player);
        CompoundTag root = new CompoundTag();
        root.putInt("max", ParasiteRules.maxAvatars(seq));
        root.putInt("invRange", ParasiteRules.inventoryRange(seq));
        root.putInt("wormChar", state.wormCharSeq);
        root.putBoolean("spectating", state.isSpectating());
        root.putBoolean("controlling", state.isControlling());

        ListTag chars = new ListTag();
        for (int s : AvatarManager.characteristicOptions(player)) {
            CompoundTag tag = new CompoundTag();
            tag.putInt("seq", s);
            tag.putInt("stacks", BeyonderData.getCharStack(player, s));
            tag.putString("pathway", AvatarManager.pathwayAtSequence(player, s));
            chars.add(tag);
        }
        root.put("chars", chars);

        // distances are measured from the real body, not from wherever the owner is looking through
        Vec3 origin = state.isSpectating() ? new Vec3(state.retX, state.retY, state.retZ) : player.position();
        String originDim = state.isSpectating() ? state.retDim : player.level().dimension().location().toString();

        ListTag avatars = new ListTag();
        AvatarRegistry registry = AvatarRegistry.get(player.server);
        for (AvatarRegistry.Record record : registry.of(player.getUUID())) {
            LivingEntity body = AvatarManager.findBody(player.server, record);
            ParasiteHostData data = body == null ? null : ParasiteApi.hostData(body);
            boolean controlled = record.id.equals(state.controlling);

            CompoundTag tag = new CompoundTag();
            tag.putUUID("id", record.id);
            tag.putString("name", record.name);
            tag.putString("type", record.typeKey);
            tag.putString("stage", record.stage.name());
            tag.putFloat("progress", data != null && data.stage == ParasiteStage.TRANSFORMING
                    ? 1f - Math.max(0, data.transformTicks) / (float) ParasiteRules.TRANSFORM_TICKS : record.progress);
            tag.putString("dim", record.dim);
            tag.putInt("x", (int) Math.floor(record.x));
            tag.putInt("y", (int) Math.floor(record.y));
            tag.putInt("z", (int) Math.floor(record.z));
            boolean sameDim = record.dim.equals(originDim);
            double distance = sameDim ? origin.distanceTo(new Vec3(record.x, record.y, record.z)) : -1;
            tag.putInt("dist", (int) Math.round(distance));
            tag.putInt("charSeq", record.charSeq);
            tag.putString("charPathway", record.charPathway);
            tag.putInt("hostSeq", record.hostSeq);
            tag.putString("hostPathway", record.hostPathway);
            tag.putString("movement", record.movement.name());
            tag.putString("stance", record.stance.name());
            tag.putBoolean("loaded", body != null || controlled);
            tag.putBoolean("controlled", controlled);
            tag.putBoolean("spectated", record.id.equals(state.spectating));
            tag.putBoolean("pending", record.pendingDeepen);
            int range = ParasiteRules.inventoryRange(seq);
            tag.putBoolean("inRange", range < 0 || (sameDim && distance >= 0 && distance <= range));
            if (body != null) {
                tag.putFloat("health", body.getHealth());
                tag.putFloat("maxHealth", body.getMaxHealth());
            }
            avatars.add(tag);
        }
        root.put("avatars", avatars);
        return root;
    }

    /** Runs a menu button. Keys start with "parasite_". */
    public static void handle(ServerPlayer player, String key, CompoundTag data) {
        if (key.equals("parasite_return")) {
            AvatarManager.returnToBody(player);
            return;
        }
        if (!mayUse(player)) return;

        UUID id = data.hasUUID("id") ? data.getUUID("id") : null;
        boolean refresh = true;
        switch (key) {
            case "parasite_open" -> {
            }
            case "parasite_char" -> {
                int seq = data.getInt("seq");
                List<Integer> options = AvatarManager.characteristicOptions(player);
                ParasiteManager.state(player).wormCharSeq = options.contains(seq) ? seq : -1;
                ParasiteManager.sync(player);
            }
            case "parasite_locate" -> {
                if (id != null) AvatarManager.locate(player, id);
                refresh = false;
            }
            case "parasite_spectate" -> {
                if (id != null) AvatarManager.spectate(player, id);
                refresh = false;
            }
            case "parasite_control" -> {
                if (id != null) AvatarManager.control(player, id);
                refresh = false;
            }
            case "parasite_deepen" -> {
                if (id != null) AvatarManager.deepen(player, id);
            }
            case "parasite_follow" -> {
                if (id != null) AvatarManager.setMovement(player, id, ParasiteStage.Movement.FOLLOW, null);
            }
            case "parasite_stay" -> {
                if (id != null) AvatarManager.setMovement(player, id, ParasiteStage.Movement.STAY, null);
            }
            case "parasite_move" -> {
                BlockPos target = lookTarget(player);
                if (id != null && target != null) AvatarManager.setMovement(player, id, ParasiteStage.Movement.MOVE_TO, target);
                else ParasiteManager.bar(player, "ability.lotmcraft.parasitism.no_destination", ParasiteManager.WARN_COLOR);
            }
            case "parasite_stance" -> {
                if (id != null) AvatarManager.setStance(player, id, ParasiteStage.Stance.byName(data.getString("stance")));
            }
            case "parasite_recall" -> {
                if (id != null) AvatarManager.recall(player, id);
            }
            case "parasite_inventory" -> {
                if (id != null) openInventory(player, id);
                refresh = false;
            }
            case "parasite_all" -> {
                ParasiteStage.Movement movement = ParasiteStage.Movement.byName(data.getString("movement"));
                for (AvatarRegistry.Record record : AvatarRegistry.get(player.server).of(player.getUUID())) {
                    if (record.stage == ParasiteStage.DEEP) AvatarManager.setMovement(player, record.id, movement, null);
                }
            }
            default -> {
                return;
            }
        }
        if (refresh) ErrorUtil.send(player, KEY, snapshot(player));
    }

    /** Where the owner is looking, through whatever eyes they currently use. */
    @Nullable
    private static BlockPos lookTarget(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(160));
        BlockHitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) return null;
        return hit.getBlockPos().relative(hit.getDirection());
    }

    private static void openInventory(ServerPlayer player, UUID id) {
        ParasiteState state = ParasiteManager.state(player);
        if (state.isHidden() || state.isSpectating()) {
            ParasiteManager.bar(player, "ability.lotmcraft.parasitism.return_first", ParasiteManager.WARN_COLOR);
            return;
        }
        AvatarRegistry.Record record = AvatarRegistry.get(player.server).get(player.getUUID(), id);
        if (record == null) return;
        if (record.stage != ParasiteStage.DEEP) {
            ParasiteManager.bar(player, "ability.lotmcraft.parasitism.avatar_not_deep", ParasiteManager.WARN_COLOR);
            return;
        }
        if (id.equals(state.controlling)) {
            ParasiteManager.bar(player, "ability.lotmcraft.parasitism.return_first", ParasiteManager.WARN_COLOR);
            return;
        }
        LivingEntity body = AvatarManager.findBody(player.server, record);
        ParasiteHostData data = body == null ? null : ParasiteApi.hostData(body);
        if (!(body instanceof Mob mob) || data == null || !id.equals(data.avatarId)) {
            ParasiteManager.bar(player, "ability.lotmcraft.parasitism.avatar_unloaded", ParasiteManager.WARN_COLOR);
            return;
        }
        int range = ParasiteRules.inventoryRange(BeyonderData.getSequence(player));
        if (range >= 0 && (body.level() != player.level() || player.distanceTo(body) > range)) {
            ParasiteManager.bar(player, "ability.lotmcraft.parasitism.out_of_range", ParasiteManager.WARN_COLOR, range);
            return;
        }
        AvatarInventory inventory = new AvatarInventory(mob, data, player.getUUID(), range);
        MenuProvider provider = new SimpleMenuProvider(
                (containerId, playerInventory, p) -> new ChestMenu(MenuType.GENERIC_9x4, containerId, playerInventory, inventory, 4),
                Component.translatable("gui.lotmcraft.parasite_network.inventory", record.name));
        player.openMenu(provider);
    }
}
