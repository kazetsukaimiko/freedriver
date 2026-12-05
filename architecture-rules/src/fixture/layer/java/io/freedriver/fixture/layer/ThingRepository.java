package io.freedriver.fixture.layer;

import com.mongodb.client.MongoClient;

public class ThingRepository {
    private final MongoClient client;

    public ThingRepository(MongoClient client) {
        this.client = client;
    }

    public String name() {
        return client.name();
    }
}
