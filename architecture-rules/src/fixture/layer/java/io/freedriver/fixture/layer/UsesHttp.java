package io.freedriver.fixture.layer;

import java.net.http.HttpClient;

public class UsesHttp {
    private final HttpClient client;

    public UsesHttp(HttpClient client) {
        this.client = client;
    }
}
