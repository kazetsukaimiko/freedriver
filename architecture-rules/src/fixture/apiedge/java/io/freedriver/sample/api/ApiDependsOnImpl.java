package io.freedriver.sample.api;

import io.freedriver.sample.impl.memory.MemoryAdapter;

public interface ApiDependsOnImpl {
    MemoryAdapter adapter();
}
