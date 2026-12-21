package it.gov.pagopa.pu.pagopapayments.config.rest;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.mock.http.client.MockClientHttpRequest;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TransientErrorRetryInterceptorTest {

  private final MockClientHttpRequest request =
    new MockClientHttpRequest(HttpMethod.GET, URI.create("http://example.test/resource"));
  private final byte[] body = "request".getBytes(StandardCharsets.UTF_8);

  @Test
  void givenServerErrorThenSuccessWhenInterceptThenRetriesAndReturnsSuccess() throws IOException {
    ClientHttpResponse serverError = mockResponse(HttpStatus.SERVICE_UNAVAILABLE);
    ClientHttpResponse success = mockResponse(HttpStatus.OK);
    AtomicInteger calls = new AtomicInteger();
    TransientErrorRetryInterceptor interceptor = new TransientErrorRetryInterceptor(3, 0);

    ClientHttpResponse result = interceptor.intercept(request, body, (req, reqBody) ->
      calls.getAndIncrement() == 0 ? serverError : success);

    assertSame(success, result);
    assertEquals(2, calls.get());
    verify(serverError).close();
    verify(success, never()).close();
  }

  @Test
  void givenTooManyRequestsWhenInterceptThenRetries() throws IOException {
    ClientHttpResponse tooManyRequests = mockResponse(HttpStatus.TOO_MANY_REQUESTS);
    ClientHttpResponse success = mockResponse(HttpStatus.OK);
    AtomicInteger calls = new AtomicInteger();
    TransientErrorRetryInterceptor interceptor = new TransientErrorRetryInterceptor(2, 0);

    ClientHttpResponse result = interceptor.intercept(request, body, (req, reqBody) ->
      calls.getAndIncrement() == 0 ? tooManyRequests : success);

    assertSame(success, result);
    assertEquals(2, calls.get());
    verify(tooManyRequests).close();
  }

  @Test
  void givenNonRetryableResponseWhenInterceptThenDoesNotRetryOrCloseResponse() throws IOException {
    ClientHttpResponse badRequest = mockResponse(HttpStatus.BAD_REQUEST);
    AtomicInteger calls = new AtomicInteger();
    TransientErrorRetryInterceptor interceptor = new TransientErrorRetryInterceptor(3, 0);

    ClientHttpResponse result = interceptor.intercept(request, body, (req, reqBody) -> {
      calls.incrementAndGet();
      return badRequest;
    });

    assertSame(badRequest, result);
    assertEquals(1, calls.get());
    verify(badRequest, never()).close();
  }

  @Test
  void givenRetryLimitReachedWhenInterceptThenReturnsLastResponse() throws IOException {
    ClientHttpResponse firstError = mockResponse(HttpStatus.INTERNAL_SERVER_ERROR);
    ClientHttpResponse lastError = mockResponse(HttpStatus.BAD_GATEWAY);
    AtomicInteger calls = new AtomicInteger();
    TransientErrorRetryInterceptor interceptor = new TransientErrorRetryInterceptor(2, 0);

    ClientHttpResponse result = interceptor.intercept(request, body, (req, reqBody) ->
      calls.getAndIncrement() == 0 ? firstError : lastError);

    assertSame(lastError, result);
    assertEquals(2, calls.get());
    verify(firstError).close();
    verify(lastError, never()).close();
  }

  @Test
  void givenNonPositiveMaxAttemptsWhenInterceptThenExecutesOnce() throws IOException {
    ClientHttpResponse serverError = mockResponse(HttpStatus.INTERNAL_SERVER_ERROR);
    AtomicInteger calls = new AtomicInteger();
    TransientErrorRetryInterceptor interceptor = new TransientErrorRetryInterceptor(0, 0);

    ClientHttpResponse result = interceptor.intercept(request, body, (req, reqBody) -> {
      calls.incrementAndGet();
      return serverError;
    });

    assertSame(serverError, result);
    assertEquals(1, calls.get());
  }

  @Test
  void givenThreadInterruptedBeforeRetryWhenInterceptThenThrowsAndPreservesInterrupt()
    throws IOException {
    ClientHttpResponse serverError = mockResponse(HttpStatus.INTERNAL_SERVER_ERROR);
    Thread.currentThread().interrupt();

    try {
      InterruptedIOException exception = assertThrows(
        InterruptedIOException.class,
        () -> new TransientErrorRetryInterceptor(2, 0)
          .intercept(request, body, (req, reqBody) -> serverError));

      assertEquals("Interrupted while waiting for a retry", exception.getMessage());
      assertTrue(Thread.currentThread().isInterrupted());
      verify(serverError).close();
    } finally {
      Thread.interrupted();
    }
  }

  private ClientHttpResponse mockResponse(HttpStatus status) throws IOException {
    ClientHttpResponse response = mock(ClientHttpResponse.class);
    when(response.getStatusCode()).thenReturn(status);
    return response;
  }
}
