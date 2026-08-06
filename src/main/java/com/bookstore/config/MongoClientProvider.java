package com.bookstore.config;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;

import java.util.concurrent.atomic.AtomicBoolean;

public class MongoClientProvider implements AutoCloseable {
    private final String connectionString;
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private volatile MongoClient client;

    public MongoClientProvider(BookstoreConfig config) {
        this(config.getMongoUri());
    }

    public MongoClientProvider(String connectionString) {
        this.connectionString = connectionString;
    }

    public MongoClient getClient() {
        MongoClient existing = client;
        if (existing == null) {
            synchronized (this) {
                if (client == null) {
                    client = MongoClients.create(connectionString);
                }
                existing = client;
            }
        }
        return existing;
    }

    @Override
    public void close() {
        if (client != null && closed.compareAndSet(false, true)) {
            client.close();
        }
    }
}
