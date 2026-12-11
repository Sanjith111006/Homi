package com.homi.common.web;

import jakarta.annotation.Nullable;
import java.util.UUID;

/**
 * API.md §7.1 {@code UserRef}: a member shown by name and avatar colour. A user who left or no
 * longer exists is a "Former member" (DR-03): {@code formerMember = true}, other fields null.
 */
public record UserRef(@Nullable UUID id, @Nullable String name, @Nullable Integer colourIndex,
                      boolean formerMember) {

    public static UserRef member(UUID id, String name, int colourIndex) {
        return new UserRef(id, name, colourIndex, false);
    }

    public static UserRef former() {
        return new UserRef(null, null, null, true);
    }
}
