package com.bookstore.controller;

import jakarta.ws.rs.core.Response;

import java.util.UUID;

/**
 * RFC 7807 problem-details payload returned for 4xx/5xx responses.
 *
 * <p>Serialized as {@code application/problem+json} with {@code type}, {@code title},
 * {@code status}, {@code detail} and {@code instance} (a unique trace id for this occurrence).
 */
public class ErrorResponse {

    /** Media type for RFC 7807 problem-details responses. */
    public static final String MEDIA_TYPE = "application/problem+json";

    private static final String TYPE_BASE = "https://bookstore.api/problems/";

    private final String type;
    private final String title;
    private final int status;
    private final String detail;
    private final String instance;

    private ErrorResponse(String type, String title, int status, String detail) {
        this.type = type;
        this.title = title;
        this.status = status;
        this.detail = detail;
        this.instance = UUID.randomUUID().toString();
    }

    /** Creates a 400 Bad Request problem. */
    public static ErrorResponse validation(String detail) {
        return new ErrorResponse(TYPE_BASE + "validation",
                Response.Status.BAD_REQUEST.getReasonPhrase(),
                Response.Status.BAD_REQUEST.getStatusCode(), detail);
    }

    /** Creates a 404 Not Found problem. */
    public static ErrorResponse notFound(String detail) {
        return new ErrorResponse(TYPE_BASE + "not-found",
                Response.Status.NOT_FOUND.getReasonPhrase(),
                Response.Status.NOT_FOUND.getStatusCode(), detail);
    }

    /** Creates a 500 Internal Server Error problem. */
    public static ErrorResponse internal(String detail) {
        return new ErrorResponse(TYPE_BASE + "internal-error",
                Response.Status.INTERNAL_SERVER_ERROR.getReasonPhrase(),
                Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(), detail);
    }

    /** Returns the URI identifying the problem type. */
    public String getType() {
        return type;
    }

    /** Returns the short human-readable title. */
    public String getTitle() {
        return title;
    }

    /** Returns the HTTP status code. */
    public int getStatus() {
        return status;
    }

    /** Returns the human-readable explanation for this occurrence. */
    public String getDetail() {
        return detail;
    }

    /** Returns the trace id identifying this specific occurrence. */
    public String getInstance() {
        return instance;
    }
}
