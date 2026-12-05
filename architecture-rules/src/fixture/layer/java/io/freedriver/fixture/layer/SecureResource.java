package io.freedriver.fixture.layer;

import io.quarkus.security.identity.SecurityIdentity;

public class SecureResource {
    private final SecurityIdentity identity;

    public SecureResource(SecurityIdentity identity) {
        this.identity = identity;
    }

    public String principal() {
        return identity.getPrincipal();
    }
}
