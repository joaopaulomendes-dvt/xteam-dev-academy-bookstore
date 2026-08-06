package com.bookstore.persistence;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;

import java.util.Optional;

public final class MongoConnection {
    private static final String DEFAULT_URI = "mongodb://mongodb:27017";
    private static volatile String overrideUri;
    private static volatile MongoClient client;

    private MongoConnection() {
    }

    public static synchronized MongoClient client() {
        if (client == null) {
            client = MongoClients.create(resolveUri());
        }
        return client;
    }

    private static String resolveUri() {
        if (overrideUri != null && !overrideUri.isBlank()) {
            return overrideUri;
        }
        return Optional.ofNullable(System.getenv("MONGODB_URI")).orElse(DEFAULT_URI);
    }

    public static synchronized void overrideUri(String uri) {
        overrideUri = uri;
        resetClient();
    }

    public static synchronized void reset() {
        overrideUri = null;
        resetClient();
    }

    public static synchronized void close() {
        resetClient();
    }

    private static void resetClient() {
        if (client != null) {
            client.close();
            client = null;
        }
    }
}
