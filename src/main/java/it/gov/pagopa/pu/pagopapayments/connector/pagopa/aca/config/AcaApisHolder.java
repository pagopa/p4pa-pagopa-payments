package it.gov.pagopa.pu.pagopapayments.connector.pagopa.aca.config;

import it.gov.pagopa.pu.aca.client.generated.DebtPositionsApiApi;
import it.gov.pagopa.pu.aca.dto.generated.ProblemJson;
import it.gov.pagopa.pu.aca.generated.ApiClient;
import it.gov.pagopa.pu.pagopapayments.config.rest.HttpClientErrorJsonBodyHandler;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AcaApisHolder {
  private final AcaApiClientConfig clientConfig;
  private final RestClient restClient;
  private final Map<String, DebtPositionsApiApi> apiMap = new ConcurrentHashMap<>();

  public AcaApisHolder(AcaApiClientConfig clientConfig, RestClient.Builder restClientBuilder, JsonMapper jsonMapper) {
    this.clientConfig = clientConfig;
    this.restClient = clientConfig.buildRestClient(restClientBuilder, new HttpClientErrorJsonBodyHandler<>(jsonMapper, "ACA",
      ProblemJson.class, null, ProblemJson::getDetail));
  }

  public DebtPositionsApiApi getDebtPositionsApi(String apiKey) {
    return apiMap.computeIfAbsent(apiKey, key ->
      new DebtPositionsApiApi(buildApiClient(key)));
  }

  private ApiClient buildApiClient(String apiKey) {
    ApiClient apiClient = new ApiClient(restClient);
    apiClient.setBasePath(clientConfig.getBaseUrl());
    apiClient.setApiKey(apiKey);
    return apiClient;
  }
}
