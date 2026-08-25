package com.bookstore.controller;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;

import java.io.IOException;
import java.time.Instant;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Assigns a unique trace id to every request, echoes it on the response as {@code X-Trace-Id},
 * and emits one single-line JSON access log record per request.
 */
@Provider
public class TraceIdFilter implements ContainerRequestFilter, ContainerResponseFilter {

    /** Response header carrying the trace id. */
    public static final String TRACE_HEADER = "X-Trace-Id";

    static final String TRACE_PROPERTY = "bookstore.traceId";
    static final String START_PROPERTY = "bookstore.startNanos";

    private static final Logger LOG = Logger.getLogger(TraceIdFilter.class.getName());

    /** Generates the trace id and records the request start time. */
    @Override
    public void filter(ContainerRequestContext request) throws IOException {
        request.setProperty(TRACE_PROPERTY, UUID.randomUUID().toString());
        request.setProperty(START_PROPERTY, System.nanoTime());
    }

    /** Echoes the trace id header and writes the JSON access log line. */
    @Override
    public void filter(ContainerRequestContext request, ContainerResponseContext response)
            throws IOException {
        Object trace = request.getProperty(TRACE_PROPERTY);
        String traceId = trace != null ? trace.toString() : UUID.randomUUID().toString();
        response.getHeaders().putSingle(TRACE_HEADER, traceId);

        Object start = request.getProperty(START_PROPERTY);
        long durationMs = start != null ? (System.nanoTime() - (Long) start) / 1_000_000L : -1L;
        String record = "{\"ts\":\"" + Instant.now().toString()
                + "\",\"level\":\"INFO\",\"logger\":\"access\""
                + ",\"method\":\"" + escape(request.getMethod())
                + "\",\"path\":\"" + escape(request.getUriInfo().getPath())
                + "\",\"status\":" + response.getStatus()
                + ",\"durationMs\":" + durationMs
                + ",\"traceId\":\"" + traceId + "\"}";
        LOG.info(record);
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
