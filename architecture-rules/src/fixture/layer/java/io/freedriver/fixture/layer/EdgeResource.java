package io.freedriver.fixture.layer;

import jakarta.ws.rs.Path;

public class EdgeResource {
    private final Path path;

    public EdgeResource(Path path) {
        this.path = path;
    }
}
