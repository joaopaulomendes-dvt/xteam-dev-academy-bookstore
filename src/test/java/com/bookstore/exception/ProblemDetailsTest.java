package com.bookstore.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProblemDetailsTest {
    @Test
    void factoryCreatesProblemDetails() {
        ProblemDetails problem = ProblemDetails.of(
                "https://example.com/probs/invalid",
                "Bad Request",
                400,
                "Detailed message",
                "/books",
                "trace-123"
        );

        assertEquals("https://example.com/probs/invalid", problem.getType());
        assertEquals("Bad Request", problem.getTitle());
        assertEquals(400, problem.getStatus());
        assertEquals("Detailed message", problem.getDetail());
        assertEquals("/books", problem.getInstance());
        assertEquals("trace-123", problem.getTraceId());
    }

    @Test
    void settersWork() {
        ProblemDetails problem = new ProblemDetails();
        problem.setType("type");
        problem.setTitle("title");
        problem.setStatus(200);
        problem.setDetail("detail");
        problem.setInstance("/path");
        problem.setTraceId("trace-456");

        assertEquals("type", problem.getType());
        assertEquals("title", problem.getTitle());
        assertEquals(200, problem.getStatus());
        assertEquals("detail", problem.getDetail());
        assertEquals("/path", problem.getInstance());
        assertEquals("trace-456", problem.getTraceId());
    }
}
