package io.freedriver.fixture.layer;

import jakarta.ws.rs.GET;

public class NotedResource {
    @GET
    public String read() {
        return "noted";
    }
}
