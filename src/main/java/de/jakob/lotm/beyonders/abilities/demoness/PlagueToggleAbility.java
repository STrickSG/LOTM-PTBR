package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.Affliction;
import de.jakob.lotm.beyonders.abilities.demoness.common.CustomPlague;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlagueToggleAbility extends ToggleAbility {

    public static final String ID = "plague_toggle_ability";
    public static final String SLOT = "plague";

    private record Choice(Affliction.Type type, @Nullable CustomPlague custom) {
        // CustomPlague holds an int[], so record equality was identity: picking the same custom plague again never turned it off
        boolean same(@Nullable Choice other) {
            if (other == null || other.type != type) return false;
            if (custom == null || other.custom == null) return custom == other.custom;
            return custom.name().equalsIgnoreCase(other.custom.name());
        }
    }

    private static final Map<UUID, Choice> CHOICES = EntityCleanup.track(new ConcurrentHashMap<>());

    public PlagueToggleAbility(String id) {
        super(id, "plague", "disease");
        clientTicks = false;
        tickRate = 20;
        shouldBeHidden = true;
        canBeCopied = false;
        canBeReplicated = false;
        canBeShared = false;
        canBeUsedInArtifact = false;
        hasOptimalDistance = false;
        interactionRadius = 60;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 60;
    }

    @Nullable
    public static PlagueToggleAbility get() {
        return LOTMCraft.abilityHandler != null && LOTMCraft.abilityHandler.getById(ID) instanceof PlagueToggleAbility toggle ? toggle : null;
    }

    public static void choose(ServerLevel level, LivingEntity entity, Affliction.Type type, @Nullable CustomPlague custom, Ability source) {
        PlagueToggleAbility toggle = get();
        if (toggle == null) return;
        Choice wanted = new Choice(type, custom);
        if (toggle.isActiveForEntity(entity)) {
            Choice current = CHOICES.get(entity.getUUID());
            if (wanted.same(current)) {
                toggle.forceCancel(level, entity);
                return;
            }
            CHOICES.put(entity.getUUID(), wanted);
            spread(entity, wanted, AbilityUtil.getSeqWithArt(entity, source), source.multiplier(entity));
            return;
        }
        CHOICES.put(entity.getUUID(), wanted);
        toggle.useAbility(level, entity, true, false, false, false);
    }

    @Nullable
    public static Affliction.Type activeType(LivingEntity entity) {
        PlagueToggleAbility toggle = get();
        if (toggle == null || !toggle.isActiveForEntity(entity)) return null;
        Choice choice = CHOICES.get(entity.getUUID());
        return choice == null ? null : choice.type;
    }

    private static void spread(LivingEntity entity, Choice choice, int sequence, float power) {
        double radius = choice.custom != null ? choice.custom.radius() : sequence <= 3 ? 2000 : 200;
        double speed = choice.custom != null ? 1.5 + choice.custom.get(CustomPlague.Stat.VIRULENCE) : sequence <= 3 ? 30.0 : 3.0;
        Affliction.stopCloud(entity, SLOT);
        Affliction.startCloud(SLOT, new Affliction.Cloud(entity, choice.type, choice.custom, sequence, power, radius, speed, true, 0));
        Component name = choice.custom != null ? Component.literal(choice.custom.name()) : Component.translatable("ability.lotmcraft.plague." + choice.type.name().toLowerCase(Locale.ROOT));
        DemonessUtil.msg(entity, DemonessUtil.PLAGUE_COLOR, "ability.lotmcraft.plague.spreading", name);
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        Choice choice = CHOICES.getOrDefault(entity.getUUID(), new Choice(Affliction.Type.SAPPING, null));
        spread(entity, choice, AbilityUtil.getSeqWithArt(entity, this), multiplier(entity));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        if (!entity.isAlive() || !hasAbility(entity, true)) {
            forceCancel((ServerLevel) level, entity);
            return;
        }
        if (Affliction.cloud(entity, SLOT) != null) return;
        Choice choice = CHOICES.get(entity.getUUID());
        if (choice != null) spread(entity, choice, AbilityUtil.getSeqWithArt(entity, this), multiplier(entity));
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        Affliction.stopCloud(entity, SLOT);
        DemonessUtil.msg(entity, DemonessUtil.PLAGUE_COLOR, "ability.lotmcraft.plague.off");
    }
}
