package it.gov.pagopa.pu.pagopapayments.config.rest;

import it.gov.pagopa.pu.pagopapayments.utils.SecurityUtils;
import jakarta.annotation.Nonnull;
import lombok.Getter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpRequest;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * It will log the body of each error response (4xx and 5xx). It requires
 * {@link org.springframework.web.client.RestClient.Builder#bufferContent(java.util.function.BiPredicate)}, in order to let the
 * status handlers read the body again.
 */
public class BodyPrinterWhenErrorInterceptor implements ClientHttpRequestInterceptor {

  @Getter
  private final String applicationName;
  private final Logger errorBodyLogger;

  public BodyPrinterWhenErrorInterceptor(String applicationName) {
    this.applicationName = applicationName;
    this.errorBodyLogger = LoggerFactory.getLogger("REST_INVOKE." + applicationName);
  }

  @Override
  @Nonnull
  public ClientHttpResponse intercept(@Nonnull HttpRequest request, @Nonnull byte[] body, @Nonnull ClientHttpRequestExecution execution) throws IOException {
    ClientHttpResponse response = execution.execute(request, body);
    if (!response.getStatusCode().isError() || !errorBodyLogger.isInfoEnabled()) {
      return response;
    }

    byte[] responseBody = response.getBody().readAllBytes();
    MediaType contentType = response.getHeaders().getContentType();
    Charset charset = contentType != null && contentType.getCharset() != null ? contentType.getCharset() : StandardCharsets.UTF_8;
    errorBodyLogger.info("{} {} Returned status {}: {}",
      request.getMethod(),
      SecurityUtils.removePiiFromURI(request.getURI()),
      response.getStatusCode(),
      new String(responseBody, charset).replace("\n", "").replace("\r", ""));
    return response;
  }
}
