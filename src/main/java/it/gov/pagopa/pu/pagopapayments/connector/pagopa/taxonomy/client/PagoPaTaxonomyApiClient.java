package it.gov.pagopa.pu.pagopapayments.connector.pagopa.taxonomy.client;

import it.gov.pagopa.pu.pagopapayments.config.rest.RestTemplateConfig;
import it.gov.pagopa.pu.pagopapayments.connector.pagopa.taxonomy.dto.PaTaxonomyDTO;
import it.gov.pagopa.pu.pagopapayments.exception.common.InvalidValueException;
import it.gov.pagopa.pu.pagopapayments.utils.ErrorCodeConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

@Service
@Slf4j
public class PagoPaTaxonomyApiClient {

  private final RestTemplate restTemplate;
  private final ObjectMapper objectMapper;
  private final String baseUrl;

  public PagoPaTaxonomyApiClient(
    @Value("${rest.pagopa-taxonomies.base-url}") String baseUrl,
    @Value("${rest.pagopa-taxonomies.print-body-when-error}") boolean printBodyWhenError,

    RestTemplateBuilder restTemplateBuilder,
    ObjectMapper objectMapper
  ) {
    this.restTemplate = restTemplateBuilder.build();
    this.baseUrl = baseUrl;
    this.objectMapper = objectMapper;

    if (printBodyWhenError) {
      restTemplate.setErrorHandler(RestTemplateConfig.bodyPrinterWhenError("PAGOPA-TAXONOMIES"));
    }
  }

  public List<PaTaxonomyDTO> getTaxonomies() {
    String json = restTemplate.getForObject(baseUrl, String.class);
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
