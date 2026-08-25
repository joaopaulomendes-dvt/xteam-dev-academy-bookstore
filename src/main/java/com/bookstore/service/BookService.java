package com.bookstore.service;

import com.bookstore.model.Book;
import com.bookstore.model.Category;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.Date;

import static com.bookstore.model.Category.STATIC_CATEGORIES;

/**
 * Business logic and MongoDB access for the book inventory.
 *
 * <p>Uses a shared {@link MongoClient} initialized from the {@code mongo.uri} system
 * property, then the {@code MONGO_URI} environment variable, then the default
 * {@code mongodb://mongodb:27017}. Query filters are pushed into MongoDB instead of
 * filtering in memory. Updates are partial: only supplied fields are written.
 * Books optionally reference an author entity via {@code authorId}.
 */
public class BookService {

    /** Default MongoDB URI used when {@code MONGO_URI} is not set. */
    static final String DEFAULT_MONGO_URI = "mongodb://mongodb:27017";

    private static volatile MongoClient sharedClient;

    private final MongoClient client;
    private final String databaseName = "bookstore";
    private final String collectionName = "books";

    /** Creates a service using the shared client resolved from {@code MONGO_URI}. */
    public BookService() {
        this(resolveSharedClient());
    }

    /** Creates a service with an injected client (used by tests). */
    BookService(MongoClient client) {
        this.client = client;
    }

    private static MongoClient resolveSharedClient() {
        if (sharedClient == null) {
            synchronized (BookService.class) {
                if (sharedClient == null) {
                    String uri = System.getProperty("mongo.uri",
                            System.getenv().getOrDefault("MONGO_URI", DEFAULT_MONGO_URI));
                    sharedClient = MongoClients.create(uri);
                }
            }
        }
        return sharedClient;
    }

    private MongoCollection<Document> getCollection() {
        MongoDatabase db = client.getDatabase(databaseName);
        return db.getCollection(collectionName);
    }

    /**
     * Lists books, optionally filtered by category name.
     *
     * @param category optional category name; when provided but unknown, an empty list is returned
     * @return the matching books
     */
    public ArrayList<Book> getBookList(String category) {
        return getBookList(category, null);
    }

    /**
     * Lists books filtered by category name and/or author id, in a single query.
     *
     * @param category optional category name; unknown names return an empty list
     * @param authorId optional author entity id
     * @return the matching books
     */
    public ArrayList<Book> getBookList(String category, String authorId) {
        if (category == null && authorId == null) {
            return listBooks();
        }
        Document query = new Document();
        if (category != null) {
            Category c = validateCategory(category);
            if (c == null) {
                return new ArrayList<>();
            }
            query.append("categoryId", c.getId());
        }
        if (authorId != null) {
            query.append("authorId", authorId);
        }
        return toList(getCollection().find(query));
    }

    /** Lists all books. */
    public ArrayList<Book> listBooks() {
        return toList(getCollection().find());
    }

    private ArrayList<Book> toList(FindIterable<Document> iterable) {
        ArrayList<Book> books = new ArrayList<>();
        for (Document doc : iterable.into(new ArrayList<>())) {
            books.add(documentToBook(doc));
        }
        return books;
    }

    /**
     * Finds a single book by exact title or by identifier.
     *
     * @param id   optional book identifier (MongoDB ObjectId hex string)
     * @param name optional exact title
     * @return the book, or {@code null} when not found or when the id is invalid
     */
    public Book getBook(String id, String name) {
        return getBook(id, name, null);
    }
    /**
     * Finds a single book by exact title, author entity id, or identifier.
     *
     * @param id     optional book identifier (MongoDB ObjectId hex string)
     * @param name   optional exact title
     * @param author optional author entity id (matches the {@code authorId} relation)
     * @return the book, or {@code null} when not found or when the id is invalid
     */
    public Book getBook(String id, String name, String author) {
        Document query = null;
        if (name != null) {
            query = new Document("title", name);
        } else if (author != null) {
            query = new Document("authorId", author);
        } else if (id != null && ObjectId.isValid(id)) {
            query = new Document("_id", new ObjectId(id));
        }
        if (query == null) {
            return null;
        }
        Document doc = getCollection().find(query).first();
        return doc != null ? documentToBook(doc) : null;
    }

