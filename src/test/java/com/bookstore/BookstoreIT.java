package com.bookstore;

import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.core.Response;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.jsonb.JsonBindingFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end integration test: real MongoDB (Testcontainers) + Grizzly/Jersey server + HTTP
 * client. Opt-in — run with {@code BOOKSTORE_IT=1 mvn test -Dtest=BookstoreIT} (requires Docker).
 */
@Testcontainers(disabledWithoutDocker = true)
@EnabledIfEnvironmentVariable(named = "BOOKSTORE_IT", matches = "1")
@DisplayName("Bookstore IT (Testcontainers)")
class BookstoreIT {

    @Container
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0");

    static HttpServer server;
    static Client client;
    static String base;

    @BeforeAll
    static void startServer() {
        System.setProperty("mongo.uri", MONGO.getReplicaSetUrl());
        ResourceConfig rc = new ResourceConfig()
                .register(JsonBindingFeature.class)
                .register(com.bookstore.controller.BookController.class)
                .register(com.bookstore.controller.AuthorController.class)
                .register(com.bookstore.controller.OpenApiController.class)
                .register(com.bookstore.controller.TraceIdFilter.class)
                .register(com.bookstore.controller.GenericExceptionMapper.class);
        base = "http://localhost:18080/api/";
        server = GrizzlyHttpServerFactory.createHttpServer(URI.create(base), rc);
        client = ClientBuilder.newClient();
    }

    @AfterAll
    static void stopServer() {
        if (client != null) {
            client.close();
        }
        if (server != null) {
            server.shutdown();
        }
    }

    @Test
    @DisplayName("health returns 200")
    void healthReturns200() {
        Response response = client.target(base).path("books/health").request().get();
        assertEquals(200, response.getStatus());
    }

    @Test
    @DisplayName("create book then partial update keeps omitted fields")
    void partialUpdateKeepsOmittedFields() {
        Response create = client.target(base).path("books").request()
                .post(Entity.json("{\"title\":\"IT Book\",\"categoryId\":\"Programming\","
                        + "\"quantity\":5,\"active\":true}"));
        assertEquals(201, create.getStatus());
        String created = create.readEntity(String.class);
        assertTrue(created.contains("\"title\":\"IT Book\""));
        String id = extract(created, "\"id\":\"", "\"");

        Response quantityOnly = client.target(base).path("books").request()
                .put(Entity.json("{\"id\":\"" + id + "\",\"quantity\":42}"));
        assertEquals(200, quantityOnly.getStatus());
        String updated = quantityOnly.readEntity(String.class);
        assertTrue(updated.contains("\"quantity\":42"));
        assertTrue(updated.contains("\"active\":true"), "active must keep its stored value");

        Response fetched = client.target(base).path("books/single")
                .queryParam("name", "IT Book").request().get();
        assertEquals(200, fetched.getStatus());
        assertTrue(fetched.readEntity(String.class).contains("\"quantity\":42"));
    }

    @Test
    @DisplayName("empty update payload returns 400")
    void emptyUpdateReturns400() {
        Response response = client.target(base).path("books").request()
                .put(Entity.json("{\"id\":\"507f1f77bcf86cd799439011\"}"));
        assertEquals(400, response.getStatus());
        assertTrue(response.readEntity(String.class).contains("must be provided"));
    }

    @Test
    @DisplayName("author lifecycle: create, list, get, name limit, soft-delete")
    void authorLifecycle() {
        Response create = client.target(base).path("authors").request()
                .post(Entity.json("{\"name\":\"Kent Beck\",\"nationality\":\"American\"}"));
        assertEquals(201, create.getStatus());
        String author = create.readEntity(String.class);
        String authorId = extract(author, "\"id\":\"", "\"");

        Response tooLong = client.target(base).path("authors").request()
                .post(Entity.json("{\"name\":\"" + "x".repeat(256) + "\"}"));
        assertEquals(400, tooLong.getStatus());

        Response list = client.target(base).path("authors").request().get();
        assertEquals(200, list.getStatus());

        Response get = client.target(base).path("authors/" + authorId).request().get();
        assertEquals(200, get.getStatus());

        Response linkBook = client.target(base).path("books").request()
                .post(Entity.json("{\"title\":\"TDD\",\"author\":\"Kent Beck\","
                        + "\"authorId\":\"" + authorId + "\",\"categoryId\":\"Programming\"}"));
        assertEquals(201, linkBook.getStatus());

        Response byAuthor = client.target(base).path("books")
                .queryParam("authorId", authorId).request().get();
        assertEquals(200, byAuthor.getStatus());
        assertTrue(byAuthor.readEntity(String.class).contains("\"title\":\"TDD\""));

        Response singleByAuthor = client.target(base).path("books/single")
                .queryParam("author", authorId).request().get();
        assertEquals(200, singleByAuthor.getStatus());
        assertTrue(singleByAuthor.readEntity(String.class).contains("\"title\":\"TDD\""));

        Response delete = client.target(base).path("authors/" + authorId).request().delete();
        assertEquals(204, delete.getStatus());
        // Soft-delete: record preserved (GET still 200, inactive, with deletedAt), hidden from the list.
        Response afterDelete = client.target(base).path("authors/" + authorId).request().get();
        assertEquals(200, afterDelete.getStatus());
        String deletedBody = afterDelete.readEntity(String.class);
        assertTrue(deletedBody.contains("\"active\":false"));
        assertTrue(deletedBody.contains("\"deletedAt\""));
        Response listAfterDelete = client.target(base).path("authors").request().get();
        assertEquals(200, listAfterDelete.getStatus());
        assertFalse(listAfterDelete.readEntity(String.class).contains("Kent Beck"));
    }

    @Test
    @DisplayName("responses carry X-Trace-Id and openapi/swagger endpoints are served")
    void observabilityAndDocsEndpoints() {
        Response response = client.target(base).path("books").request().get();
        assertEquals(200, response.getStatus());
        assertNotNull(response.getHeaderString("X-Trace-Id"), "trace id header must be present");

        Response spec = client.target(base).path("openapi.yaml").request().get();
        assertEquals(200, spec.getStatus());
        assertTrue(spec.readEntity(String.class).contains("openapi:"));

        Response ui = client.target(base).path("swagger-ui").request().get();
        assertEquals(200, ui.getStatus());
        assertTrue(ui.readEntity(String.class).contains("swagger-ui"));
    }

    private static String extract(String json, String prefix, String suffix) {
        int start = json.indexOf(prefix) + prefix.length();
        int end = json.indexOf(suffix, start);
        return json.substring(start, end);
    }
}
