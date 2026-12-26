package de.jakob.lotm.beyonders.abilities.paragon;

import net.minecraft.core.particles.ParticleTypes;
import de.jakob.lotm.network.packets.toClient.ParagonVfxPacket;
import de.jakob.lotm.beyonders.abilities.paragon.handler.ParagonVfx;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.paragon.handler.PrinciplesAuthorityHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class PrinciplesAuthorityAbility extends SelectableAbility {
    public PrinciplesAuthorityAbility(String id) {
        super(id, 5f);
        canBeCopied = false;
        canBeShared = false;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 2000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.principles_authority.negate_gravity",
                "ability.lotmcraft.principles_authority.increase_gravity",
                "ability.lotmcraft.principles_authority.third_law",
                "ability.lotmcraft.principles_authority.electromagnetic",
                "ability.lotmcraft.principles_authority.enhance_reality",
                "ability.lotmcraft.principles_authority.manipulate_combustion"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        PrinciplesAuthorityHandler.Principle[] principles = PrinciplesAuthorityHandler.Principle.values();
        if (abilityIndex < 0 || abilityIndex >= principles.length) return;
        PrinciplesAuthorityHandler.create(serverLevel, entity, principles[abilityIndex]);
        switch (principles[abilityIndex]) {
            case NEGATE_GRAVITY -> ParagonVfx.zone(serverLevel, ParagonVfxPacket.NGRAV, entity.position(), entity.getYRot());
            case INCREASE_GRAVITY -> ParagonVfx.zone(serverLevel, ParagonVfxPacket.INGRAV, entity.position(), entity.getYRot());
            case THIRD_LAW -> ParagonVfx.zone(serverLevel, ParagonVfxPacket.DISTORT_LAW, entity.position(), entity.getYRot());
            case ELECTROMAGNETIC -> ParagonVfx.zone(serverLevel, ParagonVfxPacket.DISTORT_E, entity.position(), entity.getYRot());
            case ENHANCE_REALITY -> ParagonVfx.enhanceReality(serverLevel, entity);
            case MANIPULATE_COMBUSTION -> serverLevel.sendParticles(ParticleTypes.FLAME, entity.getX(), entity.getY() + 1, entity.getZ(), 80, 4, 1, 4, 0.05);
        }
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 2f, 0.6f);
    }
}
