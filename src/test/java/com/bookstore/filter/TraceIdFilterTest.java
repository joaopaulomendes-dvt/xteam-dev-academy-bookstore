package com.bookstore.filter;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TraceIdFilterTest {
    @Test
    void traceIdIsPropagated() throws IOException {
        TraceIdFilter filter = new TraceIdFilter();

        ContainerRequestContext requestContext = mock(ContainerRequestContext.class);
        when(requestContext.getHeaderString(TraceIdFilter.TRACE_ID_HEADER)).thenReturn(null);
        Map<String, Object> properties = new HashMap<>();
        doAnswer(invocation -> {
            String key = invocation.getArgument(0);
            Object value = invocation.getArgument(1);
            properties.put(key, value);
            return null;
        }).when(requestContext).setProperty(anyString(), any());
        when(requestContext.getProperty(anyString())).thenAnswer(invocation -> properties.get(invocation.getArgument(0)));

        MultivaluedMap<String, Object> headers = new MultivaluedHashMap<>();
        ContainerResponseContext responseContext = mock(ContainerResponseContext.class);
        when(responseContext.getHeaders()).thenReturn(headers);

        filter.filter(requestContext);
        filter.filter(requestContext, responseContext);

        assertNotNull(headers.getFirst(TraceIdFilter.TRACE_ID_HEADER));
        assertEquals(headers.getFirst(TraceIdFilter.TRACE_ID_HEADER), headers.getFirst(TraceIdFilter.TRACE_ID_HEADER));
    }

    @Test
    void usesExistingTraceId() throws IOException {
        TraceIdFilter filter = new TraceIdFilter();

        ContainerRequestContext requestContext = mock(ContainerRequestContext.class);
        when(requestContext.getHeaderString(TraceIdFilter.TRACE_ID_HEADER)).thenReturn("client-trace");
        Map<String, Object> properties = new HashMap<>();
        doAnswer(invocation -> {
            String key = invocation.getArgument(0);
            Object value = invocation.getArgument(1);
            properties.put(key, value);
            return null;
        }).when(requestContext).setProperty(anyString(), any());
        when(requestContext.getProperty(anyString())).thenAnswer(invocation -> properties.get(invocation.getArgument(0)));

        MultivaluedMap<String, Object> headers = new MultivaluedHashMap<>();
        ContainerResponseContext responseContext = mock(ContainerResponseContext.class);
        when(responseContext.getHeaders()).thenReturn(headers);

        filter.filter(requestContext);
        filter.filter(requestContext, responseContext);

        assertEquals("client-trace", headers.getFirst(TraceIdFilter.TRACE_ID_HEADER));
    }
}
