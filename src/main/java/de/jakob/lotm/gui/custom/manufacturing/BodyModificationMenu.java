package de.jakob.lotm.gui.custom.manufacturing;

import de.jakob.lotm.beyonders.abilities.paragon.handler.InstalledTools;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.beyonders.abilities.paragon.handler.InstalledArtifacts;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.paragon.handler.BodyModificationHandler;
import de.jakob.lotm.beyonders.abilities.paragon.handler.BodyModifications;
import de.jakob.lotm.gui.ModMenuTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import de.jakob.lotm.beyonders.permanentWounds.InjuryType;
import de.jakob.lotm.beyonders.permanentWounds.WoundData;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BodyModificationMenu extends ManufacturingMenu {
    private static final int BASE_GOLEM_MODIFICATIONS = 2;
    private static final int ADVANCED_GOLEM_MODIFICATIONS = 4;
    private static final int MASTER_GOLEM_MODIFICATIONS = 6;
    private static final int ANGEL_GOLEM_MODIFICATIONS = 8;
    private static final int GOD_GOLEM_MODIFICATIONS = 10;
    private static final double GOLEM_RANGE = 8;
    private static final int MAX_STACK = 5;

    private final List<String> pending = new ArrayList<>();
    private final LivingEntity target;
    private int targetId;
    private boolean initialized = false;

    public BodyModificationMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, inventory.player);
    }

    public BodyModificationMenu(int containerId, Inventory inventory, LivingEntity target) {
        super(ModMenuTypes.BODY_MODIFICATION_MENU.get(), containerId, inventory, false);
        this.target = target;
        this.targetId = target.getId();
    }

    public BodyModificationMenu(int containerId, Inventory inventory, int targetId) {
        this(containerId, inventory, inventory.player);
        this.targetId = targetId;
    }

    public LivingEntity displayedEntity() {
        if (targetId >= 0 && player.level().getEntity(targetId) instanceof LivingEntity living) return living;
        return player;
    }

    private boolean onGolem() {
        return target != player && !(target instanceof Player);
    }

    private boolean onOther() {
        return target != player && target instanceof Player;
    }

    private static boolean allowedOnOthers(String id) {
        BodyModifications.Modification modification = BodyModifications.get(id);
        return modification != null && modification.maxSequence() >= 4 && !id.equals("installed_artifact") && !id.equals("propulsion");
    }

    private int sequence() {
        return BeyonderData.isBeyonder(player) ? BeyonderData.getSequence(player, false, true) : 10;
    }

    private int golemLimit() {
        if (sequence() <= 0) return GOD_GOLEM_MODIFICATIONS;
        if (sequence() <= 1) return ANGEL_GOLEM_MODIFICATIONS;
        if (sequence() <= 2) return MASTER_GOLEM_MODIFICATIONS;
        return sequence() <= 3 ? ADVANCED_GOLEM_MODIFICATIONS : BASE_GOLEM_MODIFICATIONS;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (!initialized && player instanceof ServerPlayer) {
            initialized = true;
            refreshOptions();
        }
    }

    @Override
    protected void computeOptions(List<String> options, List<Float> costs) {
        pending.clear();
        int sequence = sequence();
        Set<String> installed = BodyModifications.installed(target);
        if (onGolem()) options.add("I:golem_modifications:" + installed.size() + ":" + golemLimit());
        else if (target instanceof Player modified) options.add("I:modification_load:" + BodyModifications.weight(modified) + ":" + Math.round(BodyModifications.capReduction(modified) * 1000f) / 10f);
        pending.add("");
        costs.add(0f);
        for (BodyModifications.Modification modification : BodyModifications.all()) {
            if (onGolem() ? !modification.forGolems() : !modification.forPlayers()) continue;
            if (onOther() && !allowedOnOthers(modification.id())) continue;
            WoundData.BodyPart prosthetic = BodyModifications.prostheticPart(modification.id());
            if (prosthetic != null && !BodyModifications.has(target, modification.id()) && !Wounds.get(target).severed(prosthetic)) continue;
            int count = BodyModifications.count(installed, modification.id());
            boolean has = count > 0;
            if (!has && sequence > modification.maxSequence() && !player.isCreative()) continue;
            if (BodyModifications.stackable(modification, onGolem())) {
                if (sequence <= modification.maxSequence() || player.isCreative()) {
                    StringBuilder add = new StringBuilder("M:").append(modification.id());
                    for (BodyModifications.Requirement requirement : modification.requirements()) add.append(";R:").append(requirement.encode());
                    if (!onGolem()) add.append(";K:").append(modification.weight());
                    add.append(";X:").append(count);
                    options.add(add.toString());
                    pending.add("add:" + modification.id());
                    costs.add(0f);
                }
                if (has && modification.id().equals("installed_artifact") && !onGolem()) {
                    List<ItemStack> artifacts = InstalledArtifacts.get(player);
                    for (int i = 0; i < artifacts.size(); i++) {
                        String name = artifacts.get(i).getOrDefault(ModDataComponents.SEALED_ARTIFACT_NAME, "?");
                        options.add("D:" + name + ";V:" + modification.weight() * BodyModifications.RAW_MEAT_PER_WEIGHT);
                        pending.add("artifact:" + i);
                        costs.add(0f);
                    }
                }
                else if (has) {
                    options.add("M:" + modification.id() + ";U:" + modification.weight() * BodyModifications.RAW_MEAT_PER_WEIGHT + ";X:" + count + ";*");
                    pending.add("remove:" + modification.id());
                    costs.add(0f);
                }
                continue;
            }
            StringBuilder option = new StringBuilder("M:").append(modification.id());
            if (has) {
                option.append(";U:").append(modification.weight() * BodyModifications.RAW_MEAT_PER_WEIGHT);
            }
            else {
                for (BodyModifications.Requirement requirement : modification.requirements()) option.append(";R:").append(requirement.encode());
            }
            if (!onGolem()) option.append(";K:").append(modification.weight());
            if (has) option.append(";*");
            options.add(option.toString());
            pending.add(modification.id());
            costs.add(0f);
        }
    }

    @Override
    protected ItemStack craftSecondary(ServerPlayer player, int option) {
        if (onOther() || option >= pending.size() || !pending.get(option).startsWith("artifact:")) return ItemStack.EMPTY;
        BodyModifications.Modification modification = BodyModifications.get("installed_artifact");
        if (modification == null) return ItemStack.EMPTY;
        if (!BodyModifications.canUndo(player, modification)) {
            AbilityUtil.sendActionBar(player, Component.translatable("gui.lotmcraft.body_modification.no_meat").withStyle(ChatFormatting.RED));
            return ItemStack.EMPTY;
        }
        ItemStack artifact = InstalledArtifacts.removeAt(player, Integer.parseInt(pending.get(option).substring(9)));
        if (artifact.isEmpty()) return ItemStack.EMPTY;
        BodyModifications.consumeUndo(player, modification);
        Set<String> installed = new HashSet<>(BodyModifications.installed(player));
        BodyModifications.removeInstance(installed, modification.id());
        BodyModifications.setInstalled(player, installed);
        InstalledArtifacts.refresh(player);
        BodyModificationHandler.onChanged(player);
        player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_BLOCK_PLACE, SoundSource.PLAYERS, 1f, 0.8f);
        return artifact;
    }

    @Override
    protected ItemStack craft(ServerPlayer player, int option) {
        if (option >= pending.size() || pending.get(option).isEmpty()) return ItemStack.EMPTY;
        if (target != player && (!target.isAlive() || !target.getBoundingBox().inflate(GOLEM_RANGE).contains(player.position()))) return ItemStack.EMPTY;
        String action = pending.get(option);
        if (action.startsWith("artifact:")) return ItemStack.EMPTY;
        boolean forceAdd = action.startsWith("add:");
        boolean forceRemove = action.startsWith("remove:");
        if (forceAdd) action = action.substring(4);
        if (forceRemove) action = action.substring(7);
        BodyModifications.Modification modification = BodyModifications.get(action);
        if (modification == null || (onOther() && !allowedOnOthers(modification.id()))) return ItemStack.EMPTY;
        Set<String> installed = new HashSet<>(BodyModifications.installed(target));
        boolean installedAlready = BodyModifications.count(installed, modification.id()) > 0;
        if (forceRemove || (!forceAdd && installedAlready)) {
            if (!BodyModifications.canUndo(player, modification)) {
                AbilityUtil.sendActionBar(player, Component.translatable("gui.lotmcraft.body_modification.no_meat").withStyle(ChatFormatting.RED));
                return ItemStack.EMPTY;
            }
            BodyModifications.consumeUndo(player, modification);
            BodyModifications.removeInstance(installed, modification.id());
            BodyModifications.setInstalled(target, installed);
            ItemStack returned = ItemStack.EMPTY;
            if (modification.id().equals("installed_artifact")) {
                InstalledArtifacts.returnForRemoval(player, BodyModifications.count(installed, "installed_artifact"));
            }
            if (modification.id().equals(InstalledTools.ID)) {
                ItemStack tool = InstalledTools.removeLast(target);
                if (!tool.isEmpty() && !player.getInventory().add(tool)) player.drop(tool, false);
            }
            if (BodyModifications.disguiseModel(modification.id()) != null) target.setData(ModAttachments.GOLEM_DISGUISE, "");
            WoundData.BodyPart removedProsthetic = BodyModifications.prostheticPart(modification.id());
            if (removedProsthetic != null) Wounds.inflict(target, WoundData.Injury.create(InjuryType.SEVERED.id(), removedProsthetic, null, WoundData.Severity.CRITICAL));
            BodyModificationHandler.onChanged(target);
            player.level().playSound(null, target.blockPosition(), SoundEvents.SLIME_BLOCK_PLACE, SoundSource.PLAYERS, 1f, 0.8f);
            return returned;
        }
        if (!installedAlready || forceAdd) {
            int limit = modification.id().equals(InstalledTools.ID) ? InstalledTools.MAX : MAX_STACK;
            if (BodyModifications.count(installed, modification.id()) >= limit && BodyModifications.stackable(modification, onGolem())) {
                AbilityUtil.sendActionBar(player, Component.translatable("gui.lotmcraft.body_modification.stack_limit", limit).withStyle(ChatFormatting.RED));
                return ItemStack.EMPTY;
            }
        }
        if (onGolem() && installed.size() >= golemLimit() && !player.isCreative()) {
            AbilityUtil.sendActionBar(player, Component.translatable("gui.lotmcraft.body_modification.golem_limit").withStyle(ChatFormatting.RED));
            return ItemStack.EMPTY;
        }
        if (!modification.group().isEmpty()) {
            for (String other : installed) {
                BodyModifications.Modification existing = BodyModifications.get(other);
                if (existing != null && existing.group().equals(modification.group())) {
                    AbilityUtil.sendActionBar(player, Component.translatable("gui.lotmcraft.body_modification.conflict").withStyle(ChatFormatting.RED));
                    return ItemStack.EMPTY;
                }
            }
        }
        if (!BodyModifications.meets(player, modification)) {
            AbilityUtil.sendActionBar(player, Component.translatable("gui.lotmcraft.body_modification.missing").withStyle(ChatFormatting.RED));
            return ItemStack.EMPTY;
        }
        ItemStack artifact = BodyModifications.consume(player, modification);
        if ((modification.id().equals("installed_artifact") || modification.id().equals(InstalledTools.ID)) && artifact.isEmpty()) return ItemStack.EMPTY;
        String disguise = BodyModifications.disguiseModel(modification.id());
        if (disguise != null) target.setData(ModAttachments.GOLEM_DISGUISE, disguise);
        BodyModifications.addInstance(installed, modification.id());
        BodyModifications.setInstalled(target, installed);
        if (modification.id().equals("installed_artifact")) InstalledArtifacts.add(player, artifact);
        if (modification.id().equals(InstalledTools.ID)) InstalledTools.add(target, artifact);
        WoundData.BodyPart attached = BodyModifications.prostheticPart(modification.id());
        if (attached != null) Wounds.update(target, wounds -> wounds.injuries().removeIf(injury -> injury.part() == attached && InjuryType.SEVERED.id().equals(injury.type())));
        BodyModificationHandler.onChanged(target);
        player.level().playSound(null, target.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.8f, 1.4f);
        return ItemStack.EMPTY;
    }
}
