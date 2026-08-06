package com.bookstore.config;

public class BookstoreConfig {
    private final String mongoUri;
    private final String databaseName;
    private final String collectionName;

    public BookstoreConfig() {
        this(
            getEnv("MONGO_URI", "mongodb://mongodb:27017"),
            getEnv("MONGO_DB", "bookstore"),
            getEnv("BOOK_COLLECTION", "books")
        );
    }

    public BookstoreConfig(String mongoUri, String databaseName, String collectionName) {
        this.mongoUri = mongoUri;
        this.databaseName = databaseName;
        this.collectionName = collectionName;
    }

    public String getMongoUri() {
        return mongoUri;
    }

    public String getDatabaseName() {
        return databaseName;
    }

    public String getCollectionName() {
        return collectionName;
    }

    private static String getEnv(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
