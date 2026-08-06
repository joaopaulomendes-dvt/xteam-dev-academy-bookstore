package com.bookstore.service;

import com.bookstore.config.BookstoreConfig;
import com.bookstore.config.MongoClientProvider;
import com.bookstore.exception.BookNotFoundException;
import com.bookstore.model.Book;
import com.mongodb.CursorType;
import com.mongodb.ExplainVerbosity;
import com.mongodb.Function;
import com.mongodb.ServerAddress;
import com.mongodb.ServerCursor;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.MongoIterable;
import com.mongodb.client.model.Collation;
import com.mongodb.client.result.UpdateResult;
import org.bson.BsonValue;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.Date;
import java.util.Iterator;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookServiceTest {
    private MongoClient client;
    private MongoDatabase database;
    private MongoCollection<Document> collection;
    private BookService service;
    private BookstoreConfig conf;

    @BeforeEach
    void setup() {
        client = mock(MongoClient.class);
        database = mock(MongoDatabase.class);
        collection = mock(MongoCollection.class);
        when(client.getDatabase("bookstore")).thenReturn(database);
        when(database.getCollection("books")).thenReturn(collection);
        conf = new BookstoreConfig("mongodb://localhost:27017", "bookstore", "books");
        MongoClientProvider provider = new TestMongoClientProvider(client, conf);
        service = new BookService(provider, conf);
    }

    @Test
    void upsertBookCreatesDocument() {
        service.upsertBook(null, "Title", "Author", "Fiction", 3, "desc", "en", true, null, "Publisher", null);

        ArgumentCaptor<Document> captor = ArgumentCaptor.forClass(Document.class);
        verify(collection).insertOne(captor.capture());
        Document inserted = captor.getValue();
        assertEquals("Title", inserted.getString("title"));
        assertEquals("Author", inserted.getString("author"));
        assertEquals(3, inserted.getInteger("quantity"));
    }

    @Test
    void updateExistingBookSetsInactiveDateWhenDeactivating() {
        UpdateResult result = mock(UpdateResult.class);
        when(result.getMatchedCount()).thenReturn(1L);
        when(collection.updateOne(any(Document.class), any(Document.class))).thenReturn(result);

        Book updated = service.upsertBook("507f1f77bcf86cd799439011", null, null, null, 5, null, null, false, null, null, null);

        assertNotNull(updated);
        ArgumentCaptor<Document> updateCaptor = ArgumentCaptor.forClass(Document.class);
        verify(collection).updateOne(any(Document.class), updateCaptor.capture());
        Document updateDoc = updateCaptor.getValue();
        Document setDoc = (Document) updateDoc.get("$set");
        assertEquals(5, setDoc.getInteger("quantity"));
        assertEquals(false, setDoc.getBoolean("active"));
        assertNotNull(setDoc.getDate("inactiveDate"));
    }

    @Test
    void updateMissingBookThrowsNotFound() {
        UpdateResult result = mock(UpdateResult.class);
        when(result.getMatchedCount()).thenReturn(0L);
        when(collection.updateOne(any(Document.class), any(Document.class))).thenReturn(result);

        assertThrows(BookNotFoundException.class, () ->
                service.upsertBook("507f1f77bcf86cd799439011", null, null, null, 1, null, null, false, null, null, null));
    }

    @Test
    void invalidCategoryThrowsIllegalArgumentException() {
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, () ->
                service.upsertBook(null, "Title", "Author", "Invalid", 1, null, null, true, null, null, null));
        assertEquals("Invalid category: Invalid", thrown.getMessage());
    }

    @Test
    void listBooksFiltersByCategory() {
        Document doc = new Document();
        doc.append("_id", new ObjectId());
        doc.append("categoryId", 1);
        doc.append("title", "Foo");
        doc.append("quantity", 10);
        when(collection.find()).thenReturn(createFindIterable(doc));

        List<Book> books = service.getBookList("Fiction");
        assertEquals(1, books.size());
        assertEquals(1, books.get(0).getCategoryId());
    }

    @Test
    void listBooksReturnsAllWhenCategoryMissing() {
        Document doc = new Document();
        doc.append("_id", new ObjectId());
        doc.append("title", "Bar");
        doc.append("categoryId", 3);
        when(collection.find()).thenReturn(createFindIterable(doc));

        List<Book> books = service.getBookList(null);
        assertEquals(1, books.size());
        assertEquals("Bar", books.get(0).getTitle());
    }

    @Test
    void listBooksReturnsAllWhenCategoryUnknown() {
        Document doc = new Document();
        doc.append("_id", new ObjectId());
        doc.append("title", "Baz");
        doc.append("categoryId", 3);
        when(collection.find()).thenReturn(createFindIterable(doc));

        List<Book> books = service.getBookList("Unknown");
        assertEquals(1, books.size());
        assertEquals("Baz", books.get(0).getTitle());
    }

    @Test
    void getBookByIdReturnsMatch() {
        Document doc = new Document();
        doc.append("_id", new ObjectId("000000000000000000000001"));
        doc.append("title", "Foo");
        when(collection.find()).thenReturn(createFindIterable(doc));

        Book book = service.getBook("000000000000000000000001", null);
        assertNotNull(book);
        assertEquals("Foo", book.getTitle());
    }

    @Test
    void getBookByNameMatchesFirstAvailable() {
        Document first = new Document();
        first.append("_id", new ObjectId("000000000000000000000001"));
        first.append("title", "First");
        Document second = new Document();
        second.append("_id", new ObjectId("000000000000000000000002"));
        second.append("title", "Second");
        when(collection.find()).thenReturn(createFindIterable(first, second));

        Book book = service.getBook(null, "Second");
        assertNotNull(book);
        assertEquals("Second", book.getTitle());
    }

    @Test
    void validateCategoryReturnsNullWhenMissing() {
        assertNull(service.validateCategory("Unknown"));
    }

    private FindIterable<Document> createFindIterable(Document... docs) {
        return new SimpleFindIterable(Arrays.asList(docs));
    }

    private static final class SimpleFindIterable implements FindIterable<Document> {
        private final List<Document> docs;

        SimpleFindIterable(List<Document> docs) {
            this.docs = docs;
        }

        @Override
        public FindIterable<Document> filter(Bson filter) {
            return this;
        }

        @Override
        public FindIterable<Document> limit(int limit) {
            return this;
        }

        @Override
        public FindIterable<Document> skip(int skip) {
            return this;
        }

        @Override
        public FindIterable<Document> maxTime(long maxTime, TimeUnit timeUnit) {
            return this;
        }

        @Override
        public FindIterable<Document> maxAwaitTime(long maxAwaitTime, TimeUnit timeUnit) {
            return this;
        }

        @Override
        public FindIterable<Document> projection(Bson projection) {
            return this;
        }

        @Override
        public FindIterable<Document> sort(Bson sort) {
            return this;
        }

        @Override
        public FindIterable<Document> noCursorTimeout(boolean noCursorTimeout) {
            return this;
        }

        @Override
        public FindIterable<Document> oplogReplay(boolean oplogReplay) {
            return this;
        }

        @Override
        public FindIterable<Document> partial(boolean partial) {
            return this;
        }

        @Override
        public FindIterable<Document> cursorType(CursorType cursorType) {
            return this;
        }

        @Override
        public FindIterable<Document> batchSize(int batchSize) {
            return this;
        }

        @Override
        public FindIterable<Document> collation(Collation collation) {
            return this;
        }

        @Override
        public FindIterable<Document> comment(String comment) {
            return this;
        }

        @Override
        public FindIterable<Document> comment(BsonValue comment) {
            return this;
        }

        @Override
        public FindIterable<Document> hint(Bson hint) {
            return this;
        }

        @Override
        public FindIterable<Document> hintString(String hint) {
            return this;
        }

        @Override
        public FindIterable<Document> let(Bson let) {
            return this;
        }

        @Override
        public FindIterable<Document> max(Bson max) {
            return this;
        }

        @Override
        public FindIterable<Document> min(Bson min) {
            return this;
        }

        @Override
        public FindIterable<Document> returnKey(boolean returnKey) {
            return this;
        }

        @Override
        public FindIterable<Document> showRecordId(boolean showRecordId) {
            return this;
        }

        @Override
        public FindIterable<Document> allowDiskUse(Boolean allowDiskUse) {
            return this;
        }

        @Override
        public Document explain() {
            return docs.isEmpty() ? null : docs.get(0);
        }

        @Override
        public Document explain(ExplainVerbosity explainVerbosity) {
            return explain();
        }

        @Override
        public <E> E explain(Class<E> clazz) {
            return null;
        }

        @Override
        public <E> E explain(Class<E> clazz, ExplainVerbosity explainVerbosity) {
            return null;
        }

        @Override
        public MongoCursor<Document> iterator() {
            return new SimpleMongoCursor(docs.iterator());
        }

        @Override
        public MongoCursor<Document> cursor() {
            return iterator();
        }

        @Override
        public Document first() {
            return docs.isEmpty() ? null : docs.get(0);
        }

        @Override
        public <U> MongoIterable<U> map(Function<Document, U> mapper) {
            throw new UnsupportedOperationException("map not supported in tests");
        }

        @Override
        public <A extends Collection<? super Document>> A into(A target) {
            target.addAll(docs);
            return target;
        }

    }

    private static class SimpleMongoCursor implements MongoCursor<Document> {
        private final Iterator<Document> delegate;

        SimpleMongoCursor(Iterator<Document> delegate) {
            this.delegate = delegate;
        }

        @Override
        public void close() {
            // no-op
        }

        @Override
        public boolean hasNext() {
            return delegate.hasNext();
        }

        @Override
        public Document next() {
            return delegate.next();
        }

        @Override
        public Document tryNext() {
            return delegate.hasNext() ? delegate.next() : null;
        }

        @Override
        public ServerCursor getServerCursor() {
            return null;
        }

        @Override
        public ServerAddress getServerAddress() {
            return null;
        }

        @Override
        public int available() {
            return delegate.hasNext() ? 1 : 0;
        }
    }

    private static class TestMongoClientProvider extends MongoClientProvider {
        private final MongoClient client;

        TestMongoClientProvider(MongoClient client, BookstoreConfig config) {
            super(config);
            this.client = client;
        }

        @Override
        public MongoClient getClient() {
            return client;
        }

        @Override
        public void close() {
            // no-op
        }
    }
}
