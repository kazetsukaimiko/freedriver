package io.freedriver.sample.impl.memory;

import io.freedriver.sample.api.LocalApi;

public class MemoryAdapter implements LocalApi {
    @Override
    public String name() {
        return "memory";
    }
}