    /**
     * Creates a book (id blank) or updates quantity/active status of an existing book.
     *
     * @param id            existing book id, or {@code null} to create
     * @param title         book title (create only)
     * @param author        author name (create only)
     * @param categoryId    category name; unknown names assign no category
     * @param quantity      stock quantity
     * @param description   book description (create only)
     * @param language      book language (create only)
     * @param active        availability flag
     * @param inactiveDate  discontinue date (create only)
     * @param publisher     publisher name (create only)
     * @param publisherDate publication date (create only)
     * @return the persisted book, or {@code null} when updating a non-existent or invalid id
     */
    public Book upsertBook(String id, String title, String author, String categoryId, int quantity,
                           String description, String language, boolean active, Date inactiveDate,
                           String publisher, Date publisherDate) {
        return upsertBook(id, title, author, null, categoryId, quantity, description, language,
                active, inactiveDate, publisher, publisherDate);
    }

    /**
     * Creates a book (id blank) or updates quantity/active status of an existing book,
     * optionally linking the new book to an author entity.
     *
     * @param authorId optional author entity id (create only)
     * @return the persisted book, or {@code null} when updating a non-existent or invalid id
     */
    public Book upsertBook(String id, String title, String author, String authorId, String categoryId,
                           int quantity, String description, String language, boolean active,
                           Date inactiveDate, String publisher, Date publisherDate) {
        if (id == null || id.isBlank()) {
            return createBook(title, author, authorId, categoryId, quantity, description, language,
                    active, inactiveDate, publisher, publisherDate);
        }
        return updateBook(id, quantity, active);
    }

    /**
     * Applies a partial update: only the supplied fields are written; omitted fields keep their
     * stored values. When both fields are {@code null}, the current book is returned unchanged
     * without any write.
     *
     * @param id       book identifier (MongoDB ObjectId hex string)
     * @param quantity optional new quantity
     * @param active   optional new active flag; {@code false} discontinues the book and records
     *                 {@code inactiveDate}
     * @return the updated book, or {@code null} when the id is invalid or unknown
     */
    public Book updateBook(String id, Integer quantity, Boolean active) {
        if (id == null || !ObjectId.isValid(id)) {
            return null;
        }
        ObjectId oid = new ObjectId(id);
        Document existing = getCollection().find(new Document("_id", oid)).first();
        if (existing == null) {
            return null;
        }

        Book b = documentToBook(existing);
        if (quantity == null && active == null) {
            return b;
        }

        Document set = new Document();
        if (quantity != null) {
            set.append("quantity", quantity);
            b.setQuantity(quantity);
        }
        if (active != null) {
            set.append("active", active);
            b.setActive(active);
            if (!active) {
                Date inactiveDate = new Date();
                set.append("inactiveDate", inactiveDate);
                b.setInactiveDate(inactiveDate);
            }
        }
        getCollection().updateOne(new Document("_id", oid), new Document("$set", set));
        return b;
    }

    private Book createBook(String title, String author, String authorId, String categoryId,
                            int quantity, String description, String language, boolean active,
                            Date inactiveDate, String publisher, Date publisherDate) {
        ObjectId oid = new ObjectId();
        Book b = new Book();
        b.setId(oid.toHexString());
        b.setTitle(title);
        b.setAuthor(author);
        b.setAuthorId(authorId);
        Category category = categoryId != null ? validateCategory(categoryId) : null;
        b.setCategoryId(category != null ? category.getId() : 0);
        b.setQuantity(quantity);
        b.setDescription(description);
        b.setLanguage(language);
        b.setActive(active);
        b.setInactiveDate(inactiveDate);
        b.setPublisher(publisher);
        b.setPublisherDate(publisherDate);

        Document doc = new Document("_id", oid)
                .append("title", b.getTitle())
                .append("author", b.getAuthor())
                .append("authorId", b.getAuthorId())
                .append("categoryId", b.getCategoryId())
                .append("quantity", b.getQuantity())
                .append("description", b.getDescription())
                .append("language", b.getLanguage())
                .append("active", b.isActive())
                .append("inactiveDate", b.getInactiveDate())
                .append("publisher", b.getPublisher())
                .append("publisherDate", b.getPublisherDate());

        getCollection().insertOne(doc);
        return b;
    }

    /**
     * Looks up a category by name.
     *
     * @param category category name
     * @return the category, or {@code null} when unknown
     */
    public Category validateCategory(String category) {
        for (Category c : STATIC_CATEGORIES) {
            if (c.getName().equals(category)) {
                return c;
            }
        }
        return null;
    }

    private Book documentToBook(Document doc) {
        Book b = new Book();
        b.setId(doc.getObjectId("_id").toHexString());
        b.setTitle(doc.getString("title"));
        b.setAuthor(doc.getString("author"));
        b.setAuthorId(doc.getString("authorId"));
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
}
