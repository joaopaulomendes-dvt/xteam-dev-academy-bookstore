package com.bookstore.filter;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.ext.Provider;
import org.slf4j.MDC;

import java.io.IOException;
import java.util.UUID;

@Provider
@PreMatching
public class TraceIdFilter implements ContainerRequestFilter, ContainerResponseFilter {
    public static final String TRACE_ID_HEADER = "X-Trace-Id";

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        String traceId = requestContext.getHeaderString(TRACE_ID_HEADER);
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString();
        }
        requestContext.setProperty(TRACE_ID_HEADER, traceId);
        MDC.put("traceId", traceId);
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) throws IOException {
        String traceId = (String) requestContext.getProperty(TRACE_ID_HEADER);
        if (traceId != null) {
            MultivaluedMap<String, Object> headers = responseContext.getHeaders();
            headers.putSingle(TRACE_ID_HEADER, traceId);
        }
        MDC.remove("traceId");
    }
}
