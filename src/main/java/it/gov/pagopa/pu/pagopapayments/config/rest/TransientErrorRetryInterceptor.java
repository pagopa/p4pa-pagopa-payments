package it.gov.pagopa.pu.pagopapayments.config.rest;

import it.gov.pagopa.pu.pagopapayments.utils.SecurityUtils;
import jakarta.annotation.Nonnull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;
import java.io.InterruptedIOException;

/**
 * It will retry the invocation when the response status is 5xx or 429 (Too Many Requests), waiting
 * <code>waitTimeMillis</code> between attempts. After the last attempt, the response is returned as is, in order to
 * let the status handlers of the RestClient transcode it.
 */
@Slf4j
public class TransientErrorRetryInterceptor implements ClientHttpRequestInterceptor {

  private final int maxAttempts;
  private final long waitTimeMillis;

  public TransientErrorRetryInterceptor(int maxAttempts, long waitTimeMillis) {
    this.maxAttempts = Math.max(1, maxAttempts);
    this.waitTimeMillis = waitTimeMillis;
  }

  @Override
  @Nonnull
  public ClientHttpResponse intercept(@Nonnull HttpRequest request, @Nonnull byte[] body, @Nonnull ClientHttpRequestExecution execution) throws IOException {
    int attempts = 1;
    ClientHttpResponse response = execution.execute(request, body);
    while (attempts < maxAttempts && isRetryable(response.getStatusCode())) {
      log.info("Retrying {} {}: attempt {} of {} returned {}", request.getMethod(), SecurityUtils.removePiiFromURI(request.getURI()), attempts, maxAttempts, response.getStatusCode());
      response.close();
      sleepBeforeRetry();
      attempts++;
      response = execution.execute(request, body);
    }
    return response;
  }

  private static boolean isRetryable(HttpStatusCode statusCode) {
    return statusCode.is5xxServerError() || statusCode.value() == 429;
  }

  private void sleepBeforeRetry() throws InterruptedIOException {
    try {
      Thread.sleep(waitTimeMillis);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      InterruptedIOException interrupted = new InterruptedIOException("Interrupted while waiting for a retry");
      interrupted.initCause(e);
      throw interrupted;
    }
  }
}
