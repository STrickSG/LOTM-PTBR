package de.jakob.lotm.rewards;

import com.mojang.authlib.GameProfile;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;

/**
 * A contest winner. Matched by UUID when one was given and the server runs in online mode; otherwise (no UUID
 * provided, or an offline-mode server where UUIDs are derived from the name) by username, ignoring case.
 */
public record RewardOwner(String name, @Nullable UUID uuid) {

    public static RewardOwner of(String name) {
        return new RewardOwner(name, null);
    }

    public static RewardOwner of(String name, @Nullable String uuid) {
        return new RewardOwner(name, uuid == null || uuid.isBlank() ? null : UUID.fromString(uuid.trim()));
    }

    public boolean matches(GameProfile profile, boolean onlineMode) {
        if (uuid != null && onlineMode) return uuid.equals(profile.getId());
        return profile.getName() != null && profile.getName().toLowerCase(Locale.ROOT).equals(name.toLowerCase(Locale.ROOT));
    }

    @Override
    public String toString() {
        return uuid == null ? name : name + " (" + uuid + ")";
    }
}
