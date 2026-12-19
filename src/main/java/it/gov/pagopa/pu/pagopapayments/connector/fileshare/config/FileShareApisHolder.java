package it.gov.pagopa.pu.pagopapayments.connector.fileshare.config;

import it.gov.pagopa.pu.fileshare.generated.ApiClient;
import it.gov.pagopa.pu.fileshare.client.generated.IngestionFlowFileApi;
import it.gov.pagopa.pu.fileshare.dto.generated.FileshareErrorDTO;
import it.gov.pagopa.pu.pagopapayments.config.rest.HttpClientErrorJsonBodyHandler;
import it.gov.pagopa.pu.pagopapayments.connector.fileshare.mapper.FileShareErrorDTOMapper;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

@Service
public class FileShareApisHolder {

  private final IngestionFlowFileApi ingestionFlowFileApi;

  private final ThreadLocal<String> bearerTokenHolder = new ThreadLocal<>();

  public FileShareApisHolder(
    FileShareApiClientConfig clientConfig,
    RestClient.Builder restClientBuilder,
    JsonMapper jsonMapper
  ) {
    RestClient restClient = clientConfig.buildRestClient(restClientBuilder,
      new HttpClientErrorJsonBodyHandler<>(jsonMapper, "FILE-SHARE", FileshareErrorDTO.class, FileShareErrorDTOMapper::map));
    ApiClient apiClient = new ApiClient(restClient);
    apiClient.setBasePath(clientConfig.getBaseUrl());
    apiClient.setBearerToken(bearerTokenHolder::get);

    this.ingestionFlowFileApi = new IngestionFlowFileApi(apiClient);
  }

  @PreDestroy
  public void unload() {
    bearerTokenHolder.remove();
  }

  public IngestionFlowFileApi getIngestionFlowFileApi(String accessToken) {
    return getApi(accessToken, ingestionFlowFileApi);
  }

  private <T> T getApi(String accessToken, T api) {
    bearerTokenHolder.set(accessToken);
    return api;
  }
}
