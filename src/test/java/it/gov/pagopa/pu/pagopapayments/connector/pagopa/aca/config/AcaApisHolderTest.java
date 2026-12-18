package it.gov.pagopa.pu.pagopapayments.connector.pagopa.aca.config;

import it.gov.pagopa.pu.aca.dto.generated.PaymentPositionModel;
import it.gov.pagopa.pu.pagopapayments.config.json.JsonConfig;
import it.gov.pagopa.pu.pagopapayments.connector.BaseApiHolderTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AcaApisHolderTest extends BaseApiHolderTest {

  private AcaApisHolder apisHolder;
  private AcaApiClientConfig apiClientConfig;

  private static final String ORG_FISCAL_CODE = "12345678901";
  private static final String API_KEY_HEADER = "Ocp-Apim-Subscription-Key";

  @BeforeEach
  void setUp() {
    apiClientConfig = AcaApiClientConfig.builder()
      .baseUrl("http://example.com")
      .maxAttempts(3)
      .printBodyWhenError(true)
      .build();
    apisHolder = new AcaApisHolder(apiClientConfig, restClientBuilder, new JsonConfig().objectMapperJackson3());

    verifyApplicationNameConfiguration(apisHolder.getDebtPositionsApi("APIKEY"));
  }

  @Test
  void testRetryConfiguration() {
    assertRetry(apiClientConfig,
      apiKey -> apisHolder.getDebtPositionsApi(apiKey)
        .createPosition(ORG_FISCAL_CODE, new PaymentPositionModel(), null, true)
    );
  }

  @Test
  void testClientErrorHandling() {
    assertClientErrorTranscodedWithoutRetry(apiKey -> apisHolder.getDebtPositionsApi(apiKey)
        .createPosition(ORG_FISCAL_CODE, new PaymentPositionModel(), null, true)
    );
  }

  @Test
  void whenGetOrganizationEntityControllerApiThenAuthenticationShouldBeSetInThreadSafeMode() throws InterruptedException {
    assertAuthenticationShouldBeSetInThreadSafeMode(
      apiKey -> apisHolder.getDebtPositionsApi(apiKey)
        .createPosition(ORG_FISCAL_CODE, new PaymentPositionModel(), null, true),
      () -> {},
      AUTH_TYPE.API_KEY,
      API_KEY_HEADER
    );
  }

}

