package io.freedriver.fixture.layer;

import io.quarkus.security.identity.SecurityIdentity;

public class UsesIdentity {
    private final SecurityIdentity identity;

    public UsesIdentity(SecurityIdentity identity) {
        this.identity = identity;
    }

    public String principal() {
        return identity.getPrincipal();
    }
}
