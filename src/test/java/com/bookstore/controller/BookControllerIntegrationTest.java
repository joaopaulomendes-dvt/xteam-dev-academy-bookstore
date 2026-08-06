package com.bookstore.controller;

import com.bookstore.dto.CreateBookDTO;
import com.bookstore.dto.UpdateBookDTO;
import com.bookstore.exception.GenericExceptionMapper;
import com.bookstore.exception.ProblemDetails;
import com.bookstore.exception.WebApplicationExceptionMapper;
import com.bookstore.filter.TraceIdFilter;
import com.bookstore.persistence.MongoConnection;
import com.bookstore.model.Book;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.bson.types.ObjectId;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.grizzly.http.server.NetworkListener;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.jsonb.JsonBindingFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Testcontainers(disabledWithoutDocker = true)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class BookControllerIntegrationTest {
    private static final String BASE_PATH = "/api/";

    @Container
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0");

    private static HttpServer server;
    private static String baseUri;
    private static Client client;

    @BeforeAll
    static void startServer() throws Exception {
        MongoConnection.overrideUri(MONGO.getReplicaSetUrl());
        ResourceConfig rc = new ResourceConfig()
                .register(JsonBindingFeature.class)
                .register(BookController.class)
                .register(TraceIdFilter.class)
                .register(WebApplicationExceptionMapper.class)
                .register(GenericExceptionMapper.class);

        server = GrizzlyHttpServerFactory.createHttpServer(URI.create("http://localhost:0" + BASE_PATH), rc, false);
        server.start();
        NetworkListener listener = server.getListeners().iterator().next();
        baseUri = "http://localhost:" + listener.getPort() + BASE_PATH;
        client = ClientBuilder.newClient();
    }

    @AfterAll
    static void stopServer() {
        if (client != null) {
            client.close();
        }
        if (server != null) {
            server.shutdownNow();
        }
        MongoConnection.reset();
    }

    @BeforeEach
    void cleanDatabase() {
        MongoConnection.client().getDatabase("bookstore").getCollection("books").drop();
    }

    @AfterEach
    void afterEach() {
        MongoConnection.client().getDatabase("bookstore").getCollection("books").drop();
    }

    @Test
    void createAndRetrieveBookFlow() {
        CreateBookDTO request = new CreateBookDTO();
        request.setTitle("Clean Code");
        request.setAuthor("Robert C. Martin");
        request.setCategoryId("Programming");
        request.setQuantity(4);

        Response createResp = client.target(baseUri)
                .path("books")
                .request()
                .post(Entity.entity(request, MediaType.APPLICATION_JSON));

        assertEquals(201, createResp.getStatus());
        Book created = createResp.readEntity(Book.class);
        assertNotNull(created.getId());
        assertEquals("Clean Code", created.getTitle());
        assertNotNull(createResp.getHeaderString(TraceIdFilter.TRACE_ID_HEADER));

        Response getResp = client.target(baseUri)
                .path("books")
                .path(created.getId())
                .request()
                .get();

        assertEquals(200, getResp.getStatus());
        Book fetched = getResp.readEntity(Book.class);
        assertEquals(created.getId(), fetched.getId());

        UpdateBookDTO updateRequest = new UpdateBookDTO();
        updateRequest.setId(created.getId());
        updateRequest.setQuantity(10);
        updateRequest.setActive(false);

        Response updateResp = client.target(baseUri)
                .path("books")
                .request()
                .put(Entity.entity(updateRequest, MediaType.APPLICATION_JSON));

        assertEquals(200, updateResp.getStatus());
        Book updated = updateResp.readEntity(Book.class);
        assertEquals(10, updated.getQuantity());
        assertEquals(created.getId(), updated.getId());
    }

    @Test
    void listBooksUnknownCategoryReturnsProblemDetails() {
        Response response = client.target(baseUri)
                .path("books")
                .queryParam("category", "Cooking")
                .request()
                .get();

        assertEquals(400, response.getStatus());
        ProblemDetails problem = response.readEntity(ProblemDetails.class);
        assertEquals("Unknown category: Cooking", problem.getDetail());
    }

    @Test
    void getBookByIdNotFoundReturnsProblemDetails() {
        String missingId = new ObjectId().toHexString();
        Response response = client.target(baseUri)
                .path("books")
                .path(missingId)
                .request()
                .get();

        assertEquals(404, response.getStatus());
        ProblemDetails problem = response.readEntity(ProblemDetails.class);
        assertEquals("Book not found", problem.getDetail());
    }
}
