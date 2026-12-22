package it.gov.pagopa.pu.pagopapayments.service;

import it.gov.pagopa.pagopa_api.pa.pafornode.PaVerifyPaymentNoticeReq;
import it.gov.pagopa.pagopa_api.pa.pafornode.PaVerifyPaymentNoticeRes;
import it.gov.pagopa.pu.pagopapayments.exception.common.InvalidValueException;
import it.gov.pagopa.pu.pagopapayments.utils.ErrorCodeConstants;
import it.gov.pagopa.pu.pagopapayments.utils.TestUtils;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import uk.co.jemos.podam.api.PodamFactory;

import java.nio.charset.StandardCharsets;

import static org.mockito.Mockito.mockStatic;

@SpringBootTest(
  classes = {
    JAXBTransformService.class},
  webEnvironment = SpringBootTest.WebEnvironment.NONE)
class JaxbTransformServiceTest {

  @Autowired
  private JAXBTransformService jaxbTransformService;

  private final PodamFactory podamFactory;

  JaxbTransformServiceTest() {
    this.podamFactory = TestUtils.getPodamFactory();
  }

  private static final String EXPECTED_RESPONSE_TEMPLATE =
    "<%s%s>"+
      "<idPA>%s</idPA><idBrokerPA>%s</idBrokerPA><idStation>%s</idStation>"+
      "<qrCode><fiscalCode>%s</fiscalCode><noticeNumber>%s</noticeNumber></qrCode>"+
      "</%s>";
  private static final String EXPECTED_NAMESPACE = " xmlns:ns2=\"http://pagopa-api.pagopa.gov.it/pa/paForNode.xsd\"";

  //region Marshalling

  @Test
  void givenValidObjectWhenMarshallingThenOk() {
    // given
    PaVerifyPaymentNoticeReq request = podamFactory.manufacturePojo(PaVerifyPaymentNoticeReq.class);
    String rootElement = "ns2:paVerifyPaymentNoticeReq";
    String expectedResponse = EXPECTED_RESPONSE_TEMPLATE.formatted(rootElement, EXPECTED_NAMESPACE,
      request.getIdPA(), request.getIdBrokerPA(), request.getIdStation(), request.getQrCode().getFiscalCode(), request.getQrCode().getNoticeNumber(),
      rootElement);

    // when
    String response = jaxbTransformService.marshalling(request, PaVerifyPaymentNoticeReq.class);

    // then
    Assertions.assertEquals(expectedResponse, response);
  }

  @Test
  void givenValidObjectWhenMarshallingAsBytesThenOk() {
    // given
    PaVerifyPaymentNoticeReq request = podamFactory.manufacturePojo(PaVerifyPaymentNoticeReq.class);
    String rootElement = "ns2:paVerifyPaymentNoticeReq";
    byte[] expectedResponse = EXPECTED_RESPONSE_TEMPLATE.formatted(rootElement, EXPECTED_NAMESPACE,
      request.getIdPA(), request.getIdBrokerPA(), request.getIdStation(), request.getQrCode().getFiscalCode(), request.getQrCode().getNoticeNumber(),
      rootElement).getBytes(StandardCharsets.UTF_8);

    // when
    byte[] response = jaxbTransformService.marshallingAsBytes(request, PaVerifyPaymentNoticeReq.class);

    // then
    Assertions.assertArrayEquals(expectedResponse, response);
  }

  @Test
  void givenValidObjectAsBytesWithJaxbElementNameWhenMarshallingThenOk() {
    // given
    PaVerifyPaymentNoticeReq request = podamFactory.manufacturePojo(PaVerifyPaymentNoticeReq.class);
    String rootElement = "XXX";
    byte[] expectedResponse = EXPECTED_RESPONSE_TEMPLATE.formatted(rootElement, EXPECTED_NAMESPACE,
      request.getIdPA(), request.getIdBrokerPA(), request.getIdStation(), request.getQrCode().getFiscalCode(), request.getQrCode().getNoticeNumber(),
      rootElement).getBytes(StandardCharsets.UTF_8);

    // when
    byte[] response = jaxbTransformService.marshallingAsBytes(request, PaVerifyPaymentNoticeReq.class,rootElement);

    // then
    Assertions.assertEquals(new String(expectedResponse, StandardCharsets.UTF_8), new String(response, StandardCharsets.UTF_8));
    Assertions.assertArrayEquals(expectedResponse, response);
  }

