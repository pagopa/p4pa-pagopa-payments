package it.gov.pagopa.pu.pagopapayments.connector.pagopa.paymentsreporting.config;

import it.gov.pagopa.nodo.fdrorganization.client.generated.OrganizationsApi;
import it.gov.pagopa.nodo.fdrorganization.dto.generated.ErrorMessage;
import it.gov.pagopa.nodo.fdrorganization.dto.generated.ErrorResponse;
import it.gov.pagopa.nodo.fdrorganization.generated.ApiClient;
import it.gov.pagopa.nodo.fdrorganization.generated.auth.ApiKeyAuth;
import it.gov.pagopa.pu.pagopapayments.config.rest.HttpClientErrorJsonBodyHandler;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class PaymentsReportingApisHolder {
  private final RestClient restClient;
  private final PaymentsReportingApiClientConfig clientConfig;

  private final Map<String, OrganizationsApi> paymentsReportingApisApiMap = new ConcurrentHashMap<>();

  public PaymentsReportingApisHolder(
    RestClient.Builder restClientBuilder,
    PaymentsReportingApiClientConfig clientConfig,
    JsonMapper jsonMapper) {
    this.clientConfig = clientConfig;
    this.restClient = clientConfig.buildRestClient(restClientBuilder, new HttpClientErrorJsonBodyHandler<>(jsonMapper, "NODO-FDR-ORGANIZATION",
      ErrorResponse.class, ErrorResponse::getAppErrorCode,
      errorDTO -> Optional.ofNullable(errorDTO.getErrors())
        .map(e -> e.stream().map(ErrorMessage::getMessage).collect(Collectors.joining(",")))
        .orElse(errorDTO.getHttpStatusDescription())
    ));
  }

  public OrganizationsApi getOrganizationApi(String apiKey) {
    return paymentsReportingApisApiMap.computeIfAbsent(apiKey,
      key -> new OrganizationsApi(buildApiClient(key))
    );
  }

  private ApiClient buildApiClient(String apiKey) {
    ApiClient apiClient = new ApiClient(restClient);
    apiClient.setBasePath(clientConfig.getBaseUrl());
    ((ApiKeyAuth)apiClient.getAuthentication("apiKeyHeader")).setApiKey(apiKey);
    return apiClient;
  }
}
