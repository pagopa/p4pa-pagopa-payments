package it.gov.pagopa.pu.pagopapayments.connector;

import it.gov.pagopa.pu.pagopapayments.config.rest.ApiClientConfig;
import it.gov.pagopa.pu.pagopapayments.config.rest.BodyPrinterWhenErrorInterceptor;
import it.gov.pagopa.pu.pagopapayments.config.rest.HttpClientErrorJsonBodyHandler;
import it.gov.pagopa.pu.pagopapayments.exception.common.RestInvokeNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.response.MockRestResponseCreators;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.IntStream;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.anything;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;

public abstract class BaseApiHolderTest {

  public enum AUTH_TYPE {
    API_KEY,
    BEARER
  }

  protected final RestClient.Builder restClientBuilder = Mockito.spy(RestClient.builder());
  protected final MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).ignoreExpectOrder(true).build();

  @AfterEach
  void clear() {
    server.verify();
    server.reset();
    Mockito.reset(restClientBuilder);
  }

  /**
   * To assert that the applicationName provided to {@link BodyPrinterWhenErrorInterceptor} and {@link HttpClientErrorJsonBodyHandler} matches the package of the connector.
   * It requires the holder to be built with printBodyWhenError enabled.
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  protected void verifyApplicationNameConfiguration(Object api) {
    ArgumentCaptor<HttpClientErrorJsonBodyHandler> handlerCaptor = ArgumentCaptor.forClass(HttpClientErrorJsonBodyHandler.class);
    Mockito.verify(restClientBuilder).defaultStatusHandler(Mockito.eq(HttpClientErrorJsonBodyHandler.HANDLED_STATUS), handlerCaptor.capture());
    HttpClientErrorJsonBodyHandler<?> errorHandler = handlerCaptor.getValue();

    ArgumentCaptor<Consumer<List<ClientHttpRequestInterceptor>>> interceptorsCaptor = ArgumentCaptor.forClass(Consumer.class);
    Mockito.verify(restClientBuilder).requestInterceptors(interceptorsCaptor.capture());
    List<ClientHttpRequestInterceptor> interceptors = new ArrayList<>();
    interceptorsCaptor.getValue().accept(interceptors);
    BodyPrinterWhenErrorInterceptor bodyPrinter = interceptors.stream()
      .filter(BodyPrinterWhenErrorInterceptor.class::isInstance)
      .map(BodyPrinterWhenErrorInterceptor.class::cast)
      .findFirst()
      .orElseThrow(() -> new AssertionError("BodyPrinterWhenErrorInterceptor not configured"));

    String apiPackage = api
      .getClass().getPackageName()
      .replace(".client", "")
      .replace(".generated", "");

    if (errorHandler.getErrorDtoClass() != null) {
      Assertions.assertEquals(
        apiPackage,
        errorHandler.getErrorDtoClass().getPackageName()
          .replace(".dto", "")
          .replace(".generated", "")
      );
    }

    String expectedApplicationName = apiPackage
      .replaceFirst("it\\.gov\\.pagopa\\.(pu\\.)?", "")
      .replace(".", "");
    for (String applicationName : List.of(errorHandler.getApplicationName(), bodyPrinter.getApplicationName())) {
      Assertions.assertEquals(
        expectedApplicationName,
        applicationName.toLowerCase().replace("_", "").replace("-", "")
      );
    }
  }

  protected <T> void assertAuthenticationShouldBeSetInThreadSafeMode(Function<String, T> apiInvoke, Runnable apiUnloader) throws InterruptedException {
    assertAuthenticationShouldBeSetInThreadSafeMode(apiInvoke, apiUnloader, AUTH_TYPE.BEARER, HttpHeaders.AUTHORIZATION);
  }

  @SuppressWarnings("SameParameterValue")
  protected <T> void assertAuthenticationShouldBeSetInThreadSafeMode(Function<String, T> apiInvoke, Runnable apiUnloader, AUTH_TYPE authType, String authHeader) throws InterruptedException {
    List<String> accessTokens = IntStream.rangeClosed(0, 100)
      .mapToObj(i -> "accessToken" + i)
      .toList();

    configureServerExpectations(authType, authHeader, accessTokens);

    try (ExecutorService executorService = Executors.newFixedThreadPool(10)) {
      executorService.invokeAll(accessTokens.stream()
          .map(accessToken -> (Callable<?>) () -> apiInvoke.apply(accessToken))
          .toList())
        .forEach(future -> {
          try {
            future.get();
          } catch (InterruptedException | ExecutionException e) {
            throw new RuntimeException(e);
          }
        });
    }

    apiUnloader.run();

    server.verify();
  }

  protected void configureServerExpectations(AUTH_TYPE authType, String authHeader, List<String> accessTokens) {
    accessTokens.forEach(accessToken -> server
      .expect(ExpectedCount.once(), anything())
      .andExpect(header(authHeader, (authType == AUTH_TYPE.BEARER ? "Bearer " : "") + accessToken))
      .andRespond(MockRestResponseCreators.withNoContent()));
  }

  /**
   * To assert if the retry mechanism is working as expected. Set a test just once per *ApiHolder class (not for each exposed API)
   */
  protected <T> void assertRetry(ApiClientConfig apiClientConfig, Function<String, T> apiInvoke) {
    Assertions.assertTrue(apiClientConfig.getMaxAttempts() > 1, "Please set at least 2 max attempt");

    for (HttpStatus httpStatus : HttpStatus.values()) {
      if (httpStatus.is5xxServerError() || httpStatus.isSameCodeAs(HttpStatus.TOO_MANY_REQUESTS)) {
        // always failing: all the attempts should be performed
        server.expect(ExpectedCount.times(apiClientConfig.getMaxAttempts()), anything())
          .andRespond(MockRestResponseCreators.withStatus(httpStatus));

        Assertions.assertThrows(HttpStatusCodeException.class, () -> apiInvoke.apply("accessToken"), "Unexpected behavior for status " + httpStatus);
        server.verify();
        server.reset();

        // failing just once: it should recover
        server.expect(ExpectedCount.once(), anything())
          .andRespond(MockRestResponseCreators.withStatus(httpStatus));
        server.expect(ExpectedCount.once(), anything())
          .andRespond(MockRestResponseCreators.withNoContent());

        Assertions.assertDoesNotThrow(() -> apiInvoke.apply("accessToken"), "Unexpected behavior for status " + httpStatus);
        server.verify();
        server.reset();
      }
    }
  }

  /**
   * To assert that 4xx errors (except 429) are not retried and are transcoded by the configured error handler
   */
  protected <T> void assertClientErrorTranscodedWithoutRetry(Function<String, T> apiInvoke) {
    server.expect(ExpectedCount.once(), anything())
      .andRespond(MockRestResponseCreators.withStatus(HttpStatus.NOT_FOUND));

    Assertions.assertThrows(RestInvokeNotFoundException.class, () -> apiInvoke.apply("accessToken"));
    server.verify();
    server.reset();
  }
}
