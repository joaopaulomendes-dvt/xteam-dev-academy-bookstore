package com.bookstore.service;

import com.bookstore.model.Author;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthorService")
class AuthorServiceTest {

    @Mock
    private MongoClient client;

    @Mock
    private MongoDatabase database;

    @Mock
    private MongoCollection<Document> collection;

    @Mock
    private FindIterable<Document> findFiltered;

    private AuthorService service;

    @BeforeEach
    void setUp() {
        lenient().when(client.getDatabase(anyString())).thenReturn(database);
        lenient().when(database.getCollection(anyString())).thenReturn(collection);
        service = new AuthorService(client);
    }

    private Document authorDoc(String idHex, String name, boolean active) {
        return new Document("_id", new ObjectId(idHex))
                .append("name", name)
                .append("birthDate", null)
                .append("nationality", "American")
                .append("email", "kent@example.com")
                .append("active", active)
                .append("createdAt", new Date(0))
                .append("updatedAt", new Date(0));
    }

    private void stubFindFirst(Document doc) {
        when(collection.find(any(Document.class))).thenReturn(findFiltered);
        when(findFiltered.first()).thenReturn(doc);
    }

    @Nested
    @DisplayName("createAuthor")
    class CreateAuthor {

        @Test
        void shouldInsertActiveAuthorWithTimestamps() {
            Author created = service.createAuthor("Kent Beck", null, "American", "kent@example.com");

            verify(collection).insertOne(any(Document.class));
            assertNotNull(created.getId());
            assertEquals("Kent Beck", created.getName());
            assertEquals("American", created.getNationality());
            assertEquals("kent@example.com", created.getEmail());
            assertTrue(created.isActive());
            assertNotNull(created.getCreatedAt());
            assertNotNull(created.getUpdatedAt());
        }

        @Test
        void shouldPersistActiveFlagAndName() {
            service.createAuthor("Kent Beck", null, null, null);

            ArgumentCaptor<Document> doc = ArgumentCaptor.forClass(Document.class);
            verify(collection).insertOne(doc.capture());
            assertEquals("Kent Beck", doc.getValue().getString("name"));
            assertEquals(true, doc.getValue().getBoolean("active"));
            assertNotNull(doc.getValue().getDate("createdAt"));
        }
    }

    @Nested
    @DisplayName("listAuthors")
    class ListAuthors {

        @Test
        void shouldQueryActiveOnly() {
            when(collection.find(any(Document.class))).thenReturn(findFiltered);
            when(findFiltered.into(anyCollection())).thenAnswer(inv -> {
                List<Document> out = inv.getArgument(0);
                out.add(authorDoc("507f1f77bcf86cd799439022", "Kent Beck", true));
                return out;
            });

            ArrayList<Author> authors = service.listAuthors();

            assertEquals(1, authors.size());
            assertEquals("Kent Beck", authors.get(0).getName());
            assertTrue(authors.get(0).isActive());
            verify(collection).find(new Document("active", true));
        }
    }

    @Nested
    @DisplayName("getAuthor")
    class GetAuthor {

        @Test
        void shouldFindById() {
            stubFindFirst(authorDoc("507f1f77bcf86cd799439022", "Kent Beck", true));

            Author author = service.getAuthor("507f1f77bcf86cd799439022");

            assertNotNull(author);
            assertEquals("507f1f77bcf86cd799439022", author.getId());
            assertEquals("American", author.getNationality());
        }

        @Test
        void shouldReturnNullWhenUnknown() {
            stubFindFirst(null);

            assertNull(service.getAuthor("507f1f77bcf86cd799439022"));
        }

        @Test
        void shouldReturnNullWhenIdInvalid() {
            assertNull(service.getAuthor("garbage"));
            assertNull(service.getAuthor(null));
            verify(collection, never()).find(any(Document.class));
        }
    }

    @Nested
    @DisplayName("deleteAuthor")
    class DeleteAuthor {

        @Test
        void shouldSoftDeleteExistingAuthor() {
            stubFindFirst(authorDoc("507f1f77bcf86cd799439022", "Kent Beck", true));

            boolean deleted = service.deleteAuthor("507f1f77bcf86cd799439022");

            assertTrue(deleted);
            ArgumentCaptor<Document> update = ArgumentCaptor.forClass(Document.class);
            verify(collection).updateOne(any(Document.class), update.capture());
            Document set = update.getValue().get("$set", Document.class);
            assertEquals(false, set.getBoolean("active"));
            assertNotNull(set.getDate("deletedAt"));
            assertNotNull(set.getDate("updatedAt"));
        }

        @Test
        void shouldReturnFalseWhenUnknown() {
            stubFindFirst(null);

            assertFalse(service.deleteAuthor("507f1f77bcf86cd799439022"));
            verify(collection, never()).updateOne(any(Document.class), any(Document.class));
        }

        @Test
        void shouldReturnFalseWhenIdInvalid() {
            assertFalse(service.deleteAuthor("garbage"));
            verify(collection, never()).updateOne(any(Document.class), any(Document.class));
        }
    }
}
