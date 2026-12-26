package de.jakob.lotm.beyonders.abilities.sun.notarization.contract;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.sun.notarization.contract.event.ContractBreachedEvent;
import de.jakob.lotm.beyonders.abilities.sun.notarization.contract.event.ContractFulfilledEvent;
import de.jakob.lotm.beyonders.abilities.sun.notarization.net.Candidate;
import de.jakob.lotm.gui.custom.notarization.ContractMenu;
import de.jakob.lotm.network.packets.toServer.CreateContractPayload;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

import java.util.*;

public final class ContractManager {
    private static final Map<UUID, Contract> PENDING = new LinkedHashMap<>();
    private static final String SEAL_CAUSE = "contract_seal";
    private ContractManager() {}

    public static void reset() { PENDING.clear(); }

    private static long now(MinecraftServer s) { return s.overworld().getGameTime(); }
    private static ServerPlayer player(MinecraftServer s, UUID id) { return s.getPlayerList().getPlayer(id); }
    private static MutableComponent prefix() { return Component.literal("☀ ").withStyle(ChatFormatting.GOLD); }

    private static void fail(ServerPlayer p, String key) {
        AbilityUtil.sendActionBar(p, prefix().append(Component.translatable(key).withStyle(ChatFormatting.RED)));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8f, 1f);
    }

    private static void tellAll(MinecraftServer s, Contract c, Component m) {
        for (UUID u : new LinkedHashSet<>(List.of(c.partyA, c.partyB, c.notary))) {
            ServerPlayer p = player(s, u);
            if (p != null) AbilityUtil.sendActionBar(p, m);
        }
    }

    public static boolean isSelectable(ServerPlayer caster, ServerPlayer t) {
        if (t == caster) return true;
        return t.isAlive() && !t.isSpectator() && t.level() == caster.level()
                && t.distanceToSqr(caster) <= ContractRules.SELECT_RANGE * ContractRules.SELECT_RANGE;
    }

    public static List<Candidate> candidates(ServerPlayer caster) {
        List<Candidate> out = new ArrayList<>();
        for (ServerPlayer p : caster.server.getPlayerList().getPlayers())
            if (isSelectable(caster, p))
                out.add(new Candidate(p.getUUID(), p.getGameProfile().getName(), SequenceApi.sequenceOf(p), p.getInventory().items));
        return out;
    }

    private static boolean hasPending(UUID u) {
        for (Contract c : PENDING.values()) if (c.involves(u) || c.notary.equals(u)) return true;
        return false;
    }

    @org.jetbrains.annotations.Nullable
    private static ResourceLocation parseItem(String raw) {
        ResourceLocation id = ResourceLocation.tryParse(raw);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id) || BuiltInRegistries.ITEM.get(id) == Items.AIR) return null;
        return id;
    }

    public static void handleCreateRequest(ServerPlayer caster, CreateContractPayload req) {
        MinecraftServer server = caster.server;
        long now = now(server);
        if (!(caster.containerMenu instanceof ContractMenu menu)) return;

        ContractAction action = ContractAction.byId(req.actionId());
        ContractPenalty penalty = ContractPenalty.byId(req.penaltyId());
        ServerPlayer a = player(server, req.partyA()), b = player(server, req.partyB());
        int notarySeq = SequenceApi.sequenceOf(caster);
        if (action == null || a == null || b == null) { fail(caster, "contractnotary.fail.invalid"); return; }
        if (a == b) { fail(caster, "contractnotary.fail.same"); return; }
        if (!isSelectable(caster, a) || !isSelectable(caster, b)) { fail(caster, "contractnotary.fail.range"); return; }
        if (req.seconds() < ContractRules.MIN_SECONDS) { fail(caster, "contractnotary.fail.duration"); return; }
        if (!penalty.availableTo(notarySeq) || (penalty == ContractPenalty.DEATH_WITHOUT_RECOURSE && !menu.holy())) {
            fail(caster, "contractnotary.fail.invalid"); return;
        }

        ResourceLocation itemA = null, itemB = null;
        if (action.needsItems()) {
            itemA = parseItem(req.itemA());
            itemB = parseItem(req.itemB());
            if (itemA == null || itemB == null) { fail(caster, "contractnotary.fail.item"); return; }
        }
        BlockPos pos = action.needsPosition() ? req.pos() : null;
        if (action == ContractAction.NOT_BREAK_ALLIANCE && !AllyUtil.areAllies(a, b)) { fail(caster, "contractnotary.fail.not_allied"); return; }
        if (action == ContractAction.NOT_ALLY && AllyUtil.areAllies(a, b)) { fail(caster, "contractnotary.fail.already_allied"); return; }

        if (hasPending(caster.getUUID()) || hasPending(a.getUUID()) || hasPending(b.getUUID())) {
            fail(caster, "contractnotary.fail.busy"); return;
        }
        for (Contract c : ContractSavedData.get(server).active.values())
            if (c.partyA.equals(a.getUUID()) && c.partyB.equals(b.getUUID()) && c.action == action) {
                fail(caster, "contractnotary.fail.duplicate"); return;
            }

        Contract c = new Contract(UUID.randomUUID(), a.getUUID(), a.getGameProfile().getName(), b.getUUID(),
                b.getGameProfile().getName(), caster.getUUID(), caster.getGameProfile().getName(), action, itemA, itemB,
                pos, a.level().dimension().location().toString(), req.seconds(), penalty, req.unless(), menu.holy(), notarySeq);
        c.seqA = SequenceApi.sequenceOf(a);
        c.seqB = SequenceApi.sequenceOf(b);
        c.confirmDeadline = now + ContractRules.CONFIRM_TICKS;
        PENDING.put(c.id, c);
        caster.closeContainer();

        Component header = prefix().append(Component.translatable(c.holy ? "contractnotary.msg.proposed_holy" : "contractnotary.msg.proposed", c.notaryName)
                .withStyle(ChatFormatting.YELLOW));
        Component body = Component.literal("  ").append(c.sentence());
        for (UUID u : new LinkedHashSet<>(List.of(c.partyA, c.partyB, c.notary))) {
            ServerPlayer p = player(server, u);
            if (p == null) continue;
            p.sendSystemMessage(header); p.sendSystemMessage(body);
        }
        ContractFx.proposed(a);
        ContractFx.proposed(b);
    }

    private static Contract pendingFor(UUID u) {
        for (Contract c : PENDING.values()) if (c.involves(u)) return c;
        return null;
    }

    public static void onChat(ServerPlayer p, String raw) {
        String t = raw.trim();
        if (t.equalsIgnoreCase("dissolve")) { onDissolve(p); return; }
        boolean yes = t.equalsIgnoreCase("yes"), no = t.equalsIgnoreCase("no");
        if (!yes && !no) return;
        Contract c = pendingFor(p.getUUID());
        if (c == null) return;
        MinecraftServer s = p.server;
        if (no) {
            PENDING.remove(c.id);
            tellAll(s, c, prefix().append(Component.translatable("contractnotary.msg.declined", p.getGameProfile().getName()).withStyle(ChatFormatting.RED)));
            ContractFx.cancelled(p);
            return;
        }
        if (c.partyA.equals(p.getUUID())) c.confirmedA = true; else c.confirmedB = true;
        tellAll(s, c, prefix().append(Component.translatable("contractnotary.msg.accepted", p.getGameProfile().getName()).withStyle(ChatFormatting.GREEN)));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.3f);
        if (c.confirmedA && c.confirmedB) activate(s, c);
    }

    private static void onDissolve(ServerPlayer p) {
        MinecraftServer s = p.server;
        ContractSavedData data = ContractSavedData.get(s);
        for (Contract c : new ArrayList<>(data.active.values())) {
            if (!c.unless || !c.involves(p.getUUID())) continue;
            if (c.partyA.equals(p.getUUID())) c.dissolveA = true; else c.dissolveB = true;
            data.setDirty();
            if (c.dissolveA && c.dissolveB) {
                data.active.remove(c.id);
                tellAll(s, c, prefix().append(Component.translatable("contractnotary.msg.dissolved").withStyle(ChatFormatting.AQUA)));
                for (UUID u : List.of(c.partyA, c.partyB)) { ServerPlayer q = player(s, u); if (q != null) ContractFx.cancelled(q); }
            } else {
                tellAll(s, c, prefix().append(Component.translatable("contractnotary.msg.dissolve_asked", p.getGameProfile().getName())
                        .withStyle(ChatFormatting.AQUA)));
            }
            return;
        }
    }

    private static void activate(MinecraftServer s, Contract c) {
        PENDING.remove(c.id);
        long now = now(s);
        c.endTick = now + c.seconds * 20L;
        c.graceUntil = now + ContractRules.NEAR_GRACE_TICKS;
        ServerPlayer a = player(s, c.partyA), b = player(s, c.partyB);
        if (a != null) c.seqA = SequenceApi.sequenceOf(a);
        if (b != null) c.seqB = SequenceApi.sequenceOf(b);
        ContractSavedData data = ContractSavedData.get(s);
        data.active.put(c.id, c);
        data.setDirty();
        tellAll(s, c, prefix().append(Component.translatable(c.holy ? "contractnotary.msg.sealed_holy" : "contractnotary.msg.sealed")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        tellAll(s, c, Component.literal("  ").append(c.sentence()));
        if (c.action == ContractAction.NOT_BE_NEAR || c.action == ContractAction.NOT_GO_NEAR)
            tellAll(s, c, Component.translatable("contractnotary.msg.grace").withStyle(ChatFormatting.GRAY));
        if (c.unless)
            tellAll(s, c, Component.translatable("contractnotary.msg.unless_hint").withStyle(ChatFormatting.GRAY));
        ContractFx.sealed(a, b);
    }

    public static void tick(MinecraftServer s) {
        long now = now(s);
        if (!PENDING.isEmpty()) {
            for (Contract c : new ArrayList<>(PENDING.values())) {
                if (now > c.confirmDeadline) {
                    PENDING.remove(c.id);
                    tellAll(s, c, prefix().append(Component.translatable("contractnotary.msg.expired").withStyle(ChatFormatting.RED)));
                } else if (now % 20 == 0) {
                    int left = (int) ((c.confirmDeadline - now) / 20);
                    for (UUID u : List.of(c.partyA, c.partyB)) {
                        boolean done = u.equals(c.partyA) ? c.confirmedA : c.confirmedB;
                        ServerPlayer p = player(s, u);
                        if (p != null && !done)
                            AbilityUtil.sendActionBar(p, Component.translatable("contractnotary.msg.confirm_bar", left).withStyle(ChatFormatting.GOLD));
                    }
                }
            }
        }
        if (now % 20 == 0) enforceSeals(s, now);
        if (now % 5 != 0) return;

        ContractSavedData data = ContractSavedData.get(s);
        if (data.active.isEmpty()) return;
        double nr = ContractRules.NEAR_RADIUS * ContractRules.NEAR_RADIUS;
        for (Contract c : new ArrayList<>(data.active.values())) {
            ServerPlayer a = player(s, c.partyA), b = player(s, c.partyB);
            if (now >= c.graceUntil && a != null) {
                if (c.action == ContractAction.NOT_BE_NEAR && b != null && a.level() == b.level() && a.distanceToSqr(b) < nr) {
                    breach(s, c, Component.translatable("contractnotary.reason.near"), true, false); continue;
                }
                if (c.action == ContractAction.NOT_GO_NEAR && c.pos != null
                        && a.level().dimension().location().toString().equals(c.dimension)
                        && a.distanceToSqr(Vec3.atCenterOf(c.pos)) < nr) {
                    breach(s, c, Component.translatable("contractnotary.reason.went_near"), true, false); continue;
                }
            }
            if (a != null && b != null) {
                if (c.action == ContractAction.NOT_BREAK_ALLIANCE && !AllyUtil.areAllies(a, b)) {
                    breach(s, c, Component.translatable("contractnotary.reason.alliance_broken"), true, false); continue;
                }
                if (c.action == ContractAction.NOT_ALLY && AllyUtil.areAllies(a, b)) {
                    breach(s, c, Component.translatable("contractnotary.reason.allied"), true, false); continue;
                }
            }
            if (now >= c.endTick) {
                if (c.action == ContractAction.EXCHANGE) {
                    if (c.givenA && c.givenB) fulfill(s, c);
                    else breach(s, c, Component.translatable("contractnotary.reason.timeout"), !c.givenA, !c.givenB);
                } else {
                    fulfill(s, c);
                }
                continue;
            }
            if (now % 40 == 0 && a != null) ContractFx.aura(a);
            if (now % 20 == 0) {
                long left = (c.endTick - now + 19) / 20;
                if (c.action.isDeadline() || left <= 60 || left % 10 == 0) {
                    Component bar = Component.translatable("contractnotary.msg.remaining", ContractRules.formatDuration(Math.max(1, left)))
                            .withStyle(ChatFormatting.GOLD);
                    if (a != null) AbilityUtil.sendActionBar(a, bar);
                    if (c.action.bindsBoth() && b != null) AbilityUtil.sendActionBar(b, bar);
                }
            }
        }
    }

    private static void enforceSeals(MinecraftServer s, long now) {
        ContractSavedData data = ContractSavedData.get(s);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (!data.hasSealRecord(p.getUUID())) continue;
            var disabled = p.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT);
            if (data.isSealed(p.getUUID(), now)) {
                disabled.disableAbilityUsage(SEAL_CAUSE);
            } else {
                disabled.enableAbilityUsage(SEAL_CAUSE);
                data.clearSeal(p.getUUID());
                AbilityUtil.sendActionBar(p, prefix().append(Component.translatable("contractnotary.msg.unsealed").withStyle(ChatFormatting.GRAY)));
            }
        }
    }

    public static void onToss(ServerPlayer p, ItemEntity drop) {
        MinecraftServer s = p.server;
        ContractSavedData data = ContractSavedData.get(s);
        if (data.active.isEmpty()) return;
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(drop.getItem().getItem());
        long now = now(s);
        double r = ContractRules.DROP_RADIUS * ContractRules.DROP_RADIUS;
        for (Contract c : new ArrayList<>(data.active.values())) {
            if (c.action != ContractAction.EXCHANGE || now >= c.endTick) continue;
            boolean isA = c.partyA.equals(p.getUUID()), isB = c.partyB.equals(p.getUUID());
            if (!isA && !isB) continue;
            if ((isA && (c.givenA || !key.equals(c.itemA))) || (isB && (c.givenB || !key.equals(c.itemB)))) continue;
            ServerPlayer other = player(s, isA ? c.partyB : c.partyA);
            if (other == null || other.level() != p.level() || other.distanceToSqr(drop) > r) continue;
            if (isA) c.givenA = true; else c.givenB = true;
            data.setDirty();
            tellAll(s, c, prefix().append(Component.translatable("contractnotary.msg.given", p.getGameProfile().getName(), drop.getItem().getHoverName())
                    .withStyle(ChatFormatting.GREEN)));
            if (c.givenA && c.givenB) fulfill(s, c);
            return;
        }
    }

    public static void onHarm(ServerPlayer victim, Entity attacker, boolean lethal, float amount) {
        if (!(attacker instanceof ServerPlayer atk) || atk == victim) return;
        MinecraftServer s = victim.server;
        ContractSavedData data = ContractSavedData.get(s);
        if (data.active.isEmpty()) return;
        for (Contract c : new ArrayList<>(data.active.values())) {
            if (!c.partyA.equals(atk.getUUID()) || !c.partyB.equals(victim.getUUID())) continue;
            if (c.action == ContractAction.NOT_KILL && lethal)
                breach(s, c, Component.translatable("contractnotary.reason.killed"), true, false);
            else if (c.action == ContractAction.NOT_DAMAGE && (lethal || amount > 0))
                breach(s, c, Component.translatable("contractnotary.reason.harmed"), true, false);
        }
    }

    public static void onLogout(ServerPlayer p) {
        for (Contract c : new ArrayList<>(PENDING.values()))
            if (c.involves(p.getUUID()) || c.notary.equals(p.getUUID())) {
                PENDING.remove(c.id);
                tellAll(p.server, c, prefix().append(Component.translatable("contractnotary.msg.expired").withStyle(ChatFormatting.RED)));
            }
    }

    public static void onLogin(ServerPlayer p) {
        ContractSavedData data = ContractSavedData.get(p.server);
        Contract owed = data.takeOwedPenalty(p.getUUID());
        if (owed != null) BreachPenalty.apply(p, owed);
    }

    public static void onTrueDeath(ServerPlayer p) {
        ContractSavedData.get(p.server).clearBreaker(p.getUUID());
    }

    private static void fulfill(MinecraftServer s, Contract c) {
        ContractSavedData data = ContractSavedData.get(s);
        if (data.active.remove(c.id) == null) return;
        data.addOrderPoints(c.notary, c.holy ? 5 : 1);
        data.setDirty();
        NeoForge.EVENT_BUS.post(new ContractFulfilledEvent(c));
        tellAll(s, c, prefix().append(Component.translatable("contractnotary.msg.fulfilled", c.nameA).withStyle(ChatFormatting.GREEN)));
        for (UUID u : List.of(c.partyA, c.partyB)) { ServerPlayer p = player(s, u); if (p != null) ContractFx.fulfilled(p); }
    }

    private static void breach(MinecraftServer s, Contract c, Component reason, boolean aBroke, boolean bBroke) {
        ContractSavedData data = ContractSavedData.get(s);
        if (data.active.remove(c.id) == null) return;
        data.setDirty();
        NeoForge.EVENT_BUS.post(new ContractBreachedEvent(c, aBroke && bBroke ? 2 : 1, false));

        List<UUID> breakers = new ArrayList<>();
        if (aBroke) breakers.add(c.partyA);
        if (bBroke) breakers.add(c.partyB);
        for (UUID u : breakers) {
            String name = u.equals(c.partyA) ? c.nameA : c.nameB;
            tellAll(s, c, prefix().append(Component.translatable("contractnotary.msg.breached", name, reason).withStyle(ChatFormatting.RED, ChatFormatting.BOLD)));
            data.markBreaker(u);
            ServerPlayer breaker = player(s, u);
            if (breaker != null) BreachPenalty.apply(breaker, c);
            else data.owePenalty(u, c);
        }
        if (breakers.size() == 1) {
            ServerPlayer keeper = player(s, aBroke ? c.partyB : c.partyA);
            if (keeper != null) BreachPenalty.empower(keeper, c);
        }
    }
}
