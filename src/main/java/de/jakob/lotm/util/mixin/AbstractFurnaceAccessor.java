package de.jakob.lotm.util.mixin;

import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractFurnaceBlockEntity.class)
public interface AbstractFurnaceAccessor {
    @Accessor("litTime")
    int getLitTime();

    @Accessor("litTime")
    void setLitTime(int litTime);

    @Accessor("litDuration")
    void setLitDuration(int litDuration);
}
