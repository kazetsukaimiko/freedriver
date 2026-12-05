package io.freedriver.fixture.layer;

import com.mongodb.client.MongoClient;

public class UsesMongo {
    private final MongoClient client;

    public UsesMongo(MongoClient client) {
        this.client = client;
    }

    public String name() {
        return client.name();
    }
}
