package com.trovanahub.gwena.api.hie;

import com.trovanahub.gwena.hie.HieErrorKind;
import com.trovanahub.gwena.hie.HieException;
import com.trovanahub.gwena.hie.port.HttpTransport;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/** {@link HttpTransport} on the JDK HTTP client. Redirects are not followed: AfyaLink is called directly. */
public final class JdkHttpTransport implements HttpTransport {

  private final HttpClient client;

  public JdkHttpTransport(Duration connectTimeout) {
    this.client = HttpClient.newBuilder()
        .connectTimeout(connectTimeout)
        .followRedirects(HttpClient.Redirect.NEVER)
        .build();
  }

  @Override
  public Response send(Request request) {
    HttpRequest.BodyPublisher body = request.body() == null
        ? HttpRequest.BodyPublishers.noBody()
        : HttpRequest.BodyPublishers.ofByteArray(request.body());
    HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(request.url()))
        .timeout(request.timeout())
        .method(request.method().name(), body);
    request.headers().forEach(b::header);
    try {
      HttpResponse<byte[]> r = client.send(b.build(), HttpResponse.BodyHandlers.ofByteArray());
      Map<String, String> headers = new LinkedHashMap<>();
      r.headers().map().forEach((k, v) -> headers.put(k, v.isEmpty() ? "" : String.join(",", v)));
      return new Response(r.statusCode(), headers, r.body());
    } catch (IOException e) {
      // The URL may carry identifiers in its query, so it is not included.
      throw new HieException(
          HieErrorKind.TRANSPORT, "AfyaLink unreachable: " + e.getClass().getSimpleName(), null, null, null, null);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new HieException(HieErrorKind.TRANSPORT, "AfyaLink call interrupted");
    }
  }

}
