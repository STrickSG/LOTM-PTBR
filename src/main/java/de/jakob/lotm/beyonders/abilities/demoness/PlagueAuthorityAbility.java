package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.Affliction;
import de.jakob.lotm.beyonders.abilities.demoness.common.CustomPlague;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenPlagueCreatorPacket;
import de.jakob.lotm.network.packets.toClient.SyncCustomPlaguesPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class PlagueAuthorityAbility extends SelectableAbility {

    private static final String KEY = "lotm_custom_plagues";
    private static final String[] BASE = {"ability.lotmcraft.plague_authority.create", "ability.lotmcraft.plague_authority.mind_plague"};
    private static final List<String> CLIENT_PLAGUES = new ArrayList<>();

    public PlagueAuthorityAbility(String id) {
        super(id, 4, "plague", "disease", "cleansing");
        hasOptimalDistance = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeShared = false;
        canBeImitated = false;
        canBeUsedByNPC = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 4000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return BASE.clone();
    }

    @Override
    public String[] getSequenceDependantAbilityNames(LivingEntity entity, int sequence) {
        List<String> names = new ArrayList<>(List.of(BASE));
        if (entity.level().isClientSide) names.addAll(CLIENT_PLAGUES);
        else if (entity instanceof Player player) readPlagues(player).forEach(plague -> names.add(plague.name()));
        return names.toArray(String[]::new);
    }

    public static void setClientPlagues(List<String> names) {
        CLIENT_PLAGUES.clear();
        CLIENT_PLAGUES.addAll(names);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        switch (selectedAbility) {
            case 0 -> openCreator(player);
            case 1 -> mindPlague(serverLevel, player);
            default -> {
                List<CustomPlague> plagues = readPlagues(player);
                int index = selectedAbility - BASE.length;
                if (index < 0 || index >= plagues.size()) return;
                if (player.isShiftKeyDown()) {
                    CustomPlague removed = plagues.remove(index);
                    writePlagues(player, plagues);
                    DemonessUtil.msg(player, DemonessUtil.PLAGUE_COLOR, "ability.lotmcraft.plague_authority.forgotten", removed.name());
                    return;
                }
                PlagueToggleAbility.choose(serverLevel, player, Affliction.Type.CUSTOM, plagues.get(index), this);
            }
        }
    }

    private void openCreator(ServerPlayer player) {
        int left = CustomPlague.MAX_PLAGUES - readPlagues(player).size();
        if (left <= 0) {
            DemonessUtil.msg(player, DemonessUtil.PLAGUE_COLOR, "ability.lotmcraft.plague_authority.full");
            return;
        }
        PacketHandler.sendToPlayer(player, new OpenPlagueCreatorPacket(CustomPlague.BUDGET, left, Wounds.enabled(player.level())));
    }

    private void mindPlague(ServerLevel level, ServerPlayer player) {
        int seen = 0, cleansed = 0;
        for (LivingEntity other : AbilityUtil.getNearbyEntities(player, level, player.position(), 64, false, true)) {
            if (!other.hasEffect(ModEffects.MENTAL_PLAGUE)) continue;
            seen++;
            SubordinateUtils.highlightFor(other, player, 20 * 10);
            if (other.distanceTo(player) <= 16) {
                other.removeEffect(ModEffects.MENTAL_PLAGUE);
                level.sendParticles(ParticleTypes.WHITE_ASH, other.getX(), other.getEyeY(), other.getZ(), 14, 0.3, 0.3, 0.3, 0.02);
                cleansed++;
            }
        }
        if (player.hasEffect(ModEffects.MENTAL_PLAGUE)) {
            player.removeEffect(ModEffects.MENTAL_PLAGUE);
            cleansed++;
        }
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1f, 0.6f);
        DemonessUtil.msg(player, DemonessUtil.PLAGUE_COLOR, "ability.lotmcraft.plague_authority.mind_plague_result", seen, cleansed);
    }

    public static void createPlague(ServerPlayer player, String name, List<Integer> values) {
        if (!(LOTMCraft.abilityHandler.getById("plague_authority_ability") instanceof PlagueAuthorityAbility ability) || !ability.hasAbility(player, false)) return;
        List<CustomPlague> plagues = readPlagues(player);
        if (plagues.size() >= CustomPlague.MAX_PLAGUES) return;
        CustomPlague plague = CustomPlague.validated(name, values, Wounds.enabled(player.level()));
        if (plague == null) {
            DemonessUtil.msg(player, DemonessUtil.PLAGUE_COLOR, "ability.lotmcraft.plague_authority.invalid");
            return;
        }
        if (plagues.stream().anyMatch(p -> p.name().equalsIgnoreCase(plague.name()))) {
            DemonessUtil.msg(player, DemonessUtil.PLAGUE_COLOR, "ability.lotmcraft.plague_authority.name_taken");
            return;
        }
        plagues.add(plague);
        writePlagues(player, plagues);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 0.6f, 0.5f);
        DemonessUtil.msg(player, DemonessUtil.PLAGUE_COLOR, "ability.lotmcraft.plague_authority.created", plague.name());
    }

    private static List<CustomPlague> readPlagues(Player player) {
        List<CustomPlague> out = new ArrayList<>();
        ListTag list = player.getPersistentData().getList(KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) out.add(CustomPlague.fromTag(list.getCompound(i)));
        return out;
    }

    private static void writePlagues(ServerPlayer player, List<CustomPlague> plagues) {
        ListTag list = new ListTag();
        for (CustomPlague plague : plagues) list.add(plague.toTag());
        player.getPersistentData().put(KEY, list);
        sync(player);
    }

    private static void sync(ServerPlayer player) {
        PacketHandler.sendToPlayer(player, new SyncCustomPlaguesPacket(readPlagues(player).stream().map(CustomPlague::name).toList()));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getPersistentData().contains(KEY)) sync(player);
    }
}
