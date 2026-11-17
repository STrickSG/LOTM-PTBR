package de.jakob.lotm.gui.custom.command;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record CommandMenuData(List<SubordinateRow> subordinates, CohortView cohort) {

    public static final int TAB_SUBORDINATES = 0;
    public static final int TAB_COHORT = 1;

    public static final int ROLE_NONE = 0;
    public static final int ROLE_LEADER = 1;
    public static final int ROLE_MEMBER = 2;

    // distance: -1 if in another dimension or not loaded
    public record SubordinateRow(UUID id, String name, String typeId, String pathway, int sequence,
                                 float health, float maxHealth, String dimension, BlockPos pos,
                                 boolean loaded, int distance, boolean followMode, boolean shouldAttack) {
        public boolean beyonder() {
            return !pathway.isEmpty() && sequence >= 0;
        }

        void write(FriendlyByteBuf buf) {
            buf.writeUUID(id);
            buf.writeUtf(name);
            buf.writeUtf(typeId);
            buf.writeUtf(pathway);
            buf.writeVarInt(sequence + 1);
            buf.writeFloat(health);
            buf.writeFloat(maxHealth);
            buf.writeUtf(dimension);
            buf.writeBlockPos(pos);
            buf.writeBoolean(loaded);
            buf.writeVarInt(distance + 1);
            buf.writeBoolean(followMode);
            buf.writeBoolean(shouldAttack);
        }

        static SubordinateRow read(FriendlyByteBuf buf) {
            return new SubordinateRow(buf.readUUID(), buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readVarInt() - 1,
                    buf.readFloat(), buf.readFloat(), buf.readUtf(), buf.readBlockPos(), buf.readBoolean(),
                    buf.readVarInt() - 1, buf.readBoolean(), buf.readBoolean());
        }
    }

    public record MemberRow(UUID id, String name, boolean online, String pathway, int sequence,
                            float health, float maxHealth, boolean leader) {
        public boolean beyonder() {
            return !pathway.isEmpty() && sequence >= 0;
        }

        void write(FriendlyByteBuf buf) {
            buf.writeUUID(id);
            buf.writeUtf(name);
            buf.writeBoolean(online);
            buf.writeUtf(pathway);
            buf.writeVarInt(sequence + 1);
            buf.writeFloat(health);
            buf.writeFloat(maxHealth);
            buf.writeBoolean(leader);
        }

        static MemberRow read(FriendlyByteBuf buf) {
            return new MemberRow(buf.readUUID(), buf.readUtf(), buf.readBoolean(), buf.readUtf(), buf.readVarInt() - 1,
                    buf.readFloat(), buf.readFloat(), buf.readBoolean());
        }
    }

    public record CohortView(int role, boolean canLead, MemberRow leader, List<MemberRow> members, int maxSize,
                             int sequenceForSize, boolean focus, boolean alleviation) {
        public static CohortView none(boolean canLead, int maxSize) {
            return new CohortView(ROLE_NONE, canLead, null, List.of(), maxSize, -1, false, false);
        }

        void write(FriendlyByteBuf buf) {
            buf.writeVarInt(role);
            buf.writeBoolean(canLead);
            buf.writeBoolean(leader != null);
            if (leader != null) leader.write(buf);
            buf.writeVarInt(members.size());
            for (MemberRow row : members) row.write(buf);
            buf.writeVarInt(maxSize);
            buf.writeVarInt(sequenceForSize + 1);
            buf.writeBoolean(focus);
            buf.writeBoolean(alleviation);
        }

        static CohortView read(FriendlyByteBuf buf) {
            int role = buf.readVarInt();
            boolean canLead = buf.readBoolean();
            MemberRow leader = buf.readBoolean() ? MemberRow.read(buf) : null;
            int size = buf.readVarInt();
            List<MemberRow> members = new ArrayList<>(size);
            for (int i = 0; i < size; i++) members.add(MemberRow.read(buf));
            return new CohortView(role, canLead, leader, members, buf.readVarInt(), buf.readVarInt() - 1,
                    buf.readBoolean(), buf.readBoolean());
        }
    }

    public static final StreamCodec<FriendlyByteBuf, CommandMenuData> STREAM_CODEC = StreamCodec.of(
            (buf, data) -> {
                buf.writeVarInt(data.subordinates.size());
                for (SubordinateRow row : data.subordinates) row.write(buf);
                data.cohort.write(buf);
            },
            buf -> {
                int size = buf.readVarInt();
                List<SubordinateRow> rows = new ArrayList<>(size);
                for (int i = 0; i < size; i++) rows.add(SubordinateRow.read(buf));
                return new CommandMenuData(rows, CohortView.read(buf));
            });
}
