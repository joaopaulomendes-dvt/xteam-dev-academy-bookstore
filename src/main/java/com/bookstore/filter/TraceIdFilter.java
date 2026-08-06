package com.bookstore.filter;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;
import org.slf4j.MDC;

import java.io.IOException;
import java.util.UUID;

@Provider
public class TraceIdFilter implements ContainerRequestFilter, ContainerResponseFilter {
    private static final String TRACE_ID = "traceId";

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        String traceId = requestContext.getHeaderString("X-Trace-Id");
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString();
        }
        MDC.put(TRACE_ID, traceId);
        requestContext.setProperty(TRACE_ID, traceId);
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) throws IOException {
        String traceId = (String) requestContext.getProperty(TRACE_ID);
        if (traceId != null) {
            responseContext.getHeaders().add(TRACE_ID, traceId);
        }
        MDC.remove(TRACE_ID);
    }
}
