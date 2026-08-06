package com.bookstore;

import com.bookstore.controller.BookController;
import com.bookstore.exception.GenericExceptionMapper;
import com.bookstore.exception.WebApplicationExceptionMapper;
import com.bookstore.filter.TraceIdFilter;
import com.bookstore.persistence.MongoConnection;
import jakarta.ws.rs.ApplicationPath;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.jsonb.JsonBindingFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;

@ApplicationPath("/api")
public class BookstoreApp {
    private static final Logger LOGGER = LoggerFactory.getLogger(BookstoreApp.class);

    public static void main(String[] args) {
        String base = "http://0.0.0.0:8080/api/";
        ResourceConfig rc = new ResourceConfig()
                .register(JsonBindingFeature.class)
                .register(BookController.class)
                .register(TraceIdFilter.class)
                .register(WebApplicationExceptionMapper.class)
                .register(GenericExceptionMapper.class);

        HttpServer server = GrizzlyHttpServerFactory.createHttpServer(URI.create(base), rc);
        LOGGER.info("Bookstore API started at {}", base);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            LOGGER.info("Shutting down Bookstore API");
            server.shutdownNow();
            MongoConnection.close();
        }));
    }
}
