package com.bookstore.service;

import com.bookstore.model.Book;
import com.bookstore.model.Category;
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
@DisplayName("BookService")
class BookServiceTest {

    @Mock
    private MongoClient client;

    @Mock
    private MongoDatabase database;

    @Mock
    private MongoCollection<Document> collection;

    @Mock
    private FindIterable<Document> findAll;

    @Mock
    private FindIterable<Document> findFiltered;

    private BookService service;

    @BeforeEach
    void setUp() {
        lenient().when(client.getDatabase(anyString())).thenReturn(database);
        lenient().when(database.getCollection(anyString())).thenReturn(collection);
        service = new BookService(client);
    }

    private Document bookDoc(String idHex, String title, int categoryId) {
        return new Document("_id", new ObjectId(idHex))
                .append("title", title)
                .append("author", "Kent Beck")
                .append("authorId", "507f1f77bcf86cd799439022")
                .append("categoryId", categoryId)
                .append("quantity", 2)
                .append("description", "d")
                .append("language", "English")
                .append("active", true)
                .append("inactiveDate", null)
                .append("publisher", "p")
                .append("publisherDate", null);
    }

    private void stubFindAll(Document... docs) {
        when(collection.find()).thenReturn(findAll);
        when(findAll.into(anyCollection())).thenAnswer(inv -> {
            List<Document> out = inv.getArgument(0);
            for (Document d : docs) {
                out.add(d);
            }
            return out;
        });
    }

    private void stubFindFirst(Document doc) {
        when(collection.find(any(Document.class))).thenReturn(findFiltered);
        when(findFiltered.first()).thenReturn(doc);
    }

    private void stubFindInto(Document doc) {
        when(collection.find(any(Document.class))).thenReturn(findFiltered);
        when(findFiltered.into(anyCollection())).thenAnswer(inv -> {
            List<Document> out = inv.getArgument(0);
            if (doc != null) {
                out.add(doc);
            }
            return out;
        });
    }

    @Nested
    @DisplayName("getBookList")
    class GetBookList {

        @Test
        void shouldReturnAllBooksWhenCategoryNull() {
            stubFindAll(bookDoc("507f1f77bcf86cd799439011", "Clean Code", 6));

            ArrayList<Book> books = service.getBookList(null);

            assertEquals(1, books.size());
            assertEquals("Clean Code", books.get(0).getTitle());
            assertEquals("507f1f77bcf86cd799439011", books.get(0).getId());
        }

        @Test
        void shouldQueryByCategoryIdWhenCategoryKnown() {
            stubFindInto(bookDoc("507f1f77bcf86cd799439011", "Clean Code", 6));

            ArrayList<Book> books = service.getBookList("Programming");

            assertEquals(1, books.size());
            verify(collection).find(new Document("categoryId", 6));
        }

        @Test
        void shouldQueryByAuthorIdWhenProvided() {
            stubFindInto(bookDoc("507f1f77bcf86cd799439011", "Clean Code", 6));

            ArrayList<Book> books = service.getBookList(null, "507f1f77bcf86cd799439022");

            assertEquals(1, books.size());
            assertEquals("507f1f77bcf86cd799439022", books.get(0).getAuthorId());
            verify(collection).find(new Document("authorId", "507f1f77bcf86cd799439022"));
        }

        @Test
        void shouldCombineCategoryAndAuthorIdInOneQuery() {
            stubFindInto(bookDoc("507f1f77bcf86cd799439011", "Clean Code", 6));

            service.getBookList("Programming", "507f1f77bcf86cd799439022");

            verify(collection).find(new Document("categoryId", 6)
                    .append("authorId", "507f1f77bcf86cd799439022"));
        }

        @Test
        void shouldReturnEmptyListWhenCategoryUnknown() {
            ArrayList<Book> books = service.getBookList("Unknown");

            assertTrue(books.isEmpty());
            verify(collection, never()).find(any(Document.class));
            verify(collection, never()).find();
        }
    }

    @Nested
    @DisplayName("getBook")
    class GetBook {

        @Test
        void shouldFindById() {
            Document doc = bookDoc("507f1f77bcf86cd799439011", "Clean Code", 6);
            stubFindFirst(doc);

            Book book = service.getBook("507f1f77bcf86cd799439011", null);

            assertNotNull(book);
            assertEquals("507f1f77bcf86cd799439011", book.getId());
        }

        @Test
        void shouldFindByName() {
            stubFindFirst(bookDoc("507f1f77bcf86cd799439011", "Clean Code", 6));

            Book book = service.getBook(null, "Clean Code");

            assertNotNull(book);
            assertEquals("Clean Code", book.getTitle());
        }

