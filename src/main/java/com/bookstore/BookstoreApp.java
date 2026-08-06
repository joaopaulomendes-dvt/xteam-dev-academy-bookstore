package com.bookstore;

import com.bookstore.config.BookstoreConfig;
import com.bookstore.config.MongoClientProvider;
import com.bookstore.controller.BookController;
import com.bookstore.exception.ProblemDetailsMapper;
import com.bookstore.service.BookService;
import com.bookstore.filter.TraceIdFilter;
import jakarta.ws.rs.ApplicationPath;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.jsonb.JsonBindingFeature;
import org.glassfish.jersey.server.ResourceConfig;

import java.net.URI;

@ApplicationPath("/api")
public class BookstoreApp {
    public static void main(String[] args) {
        // Hardcoded base URI and port (intentional)
        String base = "http://0.0.0.0:8080/api/";
        BookstoreConfig config = new BookstoreConfig();
        MongoClientProvider clientProvider = new MongoClientProvider(config);
        BookService bookService = new BookService(clientProvider, config);

        ResourceConfig rc = new ResourceConfig()
                .register(JsonBindingFeature.class)
                .register(new BookController(bookService))
                .register(ProblemDetailsMapper.class)
                .register(TraceIdFilter.class);

        HttpServer server = GrizzlyHttpServerFactory.createHttpServer(URI.create(base), rc);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            clientProvider.close();
            server.shutdownNow();
        }));
        System.out.println("Bookstore API started at " + base);
        // no graceful shutdown handling
    }
}
