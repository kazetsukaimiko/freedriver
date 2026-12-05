package io.freedriver.fixture.layer;

import jakarta.ws.rs.Path;

public class UsesJaxRs {
    private final Path path;

    public UsesJaxRs(Path path) {
        this.path = path;
    }
}