        @Test
        void shouldFindByAuthorId() {
            stubFindFirst(bookDoc("507f1f77bcf86cd799439011", "Clean Code", 6));

            Book book = service.getBook(null, null, "507f1f77bcf86cd799439022");

            assertNotNull(book);
            assertEquals("507f1f77bcf86cd799439022", book.getAuthorId());
            verify(collection).find(new Document("authorId", "507f1f77bcf86cd799439022"));
        }

        @Test
        void shouldReturnNullWhenAuthorUnknown() {
            stubFindFirst(null);

            assertNull(service.getBook(null, null, "507f1f77bcf86cd7994390ff"));
        }

        @Test
        void shouldReturnNullWhenNotFound() {
            stubFindFirst(null);

            assertNull(service.getBook("507f1f77bcf86cd799439011", null));
        }

        @Test
        void shouldReturnNullWhenIdInvalid() {
            assertNull(service.getBook("not-an-object-id", null));
            verify(collection, never()).find(any(Document.class));
        }

        @Test
        void shouldReturnNullWhenNoCriteria() {
            assertNull(service.getBook(null, null));
        }
    }

    @Nested
    @DisplayName("upsertBook — create")
    class UpsertCreate {

        @Test
        void shouldInsertAndReturnBookWithGeneratedId() {
            Book created = service.upsertBook(null, "Clean Code", "Robert C. Martin",
                    null, "Programming", 5, "desc", "English", true, null, "Prentice Hall", null);

            verify(collection).insertOne(any(Document.class));
            assertNotNull(created);
            assertNotNull(created.getId());
            assertEquals("Clean Code", created.getTitle());
            assertEquals(6, created.getCategoryId());
            assertEquals(5, created.getQuantity());
            assertTrue(created.isActive());
        }

        @Test
        void shouldStoreAuthorIdWhenProvided() {
            Book created = service.upsertBook(null, "Clean Code", "Robert C. Martin",
                    "507f1f77bcf86cd799439022", "Programming", 5, null, null, true, null, null, null);

            verify(collection).insertOne(any(Document.class));
            assertEquals("507f1f77bcf86cd799439022", created.getAuthorId());
        }

        @Test
        void shouldCreateWithoutAuthorId() {
            Book created = service.upsertBook(null, "Clean Code", null,
                    null, "Programming", 5, null, null, true, null, null, null);

            verify(collection).insertOne(any(Document.class));
            assertNull(created.getAuthorId());
        }

        @Test
        void shouldAssignNoCategoryWhenCategoryUnknown() {
            Book created = service.upsertBook(null, "Clean Code", null,
                    null, "Nope", 1, null, null, true, null, null, null);

            verify(collection).insertOne(any(Document.class));
            assertEquals(0, created.getCategoryId());
        }

        @Test
        void shouldCreateWhenIdBlank() {
            service.upsertBook("  ", "Clean Code", null, null, null, 1, null, null, true, null, null, null);

            verify(collection).insertOne(any(Document.class));
            verify(collection, never()).updateOne(any(Document.class), any(Document.class));
        }
    }

    @Nested
    @DisplayName("upsertBook — update")
    class UpsertUpdate {

        @Test
        void shouldUpdateExistingBookWithoutTouchingId() {
            Document existing = bookDoc("507f1f77bcf86cd799439011", "Clean Code", 6);
            stubFindFirst(existing);

            Book updated = service.upsertBook("507f1f77bcf86cd799439011", null, null, null,
                    9, null, null, true, null, null, null);

            assertNotNull(updated);
            assertEquals(9, updated.getQuantity());
            assertTrue(updated.isActive());
            assertEquals("Clean Code", updated.getTitle());
            ArgumentCaptor<Document> set = ArgumentCaptor.forClass(Document.class);
            verify(collection).updateOne(any(Document.class), set.capture());
            Document setDoc = set.getValue().get("$set", Document.class);
            assertEquals(9, setDoc.get("quantity"));
            assertFalse(setDoc.containsKey("_id"));
        }

        @Test
        void shouldSetInactiveDateWhenDiscontinued() {
            stubFindFirst(bookDoc("507f1f77bcf86cd799439011", "Clean Code", 6));

            Book updated = service.upsertBook("507f1f77bcf86cd799439011", null, null, null,
                    9, null, null, false, null, null, null);

            assertNotNull(updated);
            assertFalse(updated.isActive());
            assertNotNull(updated.getInactiveDate());
            assertTrue(updated.getInactiveDate().before(new Date(System.currentTimeMillis() + 1000)));
            ArgumentCaptor<Document> set = ArgumentCaptor.forClass(Document.class);
            verify(collection).updateOne(any(), set.capture());
            assertNotNull(set.getValue().get("$set", Document.class).get("inactiveDate"));
        }

