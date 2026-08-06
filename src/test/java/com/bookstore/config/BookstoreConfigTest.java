package com.bookstore.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BookstoreConfigTest {
    @Test
    void defaultsReturnConfiguredValues() {
        BookstoreConfig config = new BookstoreConfig();
        assertThat(config.getMongoUri()).isNotBlank();
        assertThat(config.getDatabaseName()).isEqualTo("bookstore");
        assertThat(config.getCollectionName()).isEqualTo("books");
    }

    @Test
    void customConfigOverwritesDefaults() {
        BookstoreConfig config = new BookstoreConfig("mongodb://foo:27017", "db", "collection");
        assertThat(config.getMongoUri()).isEqualTo("mongodb://foo:27017");
        assertThat(config.getDatabaseName()).isEqualTo("db");
        assertThat(config.getCollectionName()).isEqualTo("collection");
    }
}
