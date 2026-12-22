package it.gov.pagopa.pu.pagopapayments.connector.auth.config;

import it.gov.pagopa.pu.auth.client.generated.AuthnApi;
import it.gov.pagopa.pu.auth.client.generated.AuthzApi;
import it.gov.pagopa.pu.auth.dto.generated.AuthErrorDTO;
import it.gov.pagopa.pu.auth.generated.ApiClient;
import it.gov.pagopa.pu.pagopapayments.config.rest.HttpClientErrorJsonBodyHandler;
import it.gov.pagopa.pu.pagopapayments.connector.auth.mapper.AuthErrorDTOMapper;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

@Service
public class AuthApisHolder {

  private final AuthnApi authnApi;
  private final AuthzApi authzApi;

  private final ThreadLocal<String> bearerTokenHolder = new ThreadLocal<>();

  public AuthApisHolder(
    AuthApiClientConfig clientConfig,
    RestClient.Builder restClientBuilder,
    JsonMapper jsonMapper
  ) {
    RestClient restClient = clientConfig.buildRestClient(restClientBuilder,new HttpClientErrorJsonBodyHandler<>(jsonMapper, "AUTH",
        AuthErrorDTO.class, AuthErrorDTOMapper::map));

    ApiClient apiClient = new ApiClient(restClient);
    apiClient.setBasePath(clientConfig.getBaseUrl());
    apiClient.setBearerToken(bearerTokenHolder::get);

    this.authnApi = new AuthnApi(apiClient);
    this.authzApi = new AuthzApi(apiClient);
  }

  @PreDestroy
  public void unload() {
    bearerTokenHolder.remove();
  }

  /**
   * It will return a {@link AuthnApi} instrumented with the provided accessToken. Use null if auth is not required
   */
  public AuthnApi getAuthnApi(String accessToken) {
    return getApi(accessToken, authnApi);
  }

  /**
   * It will return a {@link AuthzApi} instrumented with the provided accessToken. Use null if auth is not required
   */
  public AuthzApi getAuthzApi(String accessToken) {
    bearerTokenHolder.set(accessToken);
    return getApi(accessToken, authzApi);
  }

  private <T> T getApi(String accessToken, T api) {
    bearerTokenHolder.set(accessToken);
    return api;
  }
}
