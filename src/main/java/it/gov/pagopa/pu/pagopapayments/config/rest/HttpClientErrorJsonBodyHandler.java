package it.gov.pagopa.pu.pagopapayments.config.rest;

import it.gov.pagopa.pu.pagopapayments.dto.generated.ErrorFieldDTO;
import it.gov.pagopa.pu.pagopapayments.exception.common.*;
import it.gov.pagopa.pu.pagopapayments.utils.SecurityUtils;
import jakarta.annotation.Nonnull;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * It will transcode Http client errors (see {@link #HANDLED_STATUS}) using the provided transcoder.
 * When the error body cannot be deserialized, the default Spring {@link HttpClientErrorException} is thrown.
 * <p>5xx and 429 are not handled here: they are left to the default RestClient status handler (429 is also retried by {@link TransientErrorRetryInterceptor}).
 * <p>The response body must be readable, so it requires {@link RestClient.Builder#bufferContent(java.util.function.BiPredicate)} if other interceptors read it.
 */
@Slf4j
@Getter
public class HttpClientErrorJsonBodyHandler<T> implements RestClient.ResponseSpec.ErrorHandler {

  /** To be used with {@link RestClient.Builder#defaultStatusHandler(Predicate, RestClient.ResponseSpec.ErrorHandler)} */
  public static final Predicate<HttpStatusCode> HANDLED_STATUS = status ->
    status.is4xxClientError() && status.value() != HttpStatus.TOO_MANY_REQUESTS.value();

  /** The information required to transcode an Http error response */
  public record HttpErrorResponse(HttpStatusCode statusCode, String statusText, String body) {
    public String message() {
      return statusCode.value() + " " + statusText;
    }
  }

  private final String applicationName;
  private final JsonMapper jsonMapper;
  private final Class<T> errorDtoClass;
  private final BiFunction<HttpErrorResponse, T, RuntimeException> errorTranscoder;

  public HttpClientErrorJsonBodyHandler(
    JsonMapper jsonMapper,
    String applicationName,
    Class<T> errorDtoClass,
    Function<T, String> errorDto2CodeFunction,
    Function<T, String> errorDto2MessageFunction
  ) {
    this(jsonMapper,
      applicationName,
      errorDtoClass,
      buildDefaultHttpClientExceptionTranscoder(applicationName, errorDto2CodeFunction, errorDto2MessageFunction)
    );
  }

  public HttpClientErrorJsonBodyHandler(
    JsonMapper jsonMapper,
    String applicationName,
    Class<T> errorDtoClass,
    Function<T, PuErrorDTO> errorDtoNormalizer
  ) {
    this(jsonMapper, applicationName, errorDtoClass,
      buildDefaultHttpClientExceptionTranscoder(applicationName, errorDtoNormalizer));
  }

  public HttpClientErrorJsonBodyHandler(JsonMapper jsonMapper, String applicationName, Class<T> errorDtoClass, BiFunction<HttpErrorResponse, T, RuntimeException> httpClientExceptionTranscoder) {
    this.applicationName = applicationName;
    this.jsonMapper = jsonMapper;
    this.errorDtoClass = errorDtoClass;
    this.errorTranscoder = httpClientExceptionTranscoder;
  }

  /** It will transcode the Http client error using just the Http status and the raw body, when the error DTO class is unknown */
  public static HttpClientErrorJsonBodyHandler<Void> statusOnly(String applicationName) {
    return new HttpClientErrorJsonBodyHandler<>(null, applicationName, null,
      buildDefaultHttpClientExceptionTranscoder(applicationName, (Void dto) -> null));
  }

  @Override
  public void handle(@Nonnull HttpRequest request, @Nonnull ClientHttpResponse response) throws IOException {
    HttpStatusCode statusCode = response.getStatusCode();
    String statusText = response.getStatusText();
    byte[] bodyBytes = response.getBody().readAllBytes();
    MediaType contentType = response.getHeaders().getContentType();
    Charset charset = contentType != null && contentType.getCharset() != null ? contentType.getCharset() : StandardCharsets.UTF_8;
    String body = new String(bodyBytes, charset);

    try {
      T errorDTO = errorDtoClass != null && bodyBytes.length > 0
        ? jsonMapper.readValue(body, errorDtoClass)
        : null;
      throw errorTranscoder.apply(new HttpErrorResponse(statusCode, statusText, body), errorDTO);
    } catch (JacksonException jacksonException) {
      log.info("Cannot deserialize error response from request {} {} - {}",
        request.getMethod(),
        SecurityUtils.removePiiFromURI(request.getURI()),
        jacksonException.getMessage());
      throw HttpClientErrorException.create(statusCode, statusText, response.getHeaders(), bodyBytes, charset);
    }
  }

  /** A default transcoder required to invoke {@link HttpClientErrorJsonBodyHandler} which will transcode the Http client error into a BaseBusinessException using code and message extracted from the errorDTO */
  public static <T> BiFunction<HttpErrorResponse, T, RuntimeException> buildDefaultHttpClientExceptionTranscoder(String applicationName, Function<T, String> errorDto2CodeFunction, Function<T, String> errorDto2MessageFunction) {
    return buildDefaultHttpClientExceptionTranscoder(applicationName, errorDTO -> new PuErrorDTO(
      null,
      errorDto2CodeFunction != null ?
        errorDto2CodeFunction.apply(errorDTO)
        : null,
      errorDto2MessageFunction.apply(errorDTO),
      null
    ));
  }

  /** A default transcoder required to invoke {@link HttpClientErrorJsonBodyHandler} which will transcode the Http client error into a BaseBusinessException using the errorDTO normalizer function */
  public static <T> BiFunction<HttpErrorResponse, T, RuntimeException> buildDefaultHttpClientExceptionTranscoder(
    String applicationName,
    Function<T, PuErrorDTO> errorDtoNormalizer
  ) {
    return (errorResponse, errorDTO) -> {
      HttpStatus httpStatus = (HttpStatus) errorResponse.statusCode();
      String code = applicationName + "_" + httpStatus.name();
      String category = null;
      String message = errorResponse.message();
      String body = errorResponse.body();
      List<ErrorFieldDTO> fields = null;

      if(errorDTO != null) {
        PuErrorDTO puErrorDTO = errorDtoNormalizer.apply(errorDTO);

        code = Objects.requireNonNullElse(
          puErrorDTO.code(),
          code);

        category = puErrorDTO.category();
        message = puErrorDTO.message();
        fields = puErrorDTO.fields();
      }

      return switch (httpStatus) {
        case CONFLICT -> new RestInvokeConflictException(applicationName, httpStatus, category, code, message, fields, body);
        case FORBIDDEN -> new RestInvokeForbiddenException(applicationName, httpStatus, category, code, message, body);
        case UNAUTHORIZED -> new RestInvokeNotAuthorizedException(applicationName, httpStatus, category, code, message, body);
        case NOT_FOUND -> new RestInvokeNotFoundException(applicationName, httpStatus, category, code, message, body);
        default -> new RestInvokeInvalidValueException(applicationName, httpStatus, category, code, message, fields, body);
      };
    };
  }
}