  @Test
  void givenNullObjectWhenMarshallingThenOk() {
    // given

    // when
    String response = jaxbTransformService.marshalling(null, PaVerifyPaymentNoticeReq.class);

    // then
    Assertions.assertNull(response);
  }

  @Test
  void givenValidObjectWhenMarshallingNoNamespaceThenOk() {
    // given
    PaVerifyPaymentNoticeReq request = podamFactory.manufacturePojo(PaVerifyPaymentNoticeReq.class);
    String rootElement = "ns2:paVerifyPaymentNoticeReq";
    String expectedResponse = EXPECTED_RESPONSE_TEMPLATE.formatted(rootElement, "",
      request.getIdPA(), request.getIdBrokerPA(), request.getIdStation(), request.getQrCode().getFiscalCode(), request.getQrCode().getNoticeNumber(),
      rootElement);

    // when
    String response = jaxbTransformService.marshallingNoNamespace(request, PaVerifyPaymentNoticeReq.class);

    // then
    Assertions.assertEquals(expectedResponse, response);
  }

  @Test
  void givenJAXBExceptionWhenMarshallingThenThrowInvalidValueException() {
    PaVerifyPaymentNoticeReq request = podamFactory.manufacturePojo(PaVerifyPaymentNoticeReq.class);

    try (MockedStatic<JAXBContext> jaxbContextMockedStatic = mockStatic(JAXBContext.class)) {
      jaxbContextMockedStatic.when(() -> JAXBContext.newInstance(PaVerifyPaymentNoticeReq.class))
        .thenThrow(new JAXBException("JAXBException"));

      InvalidValueException resultException = Assertions.assertThrows(
        InvalidValueException.class,
        () -> jaxbTransformService.marshalling(request, PaVerifyPaymentNoticeReq.class)
      );

      Assertions.assertEquals(ErrorCodeConstants.ERROR_CODE_XML_MARSHALLING_ERROR, resultException.getCode());
    }
  }

  //endregion

  //region Unmarshalling

  @Test
  void givenValidXmlWhenUnmarshallingThenOk() {
    // given
    PaVerifyPaymentNoticeReq expectedResponse = podamFactory.manufacturePojo(PaVerifyPaymentNoticeReq.class);
    String rootElement = "ns2:paVerifyPaymentNoticeReq";
    byte[] request = EXPECTED_RESPONSE_TEMPLATE.formatted(rootElement, EXPECTED_NAMESPACE,
      expectedResponse.getIdPA(), expectedResponse.getIdBrokerPA(), expectedResponse.getIdStation(),
      expectedResponse.getQrCode().getFiscalCode(), expectedResponse.getQrCode().getNoticeNumber(),
      rootElement).getBytes(StandardCharsets.UTF_8);

    // when
    PaVerifyPaymentNoticeReq response = jaxbTransformService.unmarshalling(request, PaVerifyPaymentNoticeReq.class);

    // then
    Assertions.assertTrue(EqualsBuilder.reflectionEquals(expectedResponse, response, true, null, true));
  }

