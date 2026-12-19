package it.gov.pagopa.pu.pagopapayments.connector.pagopa.gpd.config;

import it.gov.pagopa.nodo.gpd.client.generated.DebtPositionsApiInstallmentsAndPaymentOptionsManagerApi;
import it.gov.pagopa.nodo.gpd.dto.generated.ProblemJson;
import it.gov.pagopa.nodo.gpd.generated.ApiClient;
import it.gov.pagopa.nodo.gpd.generated.auth.ApiKeyAuth;
import it.gov.pagopa.pu.pagopapayments.config.rest.HttpClientErrorJsonBodyHandler;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GpdApisHolder {
  private final GpdApiClientConfig clientConfig;
  private final RestClient restClient;
  private final Map<String, DebtPositionsApiInstallmentsAndPaymentOptionsManagerApi> apiMap = new ConcurrentHashMap<>();

  public GpdApisHolder(GpdApiClientConfig clientConfig, RestClient.Builder restClientBuilder, JsonMapper jsonMapper) {
    this.clientConfig = clientConfig;
    this.restClient = clientConfig.buildRestClient(restClientBuilder, new HttpClientErrorJsonBodyHandler<>(jsonMapper, "NODO-GPD",
      ProblemJson.class, null, ProblemJson::getDetail));
  }

  public DebtPositionsApiInstallmentsAndPaymentOptionsManagerApi getDebtPositionsApiInstallmentsAndPaymentOptionsManagerApi(String apiKey) {
    return apiMap.computeIfAbsent(apiKey, key ->
      new DebtPositionsApiInstallmentsAndPaymentOptionsManagerApi(buildApiClient(key)));
  }

  private ApiClient buildApiClient(String apiKey) {
    ApiClient apiClient = new ApiClient(restClient);
    apiClient.setBasePath(clientConfig.getBaseUrl());
    ((ApiKeyAuth)apiClient.getAuthentication("apiKeyHeader")).setApiKey(apiKey);
    return apiClient;
  }
}
