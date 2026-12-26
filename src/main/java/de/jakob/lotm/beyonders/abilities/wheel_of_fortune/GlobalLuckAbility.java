package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.attachments.LuckComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenGlobalLuckMenuPacket;
import de.jakob.lotm.events.LuckHandler;
import de.jakob.lotm.network.packets.toClient.OpenPlayerRatesPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class GlobalLuckAbility extends SelectableAbility {
    public static final int MAX_RATE = 500;
    private static final int DEFAULT_CAP = 3000;
    private static final String SURGE = "lotm_global_luck_surge";
    private static final int HELD = 20 * 120;

    public GlobalLuckAbility(String id) {
        super(id, 8);
        canBeShared = false;
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeUsedByNPC = false;
        cannotBeStolen = true;
        canBeReplicated = false;
        canBeShared = false;
        canBeUsedInArtifact = false;
        canBeImitated = false;
    }

    public static int cap(LivingEntity entity) {
        return DEFAULT_CAP;
    }

    public static boolean custom(ServerLevel level) {
        return Rates.get(level.getServer()).custom;
    }

    public static boolean worldDrift(ServerLevel level) {
        return level.getServer() != null && Rates.get(level.getServer()).baseGain > 0;
    }

    public static boolean hasPersonal(ServerLevel level, UUID id) {
        return Rates.get(level.getServer()).personal(id) != null;
    }

    public static float gainChance(LivingEntity entity, float fallback) {
        Rates.Personal personal = personal(entity);
        if (personal != null) return personal.luckChance / 100f;
        if (LuckHandler.sequenceRegen(entity)) return fallback;
        if (!(entity.level() instanceof ServerLevel level) || level.getServer() == null) return fallback;
        int world = Rates.get(level.getServer()).luckChance;
        return world < 0 ? fallback : world / 100f;
    }

    public static float lossChance(LivingEntity entity, float fallback) {
        Rates.Personal personal = personal(entity);
        if (personal != null) return personal.misfortuneChance / 100f;
        if (LuckHandler.sequenceRegen(entity)) return fallback;
        if (!(entity.level() instanceof ServerLevel level) || level.getServer() == null) return fallback;
        int world = Rates.get(level.getServer()).misfortuneChance;
        return world < 0 ? fallback : world / 100f;
    }

    public static int passiveGain(ServerLevel level, LivingEntity entity) {
        Rates rates = Rates.get(level.getServer());
        return scale(rates, entity, worldAmount(rates, true), true);
    }

    public static int passiveLoss(ServerLevel level, LivingEntity entity) {
        Rates rates = Rates.get(level.getServer());
        return scale(rates, entity, worldAmount(rates, false), false);
    }

    private static int worldAmount(Rates rates, boolean fortune) {
        if (rates.baseGain <= 0) return 0;
        int multiplier = !rates.custom ? 100 : fortune ? rates.luckMult : rates.misfortuneMult;
        return Math.round(rates.baseGain * (multiplier / 100f));
    }

    public static int nextBase(int current) {
        int step = clampBase(current);
        return step >= 25 ? 0 : step + 5;
    }

    public static int clampBase(int gain) {
        if (gain <= 0) return 0;
        if (gain >= 25) return 25;
        return gain / 5 * 5;
    }

    public static int passiveAmount(int multiplier, boolean fortune) {
        int base = fortune ? LuckHandler.outsiderGain() : LuckHandler.outsiderLoss();
        return Math.round(base * (multiplier / 100f));
    }

    public static String multiplierText(int hundredths) {
        return String.format(Locale.ROOT, "%.2f", hundredths / 100.0);
    }

    private static Rates.Personal personal(LivingEntity entity) {
        if (!(entity instanceof ServerPlayer) || entity.level().getServer() == null) return null;
        return Rates.get(entity.level().getServer()).personal(entity.getUUID());
    }

    private static int scale(Rates rates, LivingEntity entity, int amount, boolean fortune) {
        Rates.Personal personal = rates.personal(entity instanceof ServerPlayer ? entity.getUUID() : null);
        if (personal == null) return amount;
        int multiplier = fortune ? personal.luckMult : personal.misfortuneMult;
        return scaledAmount(amount, multiplier);
    }

    public static int scaledAmount(int amount, int multiplier) {
        return Math.round(amount * (multiplier / 100f));
    }

    public static int personalAmount(LivingEntity entity, int amount, boolean fortune) {
        if (!(entity.level() instanceof ServerLevel level) || level.getServer() == null) return amount;
        return scale(Rates.get(level.getServer()), entity, amount, fortune);
    }

    public static boolean hold(LivingEntity entity) {
        CompoundTag data = entity.getPersistentData();
        if (!data.contains(SURGE, Tag.TAG_COMPOUND)) return false;
        CompoundTag tag = data.getCompound(SURGE);
        if (entity.level().getGameTime() >= tag.getLong("until")) {
            AbilityUtil.setTargetLuck(entity, entity, tag.getInt("previous"));
            data.remove(SURGE);
            return false;
        }
        int pole = tag.getBoolean("fortune") ? LuckComponent.HARD_MAX : LuckComponent.HARD_MIN;
        if (entity.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck() != pole) {
            AbilityUtil.setTargetLuck(entity, entity, pole);
        }
        return true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 0));
    }

    @Override
    public float getSpiritualityCost() {
        return 80000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.global_luck.infinite_fortune",
                "ability.lotmcraft.global_luck.infinite_misfortune",
                "ability.lotmcraft.global_luck.world_rates",
                "ability.lotmcraft.global_luck.rates"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof ServerPlayer player)) return;
        if (selectedAbility == 3) {
            openPlayers(player);
            return;
        }
        if (selectedAbility == 2) {
            Rates rates = Rates.get(server.getServer());
            int shownChance = rates.luckChance < 0 ? Math.round(LuckHandler.passiveGainChance(7) * 100) : rates.luckChance;
            int shownLoss = rates.misfortuneChance < 0 ? Math.round(LuckHandler.passiveLossChance(7) * 100) : rates.misfortuneChance;
            PacketHandler.sendToPlayer(player, new OpenGlobalLuckMenuPacket(0, 0, rates.luckMult, rates.misfortuneMult, true, rates.baseGain, shownChance, shownLoss));
            return;
        }
        if (selectedAbility == 1) {
            LivingEntity target = AbilityUtil.getTargetEntity(player, 32, 2, true);
            if (target == null) {
                AbilityUtil.refund(player, this);
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate.needs_target").withColor(0xFFc0f6fc));
                return;
            }
            if ("darkness".equals(BeyonderData.getPathway(target)) && BeyonderData.getSequence(target) == 0) {
                AbilityUtil.refund(player, this);
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.global_luck.darkness", target.getName()).withColor(0xFFc0f6fc));
                return;
            }
            surge(target, false, server.getGameTime());
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.global_luck.misfortune_held", target.getName()).withColor(0xFFc0f6fc));
            return;
        }
        if (player.isShiftKeyDown()) {
            LivingEntity target = AbilityUtil.getTargetEntity(player, 32, 2, true, true);
            if (target == null) {
                AbilityUtil.refund(player, this);
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate.needs_target").withColor(0xFFc0f6fc));
                return;
            }
            surge(target, true, server.getGameTime());
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.global_luck.fortune_held_target", target.getName()).withColor(0xFFc0f6fc));
            return;
        }
        surge(player, true, server.getGameTime());
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.global_luck.fortune_held").withColor(0xFFc0f6fc));
    }

    public void saveRates(ServerPlayer player, int luck, int misfortune, int luckChance, int misfortuneChance) {
        Rates rates = Rates.get(player.server);
        rates.custom = true;
        rates.multiply = true;
        rates.luckMult = clampMult(luck);
        rates.misfortuneMult = clampMult(misfortune);
        rates.luckChance = Math.max(0, Math.min(100, luckChance));
        rates.misfortuneChance = Math.max(0, Math.min(100, misfortuneChance));
        rates.setDirty();
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.global_luck.saved_mult", multiplierText(rates.luckMult), multiplierText(rates.misfortuneMult)).withColor(0xFFc0f6fc));
    }

    public void resetRates(ServerPlayer player) {
        Rates rates = Rates.get(player.server);
        rates.custom = false;
        rates.multiply = false;
        rates.luck = LuckHandler.outsiderGain();
        rates.misfortune = LuckHandler.outsiderLoss();
        rates.luckMult = 100;
        rates.misfortuneMult = 100;
        rates.luckChance = -1;
        rates.misfortuneChance = -1;
        rates.baseGain = 0;
        rates.setDirty();
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.global_luck.reset").withColor(0xFFc0f6fc));
    }

    public void setBaseGain(ServerPlayer player, int gain) {
        Rates rates = Rates.get(player.server);
        rates.baseGain = clampBase(gain);
        rates.setDirty();
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.global_luck.base_set", rates.baseGain).withColor(0xFFc0f6fc));
    }

    public void savePlayer(ServerPlayer caster, UUID id, String name, int luckChance, int misfortuneChance, int luckMult, int misfortuneMult) {
        Rates rates = Rates.get(caster.server);
        if (caster.server.getPlayerList().getPlayer(id) != null || rates.players.containsKey(id)) {
            Rates.Personal personal = new Rates.Personal();
            personal.luckChance = Math.max(0, Math.min(100, luckChance));
            personal.misfortuneChance = Math.max(0, Math.min(100, misfortuneChance));
            personal.luckMult = clampMult(luckMult);
            personal.misfortuneMult = clampMult(misfortuneMult);
            rates.players.put(id, personal);
            rates.setDirty();
            AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.global_luck.player_saved", name).withColor(0xFFc0f6fc));
        }
    }



    public void resetPlayer(ServerPlayer caster, UUID id, String name) {
        Rates rates = Rates.get(caster.server);
        rates.players.remove(id);
        rates.setDirty();
        AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.global_luck.player_reset", name).withColor(0xFFc0f6fc));
    }

    private void openPlayers(ServerPlayer caster) {
        Rates rates = Rates.get(caster.server);
        List<ServerPlayer> online = new ArrayList<>(caster.server.getPlayerList().getPlayers());
        online.sort(Comparator.comparing(player -> player.getGameProfile().getName()));
        int count = online.size();
        UUID[] ids = new UUID[count];
        String[] names = new String[count];
        int[] luckChance = new int[count];
        int[] misfortuneChance = new int[count];
        int[] luckMult = new int[count];
        int[] misfortuneMult = new int[count];
        int[] luckBase = new int[count];
        int[] misfortuneBase = new int[count];
        int worldLuck = worldAmount(rates, true);
        int worldMisfortune = worldAmount(rates, false);
        for (int i = 0; i < count; i++) {
            ServerPlayer target = online.get(i);
            int sequence = LuckHandler.rateSequenceOf(target);
            Rates.Personal personal = rates.personal(target.getUUID());
            ids[i] = target.getUUID();
            names[i] = target.getGameProfile().getName();
            luckChance[i] = personal == null ? Math.round(LuckHandler.passiveGainChance(sequence) * 100) : personal.luckChance;
            misfortuneChance[i] = personal == null ? Math.round(LuckHandler.passiveLossChance(sequence) * 100) : personal.misfortuneChance;
            luckMult[i] = personal == null ? 100 : personal.luckMult;
            misfortuneMult[i] = personal == null ? 100 : personal.misfortuneMult;
            int owned = BeyonderData.getSequence(target);
            boolean wof = LuckHandler.sequenceRegen(target);
            luckBase[i] = wof ? LuckHandler.sequenceGain(owned) : worldLuck;
            misfortuneBase[i] = wof ? LuckHandler.sequenceLoss(owned) : worldMisfortune;
        }
        PacketHandler.sendToPlayer(caster, new OpenPlayerRatesPacket(ids, names, luckChance, misfortuneChance, luckMult, misfortuneMult, luckBase, misfortuneBase));
    }

    private static int clampMult(int hundredths) {
        return Math.max(0, Math.min(MAX_RATE, hundredths));
    }

    private static void surge(LivingEntity entity, boolean fortune, long now) {
        CompoundTag data = entity.getPersistentData();
        int previous = data.contains(SURGE, Tag.TAG_COMPOUND)
                ? data.getCompound(SURGE).getInt("previous")
                : entity.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck();
        CompoundTag tag = new CompoundTag();
        tag.putLong("until", now + HELD);
        tag.putInt("previous", previous);
        tag.putBoolean("fortune", fortune);
        data.put(SURGE, tag);
        AbilityUtil.setTargetLuck(entity, entity, fortune ? LuckComponent.HARD_MAX : LuckComponent.HARD_MIN);
    }

    public static final class Rates extends SavedData {
        private boolean custom;
        private boolean multiply;
        private int baseGain;
        private int luck = LuckHandler.outsiderGain();
        private int misfortune = LuckHandler.outsiderLoss();
        private int luckMult = 100;
        private int misfortuneMult = 100;
        private int luckChance = -1;
        private int misfortuneChance = -1;
        private final Map<UUID, Personal> players = new HashMap<>();

        private Personal personal(UUID id) {
            return id == null ? null : players.get(id);
        }

        public static Rates get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(
                    new Factory<>(Rates::new, Rates::load, null), "lotmcraft_global_luck");
        }

        public static Rates load(CompoundTag tag, HolderLookup.Provider provider) {
            Rates rates = new Rates();
            rates.custom = tag.getBoolean("custom");
            rates.multiply = tag.getBoolean("multiply");
            if (tag.contains("baseGain")) rates.baseGain = clampBase(tag.getInt("baseGain"));
            else if (tag.getBoolean("baseRegen")) rates.baseGain = 5;
            rates.luck = Math.max(0, Math.min(MAX_RATE, tag.getInt("luck")));
            rates.misfortune = Math.max(0, Math.min(MAX_RATE, tag.getInt("misfortune")));
            if (tag.contains("luckMult")) rates.luckMult = clampMult(tag.getInt("luckMult"));
            if (tag.contains("misfortuneMult")) rates.misfortuneMult = clampMult(tag.getInt("misfortuneMult"));
            rates.luckChance = tag.contains("luckChance") ? Math.max(0, Math.min(100, tag.getInt("luckChance"))) : -1;
            rates.misfortuneChance = tag.contains("misfortuneChance") ? Math.max(0, Math.min(100, tag.getInt("misfortuneChance"))) : -1;
            for (Tag entry : tag.getList("players", Tag.TAG_COMPOUND)) {
                CompoundTag saved = (CompoundTag) entry;
                if (!saved.hasUUID("id")) continue;
                Personal personal = new Personal();
                personal.luckChance = Math.max(0, Math.min(100, saved.getInt("luckChance")));
                personal.misfortuneChance = Math.max(0, Math.min(100, saved.getInt("misfortuneChance")));
                personal.luckMult = clampMult(saved.getInt("luckMult"));
                personal.misfortuneMult = clampMult(saved.getInt("misfortuneMult"));
                rates.players.put(saved.getUUID("id"), personal);
            }
            return rates;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            tag.putBoolean("custom", custom);
            tag.putBoolean("multiply", multiply);
            tag.putInt("baseGain", baseGain);
            tag.putInt("luck", luck);
            tag.putInt("misfortune", misfortune);
            tag.putInt("luckMult", luckMult);
            tag.putInt("misfortuneMult", misfortuneMult);
            if (luckChance >= 0) tag.putInt("luckChance", luckChance);
            if (misfortuneChance >= 0) tag.putInt("misfortuneChance", misfortuneChance);
            ListTag list = new ListTag();
            for (Map.Entry<UUID, Personal> entry : players.entrySet()) {
                CompoundTag saved = new CompoundTag();
                saved.putUUID("id", entry.getKey());
                saved.putInt("luckChance", entry.getValue().luckChance);
                saved.putInt("misfortuneChance", entry.getValue().misfortuneChance);
                saved.putInt("luckMult", entry.getValue().luckMult);
                saved.putInt("misfortuneMult", entry.getValue().misfortuneMult);
                list.add(saved);
            }
            tag.put("players", list);
            return tag;
        }

        private static final class Personal {
            private int luckChance;
            private int misfortuneChance;
            private int luckMult = 100;
            private int misfortuneMult = 100;
        }
    }
}
