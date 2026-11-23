package de.jakob.lotm.util.helper.subordinates;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import org.jetbrains.annotations.Nullable;

public class SubordinateComponent {
    private boolean isSubordinate = false;
    private String controllerUUID = "";
    private boolean followMode = true;
    private boolean shouldAttack = true;
    @Nullable
    private BlockPos stayPos = null;

    public SubordinateComponent() {}

    public boolean isSubordinate() { return isSubordinate; }
    public void setSubordinate(boolean subordinate) { this.isSubordinate = subordinate; }
    public String getControllerUUID() { return controllerUUID; }
    public void setControllerUUID(String controllerUUID) { this.controllerUUID = controllerUUID == null ? "" : controllerUUID; }
    public boolean isFollowMode() { return followMode; }
    public void setFollowMode(boolean followMode) { this.followMode = followMode; }
    public boolean shouldAttack() { return shouldAttack; }
    public void setShouldAttack(boolean shouldAttack) { this.shouldAttack = shouldAttack; }
    @Nullable public BlockPos getStayPos() { return stayPos; }
    public void setStayPos(@Nullable BlockPos stayPos) { this.stayPos = stayPos; }

    public boolean isControlledBy(String uuid) {
        return isSubordinate && !controllerUUID.isEmpty() && controllerUUID.equals(uuid);
    }

    public void clear() {
        isSubordinate = false;
        controllerUUID = "";
        followMode = true;
        shouldAttack = true;
        stayPos = null;
    }

    public static final IAttachmentSerializer<CompoundTag, SubordinateComponent> SERIALIZER =
            new IAttachmentSerializer<>() {
                @Override
                public SubordinateComponent read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider lookup) {
                    SubordinateComponent component = new SubordinateComponent();
                    component.isSubordinate = tag.getBoolean("isSubordinate");
                    component.controllerUUID = tag.getString("controllerUUID");
                    component.followMode = !tag.contains("followMode") || tag.getBoolean("followMode");
                    component.shouldAttack = !tag.contains("shouldAttack") || tag.getBoolean("shouldAttack");
                    if (tag.contains("stayPos")) component.stayPos = BlockPos.of(tag.getLong("stayPos"));
                    return component;
                }

                @Override
                public CompoundTag write(SubordinateComponent component, HolderLookup.Provider lookup) {
                    CompoundTag tag = new CompoundTag();
                    tag.putBoolean("isSubordinate", component.isSubordinate);
                    tag.putString("controllerUUID", component.controllerUUID);
                    tag.putBoolean("followMode", component.followMode);
                    tag.putBoolean("shouldAttack", component.shouldAttack);
                    if (component.stayPos != null) tag.putLong("stayPos", component.stayPos.asLong());
                    return tag;
                }
            };
}
