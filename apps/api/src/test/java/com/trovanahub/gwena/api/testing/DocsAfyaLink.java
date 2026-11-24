package com.trovanahub.gwena.api.testing;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import tools.jackson.databind.json.JsonMapper;

/**
 * A local stand-in for AfyaLink that serves DHA's published examples (tools/mock-afyalink/recordings).
 * ID number {@code 33333333} finds the example patient; {@code 50300000} makes AfyaLink unavailable;
 * any other number is not found.
 */
public final class DocsAfyaLink implements AutoCloseable {

  public record Seen(String method, String path, String query, String authorization, String facilityId, String facilityIdType) {}

  private static final Path RECORDINGS = Path.of("../../tools/mock-afyalink/recordings");
  private static final JsonMapper MAPPER = JsonMapper.builder().build();

  public final List<Seen> seen = new CopyOnWriteArrayList<>();
  private final HttpServer server;

  public DocsAfyaLink() {
    try {
      server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    server.createContext("/api/v1/", this::handle);
    server.start();
  }

  public String baseUrl() {
    return "http://127.0.0.1:" + server.getAddress().getPort() + "/api/v1";
  }

  private void handle(HttpExchange ex) throws IOException {
    String path = ex.getRequestURI().getPath().substring("/api/v1".length());
    String query = ex.getRequestURI().getRawQuery() == null ? "" : URLDecoder.decode(ex.getRequestURI().getRawQuery(), StandardCharsets.UTF_8);
    seen.add(new Seen(ex.getRequestMethod(), path, query, ex.getRequestHeaders().getFirst("Authorization"),
        ex.getRequestHeaders().getFirst("X-Facility-Id"), ex.getRequestHeaders().getFirst("X-Facility-Id-Type")));
    ex.getRequestBody().readAllBytes();
    int status = 200;
    String file = null;
    if (path.equals("/tenants/token")) {
      file = "docs-tenants-token.json";
    } else if (query.contains("identification_number=50300000")) {
      status = 503;
    } else if (path.equals("/patients") && query.contains("identification_number=33333333")) {
      file = "docs-patients-by-national-id.json";
    } else if (path.equals("/patients/eligibility")) {
      file = "docs-patients-eligibility.json";
    } else {
      status = 404;
    }
    byte[] out = file == null ? new byte[0] : body(file);
    ex.getResponseHeaders().add("Content-Type", "application/json");
    ex.sendResponseHeaders(status, out.length == 0 ? -1 : out.length);
    if (out.length > 0) ex.getResponseBody().write(out);
    ex.close();
  }

  private static byte[] body(String file) throws IOException {
    return MAPPER.writeValueAsBytes(MAPPER.readTree(Files.readString(RECORDINGS.resolve(file))).get("response").get("body"));
  }

  @Override
  public void close() {
    server.stop(0);
  }
}
