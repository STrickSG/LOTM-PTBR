package de.jakob.lotm.gui.custom.notarization;

import de.jakob.lotm.beyonders.abilities.sun.notarization.net.Candidate;
import de.jakob.lotm.gui.ModMenuTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class ContractMenu extends AbstractContainerMenu {
    private final List<Candidate> candidates;
    private final int notarySeq;
    private final boolean holy;

    public ContractMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, Candidate.LIST_CODEC.decode(buf), buf.readVarInt(), buf.readBoolean());
    }

    public ContractMenu(int id, List<Candidate> candidates, int notarySeq, boolean holy) {
        super(ModMenuTypes.CONTRACT.get(), id);
        this.candidates = candidates;
        this.notarySeq = notarySeq;
        this.holy = holy;
    }

    public List<Candidate> candidates() { return candidates; }
    public int notarySeq() { return notarySeq; }
    public boolean holy() { return holy; }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
    @Override public boolean stillValid(Player player) { return player.isAlive() && !player.isSpectator(); }
}
