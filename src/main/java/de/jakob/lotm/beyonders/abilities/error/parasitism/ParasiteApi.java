package de.jakob.lotm.beyonders.abilities.error.parasitism;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public final class ParasiteApi {

    public static final String ARTIFACT_TAG = "lotm_parasitized_by";

    private ParasiteApi() {
    }

    public static ParasiteState state(Player player) {
        return player.getData(ModAttachments.PARASITE_STATE);
    }

    @Nullable
    public static ParasiteHostData hostData(@Nullable LivingEntity entity) {
        if (entity == null || !entity.hasData(ModAttachments.PARASITE_HOST)) return null;
        ParasiteHostData data = entity.getData(ModAttachments.PARASITE_HOST);
        return data.isActive() ? data : null;
    }

    public static boolean isHost(LivingEntity entity) {
        return hostData(entity) != null;
    }

    @Nullable
    public static UUID ownerOf(LivingEntity entity) {
        ParasiteHostData data = hostData(entity);
        return data == null ? null : data.owner;
    }

    @Nullable
    private static ServerPlayer online(@Nullable UUID id) {
        var server = ServerLifecycleHooks.getCurrentServer();
        return server == null || id == null ? null : server.getPlayerList().getPlayer(id);
    }

    public static boolean isUndetectable(UUID playerId) {
        ServerPlayer player = online(playerId);
        if (player == null) return false;
        ParasiteState state = state(player);
        return state.isHidden() && state.stage == ParasiteStage.INITIAL;
    }

    public static boolean allowsWhileAway(Player player, de.jakob.lotm.beyonders.abilities.core.Ability ability) {
        ParasiteState state = state(player);
        if (!state.isHidden() && !state.isSpectating()) return false;
        return ability instanceof de.jakob.lotm.beyonders.abilities.error.ParasitismAbility
                || ability instanceof de.jakob.lotm.beyonders.abilities.error.AvatarNetworkAbility;
    }

    public static boolean isHiddenInHost(UUID playerId) {
        ServerPlayer player = online(playerId);
        return player != null && state(player).isHidden();
    }

    public static boolean isInVessel(LivingEntity entity) {
        return entity instanceof Player player && state(player).vessel;
    }

    public static boolean isDetectableHost(LivingEntity host, int perceiverSeq) {
        ParasiteHostData data = hostData(host);
        if (data == null) return false;
        if (data.stage != ParasiteStage.INITIAL) return true;
        return data.parasiteSeq - perceiverSeq >= 2;
    }

    @Nullable
    public static LivingEntity hostOf(ServerPlayer player) {
        return ParasiteManager.getHost(player);
    }

    @Nullable
    public static ServerPlayer ownerOfAvatarBody(LivingEntity entity) {
        ParasiteHostData data = hostData(entity);
        if (data == null || !data.isDeepAvatar()) return null;
        return online(data.owner);
    }

    public static boolean mayDamage(LivingEntity source, LivingEntity target) {
        ParasiteHostData targetData = hostData(target);
        ParasiteHostData sourceData = hostData(source);
        if (targetData != null && source.getUUID().equals(targetData.owner) && (targetData.isDeepAvatar() || targetData.isMainBody())) return false;
        if (sourceData != null && target.getUUID().equals(sourceData.owner) && (sourceData.isDeepAvatar() || sourceData.isMainBody())) return false;
        return sourceData == null || targetData == null || !sourceData.isDeepAvatar() || !targetData.isDeepAvatar()
                || !sourceData.owner.equals(targetData.owner);
    }

    public static void purgeHost(ServerLevel level, LivingEntity host, int purifierSeq) {
        ParasiteHostData data = hostData(host);
        if (data == null || data.stage == ParasiteStage.DEEP) return;
        if (purifierSeq > data.parasiteSeq + 1) return;
        boolean destroyed = purifierSeq < data.parasiteSeq;
        if (data.isMainBody()) {
            ServerPlayer parasite = online(data.owner);
            if (parasite != null) ParasiteManager.expel(parasite, destroyed);
            else ParasiteManager.validateMainHost(host, data);
        } else {
            expelWorm(level, host, data, destroyed);
        }
    }

    private static void expelWorm(ServerLevel level, LivingEntity host, ParasiteHostData data, boolean destroyed) {
        AvatarRegistry registry = AvatarRegistry.get(level.getServer());
        AvatarRegistry.Record record = registry.remove(data.owner, data.avatarId);
        if (destroyed) AvatarManager.dropCharacteristic(level, host.position(), data.charPathway, data.charSeq);
        else AvatarManager.refund(level.getServer(), data.owner, data.charPathway, data.charSeq);
        host.removeData(ModAttachments.PARASITE_HOST);
        ServerPlayer owner = online(data.owner);
        if (owner != null && record != null) {
            ParasiteManager.bar(owner, destroyed ? "ability.lotmcraft.parasitism.avatar_destroyed" : "ability.lotmcraft.parasitism.avatar_expelled",
                    ParasiteManager.WARN_COLOR, record.name);
        }
    }

    @Nullable
    public static ServerPlayer clearParasites(ServerLevel level, LivingEntity host) {
        ParasiteHostData data = hostData(host);
        if (data == null || data.stage == ParasiteStage.DEEP) return null;
        if (data.isMainBody()) {
            ServerPlayer parasite = online(data.owner);
            if (parasite != null) {
                ParasiteManager.leaveHost(parasite, "ability.lotmcraft.parasitism.expelled");
                return parasite;
            }
            host.removeData(ModAttachments.PARASITE_HOST);
            return null;
        }
        expelWorm(level, host, data, false);
        return null;
    }

    public static void leaveHost(ServerPlayer player) {
        ParasiteManager.leaveHost(player, "ability.lotmcraft.parasitism.expelled");
    }

    @Nullable
    public static LivingEntity mainBodyOf(ServerLevel level, LivingEntity entity) {
        ParasiteHostData data = hostData(entity);
        if (data == null || !data.isDeepAvatar()) return null;
        return online(data.owner);
    }

    public static boolean isOwnAvatarBody(UUID owner, LivingEntity entity) {
        ParasiteHostData data = hostData(entity);
        return data != null && data.isDeepAvatar() && owner.equals(data.owner);
    }

    public static boolean isArtifactParasitizedBy(ItemStack stack, Player player) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return false;
        CompoundTag tag = data.copyTag();
        return tag.hasUUID(ARTIFACT_TAG) && tag.getUUID(ARTIFACT_TAG).equals(player.getUUID());
    }

    public static int parasiteSequence(LivingEntity host) {
        ParasiteHostData data = hostData(host);
        return data == null ? BeyonderData.getSequence(host) : data.parasiteSeq;
    }
}
