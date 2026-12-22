package it.gov.pagopa.pu.pagopapayments.config.rest;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;

class BodyPrinterWhenErrorInterceptorTest {

  private final BodyPrinterWhenErrorInterceptor interceptor = new BodyPrinterWhenErrorInterceptor("APPNAME");
  private final MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.GET, URI.create("http://www.sample.com"));

  @Test
  void givenErrorResponseWhenInterceptThenResponseIsReturned() throws IOException {
    byte[] body = "ERROR\nBODY".getBytes(StandardCharsets.UTF_8);

    try (MockClientHttpResponse response = new MockClientHttpResponse(body, HttpStatus.BAD_REQUEST)) {
      ClientHttpResponse result = interceptor.intercept(request, new byte[0], (req, reqBody) -> response);

      Assertions.assertSame(response, result);
    }
  }

  @Test
  void givenSuccessResponseWhenInterceptThenResponseIsUntouched() throws IOException {
    try (MockClientHttpResponse response = new MockClientHttpResponse("OK".getBytes(StandardCharsets.UTF_8), HttpStatus.OK)) {
      ClientHttpResponse result = interceptor.intercept(request, new byte[0], (req, reqBody) -> response);

      Assertions.assertSame(response, result);
    }
  }
}
