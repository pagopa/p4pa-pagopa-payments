package it.gov.pagopa.pu.pagopapayments.connector.organization.config;

import it.gov.pagopa.pu.organization.client.generated.*;
import it.gov.pagopa.pu.organization.dto.generated.OrganizationErrorDTO;
import it.gov.pagopa.pu.organization.generated.ApiClient;
import it.gov.pagopa.pu.pagopapayments.config.rest.HttpClientErrorJsonBodyHandler;
import it.gov.pagopa.pu.pagopapayments.connector.organization.mapper.OrganizationErrorDTOMapper;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

@Service
public class OrganizationApisHolder {

  private final OrganizationEntityControllerApi organizationEntityControllerApi;
  private final OrganizationSearchControllerApi organizationSearchControllerApi;
  private final OrganizationApi organizationApi;
  private final BrokerEntityControllerApi brokerEntityControllerApi;
  private final BrokerApi brokerApi;
  private final BrokerSearchControllerApi brokerSearchControllerApi;
  private final StationSearchControllerApi stationSearchControllerApi;

  private final ThreadLocal<String> bearerTokenHolder = new ThreadLocal<>();

  public OrganizationApisHolder(
    OrganizationApiClientConfig clientConfig,
    RestClient.Builder restClientBuilder,
    JsonMapper jsonMapper
  ) {
    RestClient restClient = clientConfig.buildRestClient(restClientBuilder,
      new HttpClientErrorJsonBodyHandler<>(jsonMapper, "ORGANIZATION", OrganizationErrorDTO.class, OrganizationErrorDTOMapper::map));
    ApiClient apiClient = new ApiClient(restClient);
    apiClient.setBasePath(clientConfig.getBaseUrl());
    apiClient.setBearerToken(bearerTokenHolder::get);

    this.organizationEntityControllerApi = new OrganizationEntityControllerApi(apiClient);
    this.organizationSearchControllerApi = new OrganizationSearchControllerApi(apiClient);
    this.organizationApi = new OrganizationApi(apiClient);
    this.brokerEntityControllerApi = new BrokerEntityControllerApi(apiClient);
    this.brokerApi = new BrokerApi(apiClient);
    this.brokerSearchControllerApi = new BrokerSearchControllerApi(apiClient);
    this.stationSearchControllerApi = new StationSearchControllerApi(apiClient);
  }

  @PreDestroy
  public void unload() {
    bearerTokenHolder.remove();
  }

  public OrganizationEntityControllerApi getOrganizationEntityControllerApi(String accessToken) {
    return getApi(accessToken, organizationEntityControllerApi);
  }

  public OrganizationSearchControllerApi getOrganizationSearchControllerApi(String accessToken) {
    bearerTokenHolder.set(accessToken);
    return getApi(accessToken, organizationSearchControllerApi);
  }

  public OrganizationApi getOrganizationApi(String accessToken) {
    return getApi(accessToken, organizationApi);
  }

  public BrokerEntityControllerApi getBrokerEntityControllerApi(String accessToken) {
    bearerTokenHolder.set(accessToken);
    return getApi(accessToken, brokerEntityControllerApi);
  }

  public BrokerApi getBrokerApi(String accessToken) {
    bearerTokenHolder.set(accessToken);
    return getApi(accessToken, brokerApi);
  }

  public BrokerSearchControllerApi getBrokerSearchControllerApi(String accessToken) {
    bearerTokenHolder.set(accessToken);
    return getApi(accessToken, brokerSearchControllerApi);
  }

  public StationSearchControllerApi getStationSearchControllerApi(String accessToken) {
    bearerTokenHolder.set(accessToken);
    return getApi(accessToken, stationSearchControllerApi);
  }

  private <T> T getApi(String accessToken, T api) {
    bearerTokenHolder.set(accessToken);
    return api;
  }
}
