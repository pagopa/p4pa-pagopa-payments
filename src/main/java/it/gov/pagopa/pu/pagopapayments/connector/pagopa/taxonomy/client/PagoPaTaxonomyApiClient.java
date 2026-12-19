package it.gov.pagopa.pu.pagopapayments.connector.pagopa.taxonomy.client;

import it.gov.pagopa.pu.pagopapayments.config.rest.BodyPrinterWhenErrorInterceptor;
import it.gov.pagopa.pu.pagopapayments.connector.pagopa.taxonomy.dto.PaTaxonomyDTO;
import it.gov.pagopa.pu.pagopapayments.exception.common.InvalidValueException;
import it.gov.pagopa.pu.pagopapayments.utils.ErrorCodeConstants;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

@Service
public class PagoPaTaxonomyApiClient {

  private final RestClient restClient;
  private final ObjectMapper objectMapper;

  public PagoPaTaxonomyApiClient(
    @Value("${rest.pagopa-taxonomies.base-url}") String baseUrl,
    @Value("${rest.pagopa-taxonomies.print-body-when-error}") boolean printBodyWhenError,

    RestClient.Builder restClientBuilder,
    ObjectMapper objectMapper
  ) {
    if (printBodyWhenError) {
      restClientBuilder.requestInterceptors(interceptors ->
        interceptors.add(new BodyPrinterWhenErrorInterceptor("PAGOPA-TAXONOMIES"))
      );
    }

    this.restClient = restClientBuilder
      .baseUrl(baseUrl)
      .build();
    this.objectMapper = objectMapper;
  }

  public List<PaTaxonomyDTO> getTaxonomies() {
    String json = restClient.get().retrieve().body(String.class);
    return deserializeTaxonomies(json);
  }

  private List<PaTaxonomyDTO> deserializeTaxonomies(String json) {
    try {
      return objectMapper.readValue(json, new TypeReference<>() {});
    } catch (JacksonException e) {
      throw new InvalidValueException(ErrorCodeConstants.ERROR_CODE_JSON_DESERIALIZATION_ERROR, "Error deserializing object to JSON:" + e.getMessage());
    }
  }

}