  @Test
  void givenValidXmlWithXsdSchemaWhenUnmarshallingThenOk() {
    PaVerifyPaymentNoticeReq expectedResponse = podamFactory.manufacturePojo(PaVerifyPaymentNoticeReq.class);
    expectedResponse.getQrCode().setFiscalCode("01234567890");
    expectedResponse.getQrCode().setNoticeNumber("123456789012345678");
    String rootElement = "ns2:paVerifyPaymentNoticeReq";
    byte[] request = EXPECTED_RESPONSE_TEMPLATE.formatted(rootElement, EXPECTED_NAMESPACE,
      expectedResponse.getIdPA(), expectedResponse.getIdBrokerPA(), expectedResponse.getIdStation(),
      expectedResponse.getQrCode().getFiscalCode(), expectedResponse.getQrCode().getNoticeNumber(),
      rootElement).getBytes(StandardCharsets.UTF_8);

    // when
    PaVerifyPaymentNoticeReq response = jaxbTransformService.unmarshalling(request, PaVerifyPaymentNoticeReq.class, "/soap/wsdl/xsd/paForNode.xsd");

    // then
    Assertions.assertTrue(EqualsBuilder.reflectionEquals(expectedResponse, response, true, null, true));
  }

  @Test
  void givenValidXmlWithInvalidXmlCharWhenUnmarshallingThenOk() {
    // given
    PaVerifyPaymentNoticeReq expectedResponse = podamFactory.manufacturePojo(PaVerifyPaymentNoticeReq.class);
    String rootElement = "ns2:paVerifyPaymentNoticeReq";
    byte[] request = EXPECTED_RESPONSE_TEMPLATE.formatted(rootElement, EXPECTED_NAMESPACE,
      "\u0000"+expectedResponse.getIdPA(), expectedResponse.getIdBrokerPA(), expectedResponse.getIdStation(),
      expectedResponse.getQrCode().getFiscalCode(), expectedResponse.getQrCode().getNoticeNumber(),
      rootElement).getBytes(StandardCharsets.UTF_8);

    // when
    PaVerifyPaymentNoticeReq response = jaxbTransformService.unmarshalling(request, PaVerifyPaymentNoticeReq.class);

    // then
    Assertions.assertTrue(EqualsBuilder.reflectionEquals(expectedResponse, response, true, null, true));
  }

  @Test
  void givenUnexpectedRootElementThenApplicationException() {
    PaVerifyPaymentNoticeReq expectedResponse = podamFactory.manufacturePojo(PaVerifyPaymentNoticeReq.class);
    String rootElement = "ns2:paVerifyPaymentNoticeReq";
    byte[] request = EXPECTED_RESPONSE_TEMPLATE.formatted(rootElement, EXPECTED_NAMESPACE,
      "\u0000"+expectedResponse.getIdPA(), expectedResponse.getIdBrokerPA(), expectedResponse.getIdStation(),
      expectedResponse.getQrCode().getFiscalCode(), expectedResponse.getQrCode().getNoticeNumber(),
      rootElement).getBytes(StandardCharsets.UTF_8);

    // when
    InvalidValueException resultException = Assertions.assertThrows(InvalidValueException.class, () -> jaxbTransformService.unmarshalling(request, PaVerifyPaymentNoticeRes.class));

    // then
    Assertions.assertEquals("Unexpected root element name: found paVerifyPaymentNoticeReq instead of paVerifyPaymentNoticeRes", resultException.getMessage());
  }

  @Test
  void givenNullObjectWhenUnmarshallingThenOk() {
    // given

    // when
    PaVerifyPaymentNoticeReq response = jaxbTransformService.unmarshalling(null, PaVerifyPaymentNoticeReq.class);

    // then
    Assertions.assertNull(response);
  }

  @Test
  void givenJAXBExceptionWhenUnmarshallingThenThrowInvalidValueException() {
    byte[] request = "<test>payload</test>".getBytes(StandardCharsets.UTF_8);

    try (MockedStatic<JAXBContext> jaxbContextMockedStatic = mockStatic(JAXBContext.class)) {
      jaxbContextMockedStatic.when(() -> JAXBContext.newInstance(PaVerifyPaymentNoticeReq.class))
        .thenThrow(new JAXBException("JAXBException"));

      InvalidValueException resultException = Assertions.assertThrows(
        InvalidValueException.class,
        () -> jaxbTransformService.unmarshalling(request, PaVerifyPaymentNoticeReq.class)
      );

      Assertions.assertEquals(ErrorCodeConstants.ERROR_CODE_XML_UNMARSHALLING_ERROR, resultException.getCode());
    }
  }

  //endregion

}
