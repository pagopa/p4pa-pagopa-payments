package it.gov.pagopa.pu.pagopapayments.connector.pagopa.taxonomy.client;

import it.gov.pagopa.pu.pagopapayments.config.json.JsonConfig;
import it.gov.pagopa.pu.pagopapayments.connector.pagopa.taxonomy.dto.PaTaxonomyDTO;
import it.gov.pagopa.pu.pagopapayments.exception.common.InvalidValueException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@ExtendWith(MockitoExtension.class)
class PagoPaTaxonomyApiClientTest {

  private final RestClient.Builder restClientBuilder = Mockito.spy(RestClient.builder());
  private final MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).ignoreExpectOrder(true).build();

  private PagoPaTaxonomyApiClient pagoPaTaxonomyApiClient;

  private final String baseUrl = "http://example.com";

  @BeforeEach
  void setUp() {
    pagoPaTaxonomyApiClient = new PagoPaTaxonomyApiClient(baseUrl, true, restClientBuilder, new JsonConfig().objectMapperJackson3());
  }

  @Test
  void getTaxonomiesThrowsApplicationExceptionOnJsonProcessingException() {
    // Given
    server.expect(ExpectedCount.once(), requestTo(baseUrl))
      .andRespond(withSuccess("invalid json", org.springframework.http.MediaType.APPLICATION_JSON));

    // When & Then
    assertThrows(InvalidValueException.class, () -> pagoPaTaxonomyApiClient.getTaxonomies());
    server.verify();
    Mockito.verify(restClientBuilder).requestInterceptors(any());
  }

  @Test
  void getTaxonomiesReturnsListOfTaxonomies() {
    // Given
    String json = "[{\"CODICE TIPO ENTE CREDITORE\":\"03\"}]";
    PaTaxonomyDTO paTaxonomyDTO = PaTaxonomyDTO.builder().codiceTipoEnte("03").build();
    List<PaTaxonomyDTO> expectedResponse = List.of(paTaxonomyDTO);

    server.expect(ExpectedCount.once(), requestTo(baseUrl))
      .andRespond(withSuccess(json, org.springframework.http.MediaType.APPLICATION_JSON));

    // When & Then
    List<PaTaxonomyDTO> result = pagoPaTaxonomyApiClient.getTaxonomies();
    assertEquals(expectedResponse, result);
    server.verify();
    Mockito.verify(restClientBuilder).requestInterceptors(any());
  }

}