        @Test
        void shouldReturnNullWhenBookMissing() {
            stubFindFirst(null);

            Book updated = service.upsertBook("507f1f77bcf86cd799439011", null, null, null,
                    9, null, null, true, null, null, null);

            assertNull(updated);
            verify(collection, never()).updateOne(any(Document.class), any(Document.class));
        }

        @Test
        void shouldReturnNullWhenIdInvalid() {
            Book updated = service.upsertBook("garbage", null, null, null,
                    9, null, null, true, null, null, null);

            assertNull(updated);
            verify(collection, never()).updateOne(any(Document.class), any(Document.class));
        }
    }

    @Nested
    @DisplayName("updateBook — partial")
    class UpdatePartial {

        @Test
        void shouldWriteOnlyQuantityWhenQuantitySupplied() {
            stubFindFirst(bookDoc("507f1f77bcf86cd799439011", "Clean Code", 6));

            Book updated = service.updateBook("507f1f77bcf86cd799439011", 42, null);

            assertNotNull(updated);
            assertEquals(42, updated.getQuantity());
            assertTrue(updated.isActive(), "active must keep its stored value");
            ArgumentCaptor<Document> update = ArgumentCaptor.forClass(Document.class);
            verify(collection).updateOne(any(Document.class), update.capture());
            Document set = update.getValue().get("$set", Document.class);
            assertEquals(42, set.get("quantity"));
            assertFalse(set.containsKey("active"), "active must not be written");
            assertFalse(set.containsKey("inactiveDate"));
        }

        @Test
        void shouldWriteOnlyActiveWhenActiveSupplied() {
            stubFindFirst(bookDoc("507f1f77bcf86cd799439011", "Clean Code", 6));

            Book updated = service.updateBook("507f1f77bcf86cd799439011", null, false);

            assertNotNull(updated);
            assertFalse(updated.isActive());
            assertEquals(2, updated.getQuantity(), "quantity must keep its stored value");
            assertNotNull(updated.getInactiveDate());
            ArgumentCaptor<Document> update = ArgumentCaptor.forClass(Document.class);
            verify(collection).updateOne(any(Document.class), update.capture());
            Document set = update.getValue().get("$set", Document.class);
            assertFalse(set.containsKey("quantity"), "quantity must not be written");
            assertEquals(false, set.get("active"));
            assertNotNull(set.getDate("inactiveDate"));
        }

        @Test
        void shouldReturnCurrentBookWithoutWritingWhenBothFieldsNull() {
            stubFindFirst(bookDoc("507f1f77bcf86cd799439011", "Clean Code", 6));

            Book updated = service.updateBook("507f1f77bcf86cd799439011", null, null);

            assertNotNull(updated);
            assertEquals("Clean Code", updated.getTitle());
            verify(collection, never()).updateOne(any(Document.class), any(Document.class));
        }

        @Test
        void shouldNotClearInactiveDateWhenReactivated() {
            Document doc = bookDoc("507f1f77bcf86cd799439011", "Clean Code", 6);
            doc.append("inactiveDate", new Date(0));
            stubFindFirst(doc);

            service.updateBook("507f1f77bcf86cd799439011", null, true);

            ArgumentCaptor<Document> update = ArgumentCaptor.forClass(Document.class);
            verify(collection).updateOne(any(Document.class), update.capture());
            Document set = update.getValue().get("$set", Document.class);
            assertFalse(set.containsKey("inactiveDate"), "reactivation must not touch inactiveDate");
        }
    }

    @Nested
    @DisplayName("validateCategory")
    class ValidateCategory {

        @Test
        void shouldResolveKnownCategory() {
            Category c = service.validateCategory("Programming");
            assertNotNull(c);
            assertEquals(6, c.getId());
        }

        @Test
        void shouldReturnNullForUnknownCategory() {
            assertNull(service.validateCategory("Nope"));
        }
    }

    @Nested
    @DisplayName("documentToBook defaults")
    class DocumentDefaults {

        @Test
        void shouldDefaultMissingNumericFields() {
            Document doc = new Document("_id", new ObjectId("507f1f77bcf86cd799439011"))
                    .append("title", "Clean Code");
            stubFindFirst(doc);

            Book book = service.getBook("507f1f77bcf86cd799439011", null);

            assertEquals(0, book.getQuantity());
            assertEquals(0, book.getCategoryId());
            assertFalse(book.isActive());
        }
    }
}
