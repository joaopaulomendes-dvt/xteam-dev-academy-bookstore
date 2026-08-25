package com.bookstore.controller;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Scanner;

/**
 * Serves the OpenAPI specification and a Swagger UI viewer.
 *
 * <p>The spec is loaded from the classpath resource {@code openapi.yaml} (packaged in the fat
 * JAR), falling back to {@code docs/openapi.yaml} when running from the repository checkout.
 */
@Path("/")
public class OpenApiController {

    /** Serves the OpenAPI specification as YAML. */
    @GET
    @Path("/openapi.yaml")
    @Produces("application/yaml")
    public Response openApi() {
        String spec = readSpec();
        if (spec == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .type(ErrorResponse.MEDIA_TYPE)
                    .entity(ErrorResponse.notFound("OpenAPI specification not found."))
                    .build();
        }
        return Response.ok(spec).build();
    }

    /** Serves a minimal Swagger UI page backed by the served spec. */
    @GET
    @Path("/swagger-ui")
    @Produces(MediaType.TEXT_HTML)
    public Response swaggerUi() {
        String html = "<!DOCTYPE html>\n"
                + "<html lang=\"en\">\n"
                + "<head>\n"
                + "  <meta charset=\"UTF-8\">\n"
                + "  <title>Bookstore API — Swagger UI</title>\n"
                + "  <link rel=\"stylesheet\" href=\"https://unpkg.com/swagger-ui-dist@5/swagger-ui.css\">\n"
                + "</head>\n"
                + "<body>\n"
                + "  <div id=\"swagger-ui\"></div>\n"
                + "  <script src=\"https://unpkg.com/swagger-ui-dist@5/swagger-ui-bundle.js\"></script>\n"
                + "  <script>\n"
                + "    window.onload = function () {\n"
                + "      SwaggerUIBundle({ url: '/api/openapi.yaml', dom_id: '#swagger-ui' });\n"
                + "    };\n"
                + "  </script>\n"
                + "</body>\n"
                + "</html>";
        return Response.ok(html).build();
    }

    private String readSpec() {
        try (InputStream in = getClass().getResourceAsStream("/openapi.yaml")) {
            if (in != null) {
                try (Scanner scanner = new Scanner(in, StandardCharsets.UTF_8)) {
                    return scanner.useDelimiter("\\A").hasNext() ? scanner.next() : null;
                }
            }
        } catch (IOException ignored) {
            // fall through to the file fallback
        }
        try (Scanner scanner = new Scanner(Files.newInputStream(
                java.nio.file.Path.of("docs/openapi.yaml")), StandardCharsets.UTF_8)) {
            return scanner.useDelimiter("\\A").hasNext() ? scanner.next() : null;
        } catch (IOException e) {
            return null;
        }
    }
}
