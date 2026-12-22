package it.gov.pagopa.pu.pagopapayments.connector.pu_sil.config;

import it.gov.pagopa.pu.pagopapayments.config.rest.HttpClientErrorJsonBodyHandler;
import it.gov.pagopa.pu.pagopapayments.connector.pu_sil.mapper.PuSilErrorDTOMapper;
import it.gov.pagopa.pu.pusil.generated.ApiClient;
import it.gov.pagopa.pu.pusil.client.generated.ActualizationApi;
import it.gov.pagopa.pu.pusil.dto.generated.PuSilErrorDTO;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

@Service
public class PuSilApisHolder {

  private final ActualizationApi actualizationApi;
  private final ThreadLocal<String> bearerTokenHolder = new ThreadLocal<>();


  public PuSilApisHolder(
    PuSilApiClientConfig clientConfig,
    RestClient.Builder restClientBuilder,
    JsonMapper jsonMapper
  ) {

    RestClient restClient = clientConfig.buildRestClient(restClientBuilder,
      new HttpClientErrorJsonBodyHandler<>(jsonMapper, "PU-SIL", PuSilErrorDTO.class, PuSilErrorDTOMapper::map));
    ApiClient apiClient = new ApiClient(restClient);
    apiClient.setBasePath(clientConfig.getBaseUrl());
    apiClient.setBearerToken(bearerTokenHolder::get);

    this.actualizationApi = new ActualizationApi(apiClient);
  }

  @PreDestroy
  public void unload(){
    bearerTokenHolder.remove();
  }

  /** It will return a {@link ActualizationApi} instrumented with the provided accessToken. Use null if auth is not required */
  public ActualizationApi getActualizationApi(String accessToken){
    return getApi(accessToken, actualizationApi);
  }

  private <T> T getApi(String accessToken, T api) {
    bearerTokenHolder.set(accessToken);
    return api;
  }
}
