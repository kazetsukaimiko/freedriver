package io.freedriver.fixture.roles.app;

import io.freedriver.fixture.roles.port.Store;

public class Core {
    private final Store store;

    public Core(Store store) {
        this.store = store;
    }

    public String name() {
        return store.name();
    }
}
