package io.freedriver.fixture.roles.leak;

import io.freedriver.fixture.roles.adapter.Edge;

public class Leak {
    private final Edge edge;

    public Leak(Edge edge) {
        this.edge = edge;
    }

    public String name() {
        return edge.name();
    }
}
