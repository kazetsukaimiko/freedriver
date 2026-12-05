package io.freedriver.sample.service;

import io.freedriver.other.service.RemoteService;

public class UsesRemoteService {
    private final RemoteService remote;

    public UsesRemoteService(RemoteService remote) {
        this.remote = remote;
    }

    public String name() {
        return remote.name();
    }
}
