package com.bookstore.integration;

import com.bookstore.config.BookstoreConfig;
import com.bookstore.config.MongoClientProvider;
import com.bookstore.controller.BookController;
import com.bookstore.controller.CreateBookDTO;
import com.bookstore.controller.UpdateBookDTO;
import com.bookstore.exception.ProblemDetailsMapper;
import com.bookstore.filter.TraceIdFilter;
import com.bookstore.model.Book;
import com.bookstore.service.BookService;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.glassfish.jersey.jsonb.JsonBindingFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.test.JerseyTest;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Testcontainers
@Disabled("Requires Docker to run Testcontainers")
class BookstoreIntegrationTest extends JerseyTest {
    @Container
    static final MongoDBContainer mongo = new MongoDBContainer("mongo:7.1.0");

    @Override
    protected ResourceConfig configure() {
        BookstoreConfig config = new BookstoreConfig(mongo.getReplicaSetUrl(), "bookstore", "books");
        MongoClientProvider provider = new MongoClientProvider(config);
        BookService service = new BookService(provider, config);

        return new ResourceConfig()
                .register(JsonBindingFeature.class)
                .register(new BookController(service))
                .register(ProblemDetailsMapper.class)
                .register(TraceIdFilter.class);
    }

    @Test
    void createThenListShowsBook() {
        CreateBookDTO request = new CreateBookDTO();
        request.setTitle("Integration Test");
        request.setAuthor("Tester");
        request.setCategoryId("Fiction");
        request.setQuantity(2);

        Book created = target("/books").request()
                .post(Entity.entity(request, MediaType.APPLICATION_JSON), Book.class);

        List<Book> books = target("/books").request().get(new GenericType<>() {});
        assertEquals(1, books.size());
        assertEquals(created.getId(), books.get(0).getId());
    }

    @Test
    void discontinueSetsInactiveDate() {
        CreateBookDTO create = new CreateBookDTO();
        create.setTitle("Discontinue");
        create.setAuthor("Writer");
        create.setCategoryId("Fiction");

        Book created = target("/books").request()
                .post(Entity.entity(create, MediaType.APPLICATION_JSON), Book.class);

        UpdateBookDTO update = new UpdateBookDTO();
        update.setId(created.getId());
        update.setQuantity(5);
        update.setActive(false);

        Book discontinued = target("/books").request()
                .put(Entity.entity(update, MediaType.APPLICATION_JSON), Book.class);

        assertFalse(discontinued.isActive());
        assertNotNull(discontinued.getInactiveDate());
    }

    @Test
    void authorFilterReturnsNotImplemented() {
        Response response = target("/books/single").queryParam("author", "Tester").request().get();
        assertEquals(Response.Status.NOT_IMPLEMENTED.getStatusCode(), response.getStatus());
    }
}
