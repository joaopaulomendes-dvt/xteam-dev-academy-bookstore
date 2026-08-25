package com.bookstore;

import com.bookstore.controller.AuthorController;
import com.bookstore.controller.BookController;
import com.bookstore.controller.GenericExceptionMapper;
import com.bookstore.controller.OpenApiController;
import com.bookstore.controller.TraceIdFilter;
import jakarta.ws.rs.ApplicationPath;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.jsonb.JsonBindingFeature;
import org.glassfish.jersey.server.ResourceConfig;

import java.net.URI;

/**
 * Entry point for the Bookstore API.
 *
 * <p>Starts an embedded Grizzly HTTP server with Jersey JAX-RS on port 8080,
 * base path {@code /api}, and registers a shutdown hook for a graceful stop. Cross-cutting
 * concerns: trace id + JSON access log ({@link TraceIdFilter}), global error mapping
 * ({@link GenericExceptionMapper}), served OpenAPI spec + Swagger UI
 * ({@link OpenApiController}).
 */
@ApplicationPath("/api")
public class BookstoreApp {

    /** Starts the embedded Grizzly HTTP server. */
    public static void main(String[] args) {
        String base = "http://0.0.0.0:8080/api/";
        ResourceConfig rc = new ResourceConfig()
                .register(JsonBindingFeature.class)
                .register(BookController.class)
                .register(AuthorController.class)
                .register(OpenApiController.class)
                .register(TraceIdFilter.class)
                .register(GenericExceptionMapper.class);

        HttpServer server = GrizzlyHttpServerFactory.createHttpServer(URI.create(base), rc);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.shutdown();
            System.out.println("Bookstore API stopped.");
        }));
        System.out.println("Bookstore API started at " + base);
    }
}
