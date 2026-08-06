package com.bookstore.service;

import com.bookstore.model.Book;
import com.bookstore.model.Category;
import com.bookstore.persistence.MongoConnection;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static com.bookstore.model.Category.STATIC_CATEGORIES;

public class BookService {
    private static final Logger LOGGER = LoggerFactory.getLogger(BookService.class);
    private static final String DATABASE_NAME = "bookstore";
    private static final String COLLECTION_NAME = "books";
    private final MongoCollection<Document> collection;

    public BookService() {
        MongoDatabase db = MongoConnection.client().getDatabase(DATABASE_NAME);
        this.collection = db.getCollection(COLLECTION_NAME);
    }

    BookService(MongoCollection<Document> collection) {
        if (collection == null) {
            throw new IllegalArgumentException("Collection must not be null");
        }
        this.collection = collection;
    }

    public List<Book> getBookList(String category) {
        if (category == null || category.isBlank()) {
            return fetchBooks(null);
        }
        return getBooksByCategory(category);
    }

    public List<Book> getBooksByCategory(String categoryName) {
        Category category = requireCategory(categoryName);
        return fetchBooks(Filters.eq("categoryId", category.getId()));
    }

    public List<Book> getBooksByTitle(String title) {
        if (title == null || title.isBlank()) {
            return fetchBooks(null);
        }
        return fetchBooks(Filters.eq("title", title));
    }

    public Book getBookById(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        Document doc = collection.find(Filters.eq("_id", new ObjectId(id))).first();
        return doc != null ? toBook(doc) : null;
    }

    public Book createBook(String title,
                           String author,
                           String categoryName,
                           int quantity,
                           String description,
                           String language,
                           boolean active,
                           Date inactiveDate,
                           String publisher,
                           Date publisherDate) {
        Book book = new Book();
        String bookId = new ObjectId().toHexString();
        book.setId(bookId);
        book.setTitle(title);
        book.setAuthor(author);
        if (categoryName != null) {
            Category category = requireCategory(categoryName);
            book.setCategoryId(category.getId());
        }
        book.setQuantity(quantity);
        book.setDescription(description);
        book.setLanguage(language);
        book.setActive(active);
        book.setInactiveDate(inactiveDate);
        book.setPublisher(publisher);
        book.setPublisherDate(publisherDate);

        Document doc = toDocument(book);
        collection.insertOne(doc);
        LOGGER.info("Inserted book {}", book.getId());
        return book;
    }

    public Book updateBook(String id, int quantity, boolean active) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Id is required for update");
        }
        Document existing = collection.find(Filters.eq("_id", new ObjectId(id))).first();
        if (existing == null) {
            return null;
        }

        Document updates = new Document();
        updates.append("quantity", quantity);
        updates.append("active", active);
        if (!active) {
            updates.append("inactiveDate", new Date());
        }

        Document updated = collection.findOneAndUpdate(
                Filters.eq("_id", new ObjectId(id)),
                new Document("$set", updates),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER)
        );

        LOGGER.info("Updated book {}", id);
        return updated != null ? toBook(updated) : null;
    }

    private Category requireCategory(String categoryName) {
        for (Category category : STATIC_CATEGORIES) {
            if (category.getName().equalsIgnoreCase(categoryName)) {
                return category;
            }
        }
        throw new IllegalArgumentException("Unknown category: " + categoryName);
    }

    private List<Book> fetchBooks(Bson filter) {
        List<Book> books = new ArrayList<>();
        if (filter == null) {
            for (Document doc : collection.find()) {
                books.add(toBook(doc));
            }
        } else {
            for (Document doc : collection.find(filter)) {
                books.add(toBook(doc));
            }
        }
        return books;
    }

    private Book toBook(Document doc) {
        Book b = new Book();
        b.setId(doc.getObjectId("_id").toHexString());
        b.setTitle(doc.getString("title"));
        b.setAuthor(doc.getString("author"));
        Integer quantity = doc.getInteger("quantity");
        b.setQuantity(quantity != null ? quantity : 0);
        Integer categoryId = doc.getInteger("categoryId");
        b.setCategoryId(categoryId != null ? categoryId : 0);
        b.setDescription(doc.getString("description"));
        b.setLanguage(doc.getString("language"));
        b.setActive(doc.getBoolean("active", false));
        b.setInactiveDate(doc.getDate("inactiveDate"));
        b.setPublisher(doc.getString("publisher"));
        b.setPublisherDate(doc.getDate("publisherDate"));
        return b;
    }

    private Document toDocument(Book book) {
        return new Document("_id", new ObjectId(book.getId()))
                .append("title", book.getTitle())
                .append("author", book.getAuthor())
                .append("categoryId", book.getCategoryId())
                .append("quantity", book.getQuantity())
                .append("description", book.getDescription())
                .append("language", book.getLanguage())
                .append("active", book.isActive())
                .append("inactiveDate", book.getInactiveDate())
                .append("publisher", book.getPublisher())
                .append("publisherDate", book.getPublisherDate());
    }
}
