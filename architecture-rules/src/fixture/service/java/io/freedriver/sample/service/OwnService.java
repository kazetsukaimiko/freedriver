package io.freedriver.sample.service;

import io.freedriver.sample.api.RemoteApi;
import java.util.List;

public class OwnService {
    private final RemoteApi api;

    public OwnService(RemoteApi api) {
        this.api = api;
    }

    public List<String> names() {
        return List.of(api.name());
    }
}
