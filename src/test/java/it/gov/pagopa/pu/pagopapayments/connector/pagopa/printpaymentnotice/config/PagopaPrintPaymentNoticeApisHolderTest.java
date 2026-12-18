package it.gov.pagopa.pu.pagopapayments.connector.pagopa.printpaymentnotice.config;

import it.gov.pagopa.nodo.printpaymentnotice.dto.generated.NoticeGenerationRequestItemDTO;
import it.gov.pagopa.pu.pagopapayments.config.json.JsonConfig;
import it.gov.pagopa.pu.pagopapayments.connector.BaseApiHolderTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PagopaPrintPaymentNoticeApisHolderTest extends BaseApiHolderTest {
  @Mock
  private RestTemplateBuilder restTemplateBuilderMock;

  private PagopaPrintPaymentNoticeApisHolder apisHolder;
  private PagopaPrintPaymentNoticeApiClientConfig apiClientConfig;

  @BeforeEach
  void setUp() {
    apiClientConfig = PagopaPrintPaymentNoticeApiClientConfig.builder()
      .baseUrl("http://example.com")
      .maxAttempts(3)
      .printBodyWhenError(true)
      .build();
    apisHolder = new PagopaPrintPaymentNoticeApisHolder(apiClientConfig, restClientBuilder, new JsonConfig().objectMapperJackson3());

    verifyApplicationNameConfiguration(apisHolder.getNoticeGenerationRequestApi("apiKey"));
  }

  @Test
  void testRetryConfiguration() {
    assertRetry(apiClientConfig,
      apiKey -> apisHolder.getNoticeGenerationRequestApi(apiKey)
        .generateNotice(new NoticeGenerationRequestItemDTO(), null, null)
    );
  }

  @Test
  void testClientErrorHandling() {
    assertClientErrorTranscodedWithoutRetry(apiKey -> apisHolder.getNoticeGenerationRequestApi(apiKey)
        .generateNotice(new NoticeGenerationRequestItemDTO(), null, null)
    );
  }

  @Test
  void whenGetNoticeGenerationRequestApiThenAuthenticationShouldBeSetInThreadSafeMode() throws InterruptedException {
    assertAuthenticationShouldBeSetInThreadSafeMode(
      apiKey -> apisHolder.getNoticeGenerationRequestApi(apiKey)
        .generateNotice(new NoticeGenerationRequestItemDTO(), null, null),
      () -> {
      },
      AUTH_TYPE.API_KEY,
      "Ocp-Apim-Subscription-Key"
    );
  }
}
