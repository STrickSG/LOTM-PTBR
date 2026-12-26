package de.jakob.lotm.beyonders.abilities.abyss.contract.handler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.abyss.contract.ContractData;
import de.jakob.lotm.beyonders.abilities.abyss.contract.ContractFinalizer;
import de.jakob.lotm.beyonders.abilities.abyss.contract.ContractItem;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import de.jakob.lotm.util.LotmText;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class ContractAssignmentHandler {

    private record PendingRequest(UUID casterUUID, UUID contractUUID) {}
    private static final Map<UUID, PendingRequest> pending = new ConcurrentHashMap<>();
    public static void sendRequest(ServerPlayer caster, ServerPlayer target, UUID contractUUID, ContractData data) {
        pending.put(target.getUUID(), new PendingRequest(caster.getUUID(), contractUUID));
        ContractData preview = ContractData.of(data.toTag().copy());
        String role;
        if (preview.getPartyA() == null) {
            preview.setPartyAName(target.getName().getString());
            role = LotmText.k("lotmcraft.text.party_a", "Party A");
        } else {
            preview.setPartyBName(target.getName().getString());
            role = LotmText.k("lotmcraft.text.party_b", "Party B");
        }
        target.sendSystemMessage(Component.literal("══════════════════════════════").withColor(0xFFa3070c));
        target.sendSystemMessage(Component.translatableWithFallback("lotmcraft.text.wants_to_bind_you_to_a", "%s wants to bind you to a contract as %s:", String.valueOf(caster.getName().getString()), LotmText.comp(role)).withColor(0xFFa3070c));
        target.sendSystemMessage(de.jakob.lotm.util.LotmText.comp(preview.describe()).withColor(0xCCCCCC));
        target.sendSystemMessage(Component.translatableWithFallback("lotmcraft.text.type_i_accept_or_i_decline", "Type 'I accept' or 'I decline'").withColor(0xFFa3070c));
        target.sendSystemMessage(Component.literal("══════════════════════════════").withColor(0xFFa3070c));
        AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.text.request_sent_to", "Request sent to %s.", String.valueOf(target.getName().getString())).withColor(0xFFa3070c));
    }

    @SubscribeEvent(priority = EventPriority.HIGH, receiveCanceled = true)
    public static void onChatMessage(ServerChatEvent event) {
        ServerPlayer target = event.getPlayer();
        PendingRequest req = pending.get(target.getUUID());
        if (req == null) return;
        String msg = event.getRawText().trim().toLowerCase(Locale.ROOT);
        if (msg.equals("i accept")) {
            event.setCanceled(true);
            pending.remove(target.getUUID());
            resolveAccept(target, req);
        } else if (msg.equals("i decline")) {
            event.setCanceled(true);
            pending.remove(target.getUUID());
            ServerPlayer caster = target.server.getPlayerList().getPlayer(req.casterUUID());
            if (caster != null) AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.text.declined", "%s declined.", String.valueOf(target.getName().getString())).withColor(0xFFff124d));
        }
    }
    private static void resolveAccept(ServerPlayer target, PendingRequest req) {
        ServerPlayer caster = target.server.getPlayerList().getPlayer(req.casterUUID());
        if (caster == null) {
            AbilityUtil.sendActionBar(target, Component.translatableWithFallback("lotmcraft.text.the_broker_is_no_longer_online", "The broker is no longer online.").withColor(0xFFff124d));
            return;
        }
        for (ItemStack stack : caster.getInventory().items) {
            if (!(stack.getItem() instanceof ContractItem)) continue;
            ContractData data = ContractItem.readData(stack);
            if (!data.isActive() || data.hasBothParties()) continue;
            if (!req.contractUUID().equals(data.contractUUID())) continue;
            if (data.getPartyA() == null) {
                data.setPartyA(target.getUUID());
                data.setPartyAName(target.getName().getString());
            } else {
                data.setPartyB(target.getUUID());
                data.setPartyBName(target.getName().getString());
            }
            if (data.hasBothParties()) {
                ContractFinalizer.activate(data);
                AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.text.contract_formed", "Contract formed.").withColor(0xFFa3070c));
                AbilityUtil.sendActionBar(target, Component.translatableWithFallback("lotmcraft.text.contract_formed", "Contract formed.").withColor(0xFFa3070c));
            }
            else {AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.text.has_joined_one_role_remains", "%s has joined. One role remains.", String.valueOf(target.getName().getString())).withColor(0xFFa3070c));}
            ContractItem.writeData(stack, data);
            return;
        }
        AbilityUtil.sendActionBar(target, Component.translatableWithFallback("lotmcraft.text.that_contract_could_no_longer_be", "That contract could no longer be found.").withColor(0xFFa3070c));
    }

    public static void assignNpc(ServerPlayer caster, LivingEntity npc, UUID contractUUID) {
        for (ItemStack stack : caster.getInventory().items) {
            if (!(stack.getItem() instanceof ContractItem)) continue;
            ContractData data = ContractItem.readData(stack);
            if (!data.isActive() || data.hasBothParties() || !contractUUID.equals(data.contractUUID()) || !caster.getUUID().equals(data.getPartyA())) {
                continue;
            }
            if (!NpcContractHandler.canAccept(caster, npc, data)) {return;}
            NpcContractHandler.sign(caster, npc, stack, data);
            return;
        }
        AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.text.that_contract_could_no_longer_be", "That contract could no longer be found.").withColor(0xFFa3070c));
    }

}