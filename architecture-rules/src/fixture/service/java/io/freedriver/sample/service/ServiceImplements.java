package io.freedriver.sample.service;

import io.freedriver.sample.api.LocalApi;

public class ServiceImplements implements LocalApi {
    @Override
    public String name() {
        return "service";
    }
}
