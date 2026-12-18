package it.gov.pagopa.pu.pagopapayments.connector.cie.config;

import it.gov.pagopa.pu.cie.generated.ApiClient;
import it.gov.pagopa.pu.cie.client.generated.DebtPositionCieApi;
import it.gov.pagopa.pu.cie.dto.generated.ErrorDTO;
import it.gov.pagopa.pu.pagopapayments.config.rest.HttpClientErrorJsonBodyHandler;
import it.gov.pagopa.pu.pagopapayments.connector.cie.mapper.CieErrorDTOMapper;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

@Service
public class CieApisHolder {

  private final DebtPositionCieApi debtPositionCieApi;

  private final ThreadLocal<String> bearerTokenHolder = new ThreadLocal<>();

  public CieApisHolder(
    CieApiClientConfig clientConfig,
    RestClient.Builder restClientBuilder,
    JsonMapper jsonMapper
  ) {
    RestClient restClient = clientConfig.buildRestClient(restClientBuilder,
      new HttpClientErrorJsonBodyHandler<>(jsonMapper, "CIE", ErrorDTO.class, CieErrorDTOMapper::map));
    ApiClient apiClient = new ApiClient(restClient);
    apiClient.setBasePath(clientConfig.getBaseUrl());
    apiClient.setBearerToken(bearerTokenHolder::get);

    this.debtPositionCieApi = new DebtPositionCieApi(apiClient);
  }

  @PreDestroy
  public void unload() {
    bearerTokenHolder.remove();
  }

  /** It will return a {@link DebtPositionCieApi} instrumented with the provided accessToken. Use null if auth is not required */
  public DebtPositionCieApi getDebtPositionCieApi(String accessToken) {
    return getApi(accessToken, debtPositionCieApi);
  }

  private <T> T getApi(String accessToken, T api) {
    bearerTokenHolder.set(accessToken);
    return api;
  }
}
