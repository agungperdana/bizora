package com.adp.bizora.security.domain;

import java.util.Objects;
import java.util.UUID;

public record RoleId(UUID value) {
    public RoleId {
        Objects.requireNonNull(value, "Role id is required");
    }
}
