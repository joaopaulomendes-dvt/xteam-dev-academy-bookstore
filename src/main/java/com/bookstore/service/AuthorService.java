package com.bookstore.service;

import com.bookstore.model.Author;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.Date;

/**
 * Business logic and MongoDB access for authors.
 *
 * <p>Authors live in the {@code authors} collection. Deletion is soft:
 * {@code active=false} plus a {@code deletedAt} timestamp and an {@code updatedAt} refresh;
 * records are preserved.
 */
public class AuthorService {

    private static volatile MongoClient sharedClient;

    private final MongoClient client;
    private final String databaseName = "bookstore";
    private final String collectionName = "authors";

    /** Creates a service using the shared client resolved from {@code MONGO_URI}. */
    public AuthorService() {
        this(resolveSharedClient());
    }

    /** Creates a service with an injected client (used by tests). */
    AuthorService(MongoClient client) {
        this.client = client;
    }

    private static MongoClient resolveSharedClient() {
        if (sharedClient == null) {
            synchronized (AuthorService.class) {
                if (sharedClient == null) {
                    String uri = System.getProperty("mongo.uri",
                            System.getenv().getOrDefault("MONGO_URI", BookService.DEFAULT_MONGO_URI));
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
     * Creates an author profile.
     *
     * @param name       full name (required)
     * @param birthDate  optional birth date
     * @param nationality optional nationality
     * @param email      optional contact email
     * @return the persisted author with generated id and timestamps
     */
    public Author createAuthor(String name, Date birthDate, String nationality, String email) {
        ObjectId oid = new ObjectId();
        Date now = new Date();

        Author author = new Author();
        author.setId(oid.toHexString());
        author.setName(name);
        author.setBirthDate(birthDate);
        author.setNationality(nationality);
        author.setEmail(email);
        author.setActive(true);
        author.setCreatedAt(now);
        author.setUpdatedAt(now);

        getCollection().insertOne(new Document("_id", oid)
                .append("name", name)
                .append("birthDate", birthDate)
                .append("nationality", nationality)
                .append("email", email)
                .append("active", true)
                .append("createdAt", now)
                .append("updatedAt", now));
        return author;
    }

    /**
     * Lists active authors (soft-deleted excluded).
     *
     * @return the active authors
     */
    public ArrayList<Author> listAuthors() {
        FindIterable<Document> iterable = getCollection().find(new Document("active", true));
        ArrayList<Author> authors = new ArrayList<>();
        for (Document doc : iterable.into(new ArrayList<>())) {
            authors.add(documentToAuthor(doc));
        }
        return authors;
    }

    /**
     * Retrieves a single author by identifier.
     *
     * @param id author identifier (MongoDB ObjectId hex string)
     * @return the author, or {@code null} when unknown or invalid
     */
    public Author getAuthor(String id) {
        if (id == null || !ObjectId.isValid(id)) {
            return null;
        }
        Document doc = getCollection().find(new Document("_id", new ObjectId(id))).first();
        return doc != null ? documentToAuthor(doc) : null;
    }

    /**
     * Soft-deletes an author: sets {@code active=false}, records {@code deletedAt} and
     * refreshes {@code updatedAt}.
     *
     * @param id author identifier
     * @return {@code true} when an active or inactive author existed and was updated
     */
    public boolean deleteAuthor(String id) {
        if (id == null || !ObjectId.isValid(id)) {
            return false;
        }
        Document query = new Document("_id", new ObjectId(id));
        if (getCollection().find(query).first() == null) {
            return false;
        }
        Date now = new Date();
        getCollection().updateOne(query, new Document("$set",
                new Document("active", false).append("deletedAt", now).append("updatedAt", now)));
        return true;
    }

    private Author documentToAuthor(Document doc) {
        Author author = new Author();
        author.setId(doc.getObjectId("_id").toHexString());
        author.setName(doc.getString("name"));
        author.setBirthDate(doc.getDate("birthDate"));
        author.setNationality(doc.getString("nationality"));
        author.setEmail(doc.getString("email"));
        author.setActive(doc.getBoolean("active", false));
        author.setCreatedAt(doc.getDate("createdAt"));
        author.setUpdatedAt(doc.getDate("updatedAt"));
        author.setDeletedAt(doc.getDate("deletedAt"));
        return author;
    }
}
