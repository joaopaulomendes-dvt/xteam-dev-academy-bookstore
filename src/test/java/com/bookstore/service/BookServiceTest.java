package com.bookstore.service;

import com.bookstore.model.Book;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookServiceTest {
    private MongoCollection<Document> collection;
    private BookService service;

    @BeforeEach
    void setUp() {
        collection = Mockito.mock(MongoCollection.class);
        service = new BookService(collection);
    }

    @Test
    void createBookShouldInsertDocument() {
        ArgumentCaptor<Document> captor = ArgumentCaptor.forClass(Document.class);
        Book created = service.createBook(
                "Test Driven Development",
                "Kent Beck",
                "Programming",
                3,
                "TDD",
                "English",
                true,
                new Date(0),
                "Addison-Wesley",
                new Date(1));

        verify(collection).insertOne(captor.capture());
        Document inserted = captor.getValue();
        assertEquals("Test Driven Development", inserted.getString("title"));
        assertEquals("Kent Beck", inserted.getString("author"));
        assertEquals(3, inserted.getInteger("quantity"));
        assertEquals(created.getId(), inserted.getObjectId("_id").toHexString());
    }

    @Test
    void getBookByIdReturnsNullWhenNotFound() {
        FindIterable<Document> iterable = Mockito.mock(FindIterable.class);
        when(collection.find(any(Bson.class))).thenReturn(iterable);
        when(iterable.first()).thenReturn(null);

        assertNull(service.getBookById("507f1f77bcf86cd799439011"));
        verify(collection).find(any(Bson.class));
    }

    @Test
    void updateBookReturnsNullWhenMissing() {
        FindIterable<Document> iterable = Mockito.mock(FindIterable.class);
        when(collection.find(any(Bson.class))).thenReturn(iterable);
        when(iterable.first()).thenReturn(null);

        assertNull(service.updateBook("507f1f77bcf86cd799439011", 5, true));
        verify(collection, never()).findOneAndUpdate(any(Bson.class), any(Document.class), any(FindOneAndUpdateOptions.class));
    }

    @Test
    void updateBookAppliesUpdates() {
        FindIterable<Document> findIterable = Mockito.mock(FindIterable.class);
        when(collection.find(any(Bson.class))).thenReturn(findIterable);
        when(findIterable.first()).thenReturn(new Document("_id", new ObjectId("507f1f77bcf86cd799439011")));

        Document updatedDoc = new Document("_id", new ObjectId("507f1f77bcf86cd799439011"))
                .append("quantity", 7)
                .append("active", false)
                .append("inactiveDate", new Date());
        when(collection.findOneAndUpdate(any(Bson.class), any(Document.class), any(FindOneAndUpdateOptions.class)))
                .thenReturn(updatedDoc);

        Book result = service.updateBook("507f1f77bcf86cd799439011", 7, false);
        assertEquals(7, result.getQuantity());
        verify(collection).findOneAndUpdate(any(Bson.class), any(Document.class), any(FindOneAndUpdateOptions.class));
    }

    @Test
    void getBooksByCategoryThrowsWhenUnknown() {
        var ex = org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> {
            service.getBooksByCategory("Cooking");
        });
        assertEquals("Unknown category: Cooking", ex.getMessage());
    }
}
