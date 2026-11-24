package com.trovanahub.gwena.hie.port;

import java.time.Duration;
import java.util.Map;

/** Minimal HTTP transport so hie-core does not depend on a specific HTTP client library. */
public interface HttpTransport {

  enum Method { GET, POST, PUT, PATCH, DELETE }

  record Request(Method method, String url, Map<String, String> headers, byte[] body, Duration timeout) {
    public Request {
      headers = headers == null ? Map.of() : Map.copyOf(headers);
    }
  }

  record Response(int status, Map<String, String> headers, byte[] body) {
    public Response {
      headers = headers == null ? Map.of() : Map.copyOf(headers);
    }
  }

  /**
   * Sends the request. Implementations throw {@link com.trovanahub.gwena.hie.HieException} of kind
   * TRANSPORT for network failures (DNS, TLS, timeout, connection refused) and return a Response for
   * any HTTP status.
   */
  Response send(Request request);
}
