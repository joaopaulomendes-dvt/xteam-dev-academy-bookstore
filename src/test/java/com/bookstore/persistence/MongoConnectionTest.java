package com.bookstore.persistence;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertSame;

class MongoConnectionTest {
    @AfterEach
    void tearDown() {
        MongoConnection.reset();
    }

    @Test
    void overrideUriUsesProvidedValue() {
        MongoClient mockClient = Mockito.mock(MongoClient.class);
        try (MockedStatic<MongoClients> mocked = Mockito.mockStatic(MongoClients.class)) {
            mocked.when(() -> MongoClients.create("mongodb://example:27017")).thenReturn(mockClient);

            MongoConnection.overrideUri("mongodb://example:27017");
            MongoClient client = MongoConnection.client();

            assertSame(mockClient, client);
            mocked.verify(() -> MongoClients.create("mongodb://example:27017"));
        }
    }
}
