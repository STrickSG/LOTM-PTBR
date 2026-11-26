package de.jakob.lotm.gui.custom.sun;

import de.jakob.lotm.gui.ModMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.UUID;

public class LightTravelMenu extends AbstractContainerMenu {

    public record Destination(UUID id, String name, BlockPos pos) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Destination> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Destination::id,
                ByteBufCodecs.STRING_UTF8, Destination::name,
                BlockPos.STREAM_CODEC, Destination::pos,
                Destination::new);
        public static final StreamCodec<RegistryFriendlyByteBuf, List<Destination>> LIST_CODEC = CODEC.apply(ByteBufCodecs.list());
    }

    private final List<Destination> destinations;
    private final int range;

    public LightTravelMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, Destination.LIST_CODEC.decode(buf), buf.readVarInt());
    }

    public LightTravelMenu(int id, List<Destination> destinations, int range) {
        super(ModMenuTypes.LIGHT_TRAVEL.get(), id);
        this.destinations = destinations;
        this.range = range;
    }

    public List<Destination> destinations() { return destinations; }
    public int range() { return range; }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
    @Override public boolean stillValid(Player player) { return player.isAlive() && !player.isSpectator(); }
}
