package de.jakob.lotm.beyonders.abilities.sun.notarization.contract;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class Contract {
    public final UUID id, partyA, partyB, notary;
    public final String nameA, nameB, notaryName;
    public final ContractAction action;
    @Nullable public final ResourceLocation itemA, itemB;
    @Nullable public final BlockPos pos;
    public final String dimension;
    public final long seconds;
    public final ContractPenalty penalty;
    public final boolean unless;
    public final boolean holy;
    public final int notarySeq;

    public int seqA = 9, seqB = 9;
    public boolean confirmedA, confirmedB;
    public boolean givenA, givenB;
    public boolean dissolveA, dissolveB;
    public long confirmDeadline, endTick, graceUntil;

    public Contract(UUID id, UUID partyA, String nameA, UUID partyB, String nameB, UUID notary, String notaryName,
                    ContractAction action, @Nullable ResourceLocation itemA, @Nullable ResourceLocation itemB,
                    @Nullable BlockPos pos, String dimension, long seconds, ContractPenalty penalty, boolean unless,
                    boolean holy, int notarySeq) {
        this.id = id; this.partyA = partyA; this.nameA = nameA; this.partyB = partyB; this.nameB = nameB;
        this.notary = notary; this.notaryName = notaryName; this.action = action;
        this.itemA = itemA; this.itemB = itemB; this.pos = pos; this.dimension = dimension;
        this.seconds = seconds; this.penalty = penalty; this.unless = unless; this.holy = holy; this.notarySeq = notarySeq;
    }

    public boolean involves(UUID u) { return partyA.equals(u) || partyB.equals(u); }

    public Component sentence() {
        return ContractText.sentence(action, Component.literal(nameA), Component.literal(nameB),
                itemName(itemA), itemName(itemB), pos, seconds, penalty, unless,
                ChatFormatting.GOLD, ChatFormatting.AQUA, ChatFormatting.YELLOW);
    }

    @Nullable
    private static Component itemName(@Nullable ResourceLocation item) {
        return item == null ? null : BuiltInRegistries.ITEM.get(item).getDescription();
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putUUID("id", id); t.putUUID("a", partyA); t.putUUID("b", partyB); t.putUUID("notary", notary);
        t.putString("nameA", nameA); t.putString("nameB", nameB); t.putString("notaryName", notaryName);
        t.putInt("action", action.getId());
        if (itemA != null) t.putString("item", itemA.toString());
        if (itemB != null) t.putString("itemB", itemB.toString());
        if (pos != null) t.put("pos", NbtUtils.writeBlockPos(pos));
        t.putString("dim", dimension);
        t.putLong("secondsL", seconds);
        t.putInt("penalty", penalty.getId());
        t.putBoolean("unless", unless); t.putBoolean("holy", holy); t.putInt("notarySeq", notarySeq);
        t.putInt("seqA", seqA); t.putInt("seqB", seqB);
        t.putBoolean("givenA", givenA); t.putBoolean("givenB", givenB);
        t.putBoolean("dissolveA", dissolveA); t.putBoolean("dissolveB", dissolveB);
        t.putLong("end", endTick); t.putLong("grace", graceUntil);
        return t;
    }

    @Nullable
    public static Contract load(CompoundTag t) {
        ContractAction a = ContractAction.byId(t.getInt("action"));
        if (a == null) return null;
        ResourceLocation itemA = t.contains("item") ? ResourceLocation.tryParse(t.getString("item")) : null;
        ResourceLocation itemB = t.contains("itemB") ? ResourceLocation.tryParse(t.getString("itemB")) : null;
        BlockPos pos = t.contains("pos") ? NbtUtils.readBlockPos(t, "pos").orElse(null) : null;
        long seconds = t.contains("secondsL") ? t.getLong("secondsL") : t.getInt("seconds");
        Contract c = new Contract(t.getUUID("id"), t.getUUID("a"), t.getString("nameA"), t.getUUID("b"), t.getString("nameB"),
                t.getUUID("notary"), t.getString("notaryName"), a, itemA, itemB, pos, t.getString("dim"), seconds,
                ContractPenalty.byId(t.getInt("penalty")), t.getBoolean("unless"), t.getBoolean("holy"),
                t.contains("notarySeq") ? t.getInt("notarySeq") : 6);
        c.seqA = t.getInt("seqA"); c.seqB = t.getInt("seqB");
        c.givenA = t.getBoolean("givenA"); c.givenB = t.getBoolean("givenB");
        c.dissolveA = t.getBoolean("dissolveA"); c.dissolveB = t.getBoolean("dissolveB");
        c.endTick = t.getLong("end"); c.graceUntil = t.getLong("grace");
        return c;
    }
}
