package it.gov.pagopa.pu.pagopapayments.service;

import it.gov.pagopa.pu.debtpositions.dto.generated.ActualizeAmountRequestDTO;
import it.gov.pagopa.pu.debtpositions.dto.generated.DebtPositionTypeOrg;
import it.gov.pagopa.pu.debtpositions.dto.generated.InstallmentDTO;
import it.gov.pagopa.pu.debtpositions.dto.generated.TransferDTO;
import it.gov.pagopa.pu.organization.dto.generated.*;
import it.gov.pagopa.pu.pagopapayments.connector.auth.AuthnService;
import it.gov.pagopa.pu.pagopapayments.connector.debtpositions.DebtPositionService;
import it.gov.pagopa.pu.pagopapayments.connector.organization.OrganizationService;
import it.gov.pagopa.pu.pagopapayments.connector.pu_sil.PuSilService;
import it.gov.pagopa.pu.pagopapayments.connector.send_notification.SendNotificationService;
import it.gov.pagopa.pu.pagopapayments.dto.RetrievePaymentDTO;
import it.gov.pagopa.pu.pagopapayments.enums.PagoPaNodeFaults;
import it.gov.pagopa.pu.pagopapayments.exception.NotPayableSilActualizedAmountException;
import it.gov.pagopa.pu.pagopapayments.exception.PagoPaNodeFaultException;
import it.gov.pagopa.pu.pagopapayments.service.synchronouspayments.SynchronousPaymentService;
import it.gov.pagopa.pu.pagopapayments.service.synchronouspayments.SynchronousPaymentStatusVerifierService;
import it.gov.pagopa.pu.pagopapayments.utils.TestUtils;
import it.gov.pagopa.pu.pusil.dto.generated.ActualizationResultDTO;
import it.gov.pagopa.pu.sendnotification.dto.generated.NotificationPriceResponseV23DTO;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.lang3.tuple.Triple;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.internal.matchers.apachecommons.ReflectionEquals;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.jemos.podam.api.PodamFactory;

import java.util.List;

import static it.gov.pagopa.pu.pagopapayments.utils.DebtPositionUtils.ORDINARY_DEBT_POSITION_ORIGINS;

@ExtendWith(MockitoExtension.class)
class SynchronousPaymentServiceTest {

  @Mock
  private DebtPositionService debtPositionServiceMock;
  @Mock
  private AuthnService authnServiceMock;
  @Mock
  private PaForNodeRequestValidatorService paForNodeRequestValidatorServiceMock;
  @Mock
  private SynchronousPaymentStatusVerifierService synchronousPaymentStatusVerifierServiceMock;
  @Mock
  private OrganizationService organizationServiceMock;
  @Mock
  private SendNotificationService sendNotificationServiceMock;
  @Mock
  private PuSilService puSilServiceMock;

  @InjectMocks
  private SynchronousPaymentService synchronousPaymentService;

  private final PodamFactory podamFactory;

  SynchronousPaymentServiceTest() {
    podamFactory = TestUtils.getPodamFactory();
  }

  private static final String VALID_ACCEESS_TOKEN = "VALID_ACCESS_TOKEN";

  //region retrievePayment

  @Test
  void givenValidInstallmentWhenRetrievePaymentThenOk() {
    // Given
    Organization organization = podamFactory.manufacturePojo(Organization.class);
    Broker broker = podamFactory.manufacturePojo(Broker.class);
    broker.setFlagDelegate(false);
    InstallmentDTO installmentDTO = podamFactory.manufacturePojo(InstallmentDTO.class);
    List<InstallmentDTO> installmentDTOList = List.of(installmentDTO);
    RetrievePaymentDTO retrievePaymentDTO = podamFactory.manufacturePojo(RetrievePaymentDTO.class);
    retrievePaymentDTO.setIdPA(retrievePaymentDTO.getFiscalCode());

    Mockito.when(authnServiceMock.getAccessToken()).thenReturn(VALID_ACCEESS_TOKEN);
    Mockito.when(paForNodeRequestValidatorServiceMock.paForNodeRequestValidate(retrievePaymentDTO, VALID_ACCEESS_TOKEN))
      .thenReturn(Pair.of(broker, organization));
    Mockito.when(organizationServiceMock.getOrganizationApiKey(organization.getOrganizationId(), OrganizationApiKeyType.SEND, null, VALID_ACCEESS_TOKEN))
      .thenReturn(null);
    Mockito.when(debtPositionServiceMock.getInstallmentsByOrganizationIdAndNav(
        organization.getOrganizationId(),
        retrievePaymentDTO.getNoticeNumber(),
        ORDINARY_DEBT_POSITION_ORIGINS,
        VALID_ACCEESS_TOKEN))
      .thenReturn(installmentDTOList);
    Mockito.when(synchronousPaymentStatusVerifierServiceMock.verifyPaymentStatus(
        organization, installmentDTOList, retrievePaymentDTO.getNoticeNumber(), retrievePaymentDTO.getPostalTransfer()))
      .thenReturn(installmentDTO);

    Triple<InstallmentDTO, Organization, Broker> expectedResponse = Triple.of(installmentDTO, organization, broker);

    // When
    Triple<InstallmentDTO, Organization, Broker> response = synchronousPaymentService.retrievePayment(retrievePaymentDTO);

    // Then
    Assertions.assertTrue(new ReflectionEquals(expectedResponse).matches(response));

    Mockito.verify(authnServiceMock, Mockito.times(1)).getAccessToken();
    Mockito.verify(paForNodeRequestValidatorServiceMock, Mockito.times(1))
      .paForNodeRequestValidate(retrievePaymentDTO, VALID_ACCEESS_TOKEN);
    Mockito.verify(debtPositionServiceMock, Mockito.times(1))
      .getInstallmentsByOrganizationIdAndNav(organization.getOrganizationId(), retrievePaymentDTO.getNoticeNumber(), ORDINARY_DEBT_POSITION_ORIGINS, VALID_ACCEESS_TOKEN);
    Mockito.verify(synchronousPaymentStatusVerifierServiceMock, Mockito.times(1))
      .verifyPaymentStatus(organization, installmentDTOList, retrievePaymentDTO.getNoticeNumber(), retrievePaymentDTO.getPostalTransfer());
  }

  @Test
  void givenNotificationFeeGreaterThanZeroWhenRetrievePaymentThenUpdateInstallmentNotificationFeeIsCalled() {
    // Given
    Organization organization = podamFactory.manufacturePojo(Organization.class);
    Broker broker = podamFactory.manufacturePojo(Broker.class);
    broker.setFlagDelegate(false);
    InstallmentDTO installmentDTO = podamFactory.manufacturePojo(InstallmentDTO.class);
    RetrievePaymentDTO retrievePaymentDTO = podamFactory.manufacturePojo(RetrievePaymentDTO.class);
    retrievePaymentDTO.setIdPA(retrievePaymentDTO.getFiscalCode());
    int notificationFeeCents = 100;
    NotificationPriceResponseV23DTO notificationPriceResponse = new NotificationPriceResponseV23DTO();
    notificationPriceResponse.setTotalPrice(notificationFeeCents);
    OrganizationApiKeys organizationApiKeys = new OrganizationApiKeys();
    organizationApiKeys.setApiKey("apiKey");
    organizationApiKeys.setKeyType(KeyTypeEnum.SEND);
    organizationApiKeys.serviceEnabled(true);

    ActualizeAmountRequestDTO request = ActualizeAmountRequestDTO.builder()
      .organizationId(organization.getOrganizationId())
      .nav(retrievePaymentDTO.getNoticeNumber())
      .newFeeCents((long) notificationFeeCents)
      .actualizedFromPuSil(false)
      .build();

    Mockito.when(authnServiceMock.getAccessToken()).thenReturn(VALID_ACCEESS_TOKEN);
    Mockito.when(paForNodeRequestValidatorServiceMock.paForNodeRequestValidate(retrievePaymentDTO, VALID_ACCEESS_TOKEN))
      .thenReturn(Pair.of(broker, organization));
    Mockito.when(organizationServiceMock.getOrganizationApiKey(organization.getOrganizationId(), OrganizationApiKeyType.SEND, null, VALID_ACCEESS_TOKEN))
      .thenReturn(organizationApiKeys);
    Mockito.when(sendNotificationServiceMock.retrieveNotificationPrice(
        organization.getOrganizationId(),
        retrievePaymentDTO.getNoticeNumber(),
        VALID_ACCEESS_TOKEN))
      .thenReturn(notificationPriceResponse);
    Mockito.when(debtPositionServiceMock.updateInstallmentNotificationFee(request, VALID_ACCEESS_TOKEN))
      .thenReturn(installmentDTO);

    // When
    Triple<InstallmentDTO, Organization, Broker> response = synchronousPaymentService.retrievePayment(retrievePaymentDTO);

    // Then
    Assertions.assertNotNull(response);

    Mockito.verify(authnServiceMock, Mockito.times(1)).getAccessToken();
    Mockito.verify(paForNodeRequestValidatorServiceMock, Mockito.times(1))
      .paForNodeRequestValidate(retrievePaymentDTO, VALID_ACCEESS_TOKEN);
    Mockito.verify(sendNotificationServiceMock, Mockito.times(1))
      .retrieveNotificationPrice(organization.getOrganizationId(), retrievePaymentDTO.getNoticeNumber(), VALID_ACCEESS_TOKEN);
    Mockito.verify(debtPositionServiceMock, Mockito.times(1))
      .updateInstallmentNotificationFee(request, VALID_ACCEESS_TOKEN);
    Mockito.verify(debtPositionServiceMock, Mockito.never())
      .getInstallmentsByOrganizationIdAndNav(Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any());
  }

  @Test
  void givenInvalidInstallmentWhenRetrievePaymentThenFault() {
    // Given
    RetrievePaymentDTO retrievePaymentDTO = podamFactory.manufacturePojo(RetrievePaymentDTO.class);
    retrievePaymentDTO.setIdPA(retrievePaymentDTO.getFiscalCode()+"XXX");
    Mockito.when(authnServiceMock.getAccessToken()).thenReturn(VALID_ACCEESS_TOKEN);
    // When
    PagoPaNodeFaultException exception = Assertions.assertThrows(PagoPaNodeFaultException.class,()->synchronousPaymentService.retrievePayment(retrievePaymentDTO));

    // Then
    Assertions.assertEquals(PagoPaNodeFaults.PAA_ID_DOMINIO_ERRATO, exception.getErrorCode());
    Assertions.assertEquals(retrievePaymentDTO.getFiscalCode(), exception.getErrorEmitter());
    Mockito.verify(authnServiceMock, Mockito.times(1)).getAccessToken();
    Mockito.verifyNoInteractions(paForNodeRequestValidatorServiceMock, debtPositionServiceMock, synchronousPaymentStatusVerifierServiceMock);
  }

  @Test
  void givenBrokerDelegateAndEmptyTransfersWhenRetrievePaymentThenSystemError() {
    // Given
    Organization organization = podamFactory.manufacturePojo(Organization.class);
    Broker broker = podamFactory.manufacturePojo(Broker.class);
    broker.setFlagDelegate(true);

    InstallmentDTO installmentDTO = podamFactory.manufacturePojo(InstallmentDTO.class);
    installmentDTO.setTransfers(List.of());

    List<InstallmentDTO> installmentDTOList = List.of(installmentDTO);

    RetrievePaymentDTO retrievePaymentDTO = podamFactory.manufacturePojo(RetrievePaymentDTO.class);
    retrievePaymentDTO.setIdPA(retrievePaymentDTO.getFiscalCode());

    Mockito.when(authnServiceMock.getAccessToken()).thenReturn(VALID_ACCEESS_TOKEN);
    Mockito.when(paForNodeRequestValidatorServiceMock.paForNodeRequestValidate(retrievePaymentDTO, VALID_ACCEESS_TOKEN))
      .thenReturn(Pair.of(broker, organization));

    Mockito.when(organizationServiceMock.getOrganizationApiKey(organization.getOrganizationId(), OrganizationApiKeyType.SEND, null, VALID_ACCEESS_TOKEN))
      .thenReturn(null);

    Mockito.when(debtPositionServiceMock.getInstallmentsByOrganizationIdAndNav(
        organization.getOrganizationId(),
        retrievePaymentDTO.getNoticeNumber(),
        ORDINARY_DEBT_POSITION_ORIGINS,
        VALID_ACCEESS_TOKEN))
      .thenReturn(installmentDTOList);

    Mockito.when(synchronousPaymentStatusVerifierServiceMock.verifyPaymentStatus(
        organization, installmentDTOList, retrievePaymentDTO.getNoticeNumber(), retrievePaymentDTO.getPostalTransfer()))
      .thenReturn(installmentDTO);

    // When
    PagoPaNodeFaultException exception = Assertions.assertThrows(
      PagoPaNodeFaultException.class,
      () -> synchronousPaymentService.retrievePayment(retrievePaymentDTO)
    );

    // Then
    Assertions.assertEquals(PagoPaNodeFaults.PAA_SYSTEM_ERROR, exception.getErrorCode());
    Assertions.assertEquals(retrievePaymentDTO.getIdPA(), exception.getErrorEmitter());
  }

  @Test
  void givenBrokerDelegateAndNoOwnerTransferWhenRetrievePaymentThenSystemError() {
    // Given
    Organization organization = podamFactory.manufacturePojo(Organization.class);
    Broker broker = podamFactory.manufacturePojo(Broker.class);
    broker.setFlagDelegate(true);

    TransferDTO notOwner = podamFactory.manufacturePojo(TransferDTO.class);
    notOwner.setFlagOwner(false);

    InstallmentDTO installmentDTO = podamFactory.manufacturePojo(InstallmentDTO.class);
    installmentDTO.setTransfers(List.of(notOwner));

    List<InstallmentDTO> installmentDTOList = List.of(installmentDTO);

    RetrievePaymentDTO retrievePaymentDTO = podamFactory.manufacturePojo(RetrievePaymentDTO.class);
    retrievePaymentDTO.setIdPA(retrievePaymentDTO.getFiscalCode());

    Mockito.when(authnServiceMock.getAccessToken()).thenReturn(VALID_ACCEESS_TOKEN);
    Mockito.when(paForNodeRequestValidatorServiceMock.paForNodeRequestValidate(retrievePaymentDTO, VALID_ACCEESS_TOKEN))
      .thenReturn(Pair.of(broker, organization));

    Mockito.when(organizationServiceMock.getOrganizationApiKey(organization.getOrganizationId(), OrganizationApiKeyType.SEND, null, VALID_ACCEESS_TOKEN))
      .thenReturn(null);

    Mockito.when(debtPositionServiceMock.getInstallmentsByOrganizationIdAndNav(
        organization.getOrganizationId(),
        retrievePaymentDTO.getNoticeNumber(),
        ORDINARY_DEBT_POSITION_ORIGINS,
        VALID_ACCEESS_TOKEN))
      .thenReturn(installmentDTOList);

    Mockito.when(synchronousPaymentStatusVerifierServiceMock.verifyPaymentStatus(
        organization, installmentDTOList, retrievePaymentDTO.getNoticeNumber(), retrievePaymentDTO.getPostalTransfer()))
      .thenReturn(installmentDTO);

    // When
    PagoPaNodeFaultException exception = Assertions.assertThrows(
      PagoPaNodeFaultException.class,
      () -> synchronousPaymentService.retrievePayment(retrievePaymentDTO)
    );

    // Then
    Assertions.assertEquals(PagoPaNodeFaults.PAA_SYSTEM_ERROR, exception.getErrorCode());
    Assertions.assertEquals(retrievePaymentDTO.getIdPA(), exception.getErrorEmitter());
  }

  @Test
  void givenBrokerDelegateAndOwnerTransferWithDifferentOrgFiscalCodeWhenRetrievePaymentThenIdDominioErrato() {
    // Given
    Organization organization = podamFactory.manufacturePojo(Organization.class);
    Broker broker = podamFactory.manufacturePojo(Broker.class);
    broker.setFlagDelegate(true);

    RetrievePaymentDTO retrievePaymentDTO = podamFactory.manufacturePojo(RetrievePaymentDTO.class);
    retrievePaymentDTO.setIdPA(retrievePaymentDTO.getFiscalCode());

    TransferDTO owner = podamFactory.manufacturePojo(TransferDTO.class);
    owner.setFlagOwner(true);
    owner.setOrgFiscalCode(retrievePaymentDTO.getIdPA() + "DIFFERENT"); // mismatch

    InstallmentDTO installmentDTO = podamFactory.manufacturePojo(InstallmentDTO.class);
    installmentDTO.setTransfers(List.of(owner));

    List<InstallmentDTO> installmentDTOList = List.of(installmentDTO);

    Mockito.when(authnServiceMock.getAccessToken()).thenReturn(VALID_ACCEESS_TOKEN);
    Mockito.when(paForNodeRequestValidatorServiceMock.paForNodeRequestValidate(retrievePaymentDTO, VALID_ACCEESS_TOKEN))
      .thenReturn(Pair.of(broker, organization));

    Mockito.when(organizationServiceMock.getOrganizationApiKey(organization.getOrganizationId(), OrganizationApiKeyType.SEND, null, VALID_ACCEESS_TOKEN))
      .thenReturn(null);

    Mockito.when(debtPositionServiceMock.getInstallmentsByOrganizationIdAndNav(
        organization.getOrganizationId(),
        retrievePaymentDTO.getNoticeNumber(),
        ORDINARY_DEBT_POSITION_ORIGINS,
        VALID_ACCEESS_TOKEN))
      .thenReturn(installmentDTOList);

    Mockito.when(synchronousPaymentStatusVerifierServiceMock.verifyPaymentStatus(
        organization, installmentDTOList, retrievePaymentDTO.getNoticeNumber(), retrievePaymentDTO.getPostalTransfer()))
      .thenReturn(installmentDTO);

    // When
    PagoPaNodeFaultException exception = Assertions.assertThrows(
      PagoPaNodeFaultException.class,
      () -> synchronousPaymentService.retrievePayment(retrievePaymentDTO)
    );

    // Then
    Assertions.assertEquals(PagoPaNodeFaults.PAA_ID_DOMINIO_ERRATO, exception.getErrorCode());
    Assertions.assertEquals(retrievePaymentDTO.getIdPA(), exception.getErrorEmitter());
  }

  @Test
  void givenBrokerDelegateAndOwnerTransferWithMatchingOrgFiscalCodeWhenRetrievePaymentThenOk() {
    // Given
    Organization organization = podamFactory.manufacturePojo(Organization.class);
    Broker broker = podamFactory.manufacturePojo(Broker.class);
    broker.setFlagDelegate(true);

    RetrievePaymentDTO retrievePaymentDTO = podamFactory.manufacturePojo(RetrievePaymentDTO.class);
    retrievePaymentDTO.setIdPA(retrievePaymentDTO.getFiscalCode());

    TransferDTO owner = podamFactory.manufacturePojo(TransferDTO.class);
    owner.setFlagOwner(true);
    owner.setOrgFiscalCode(retrievePaymentDTO.getIdPA());

    InstallmentDTO installmentDTO = podamFactory.manufacturePojo(InstallmentDTO.class);
    installmentDTO.setTransfers(List.of(owner));

    List<InstallmentDTO> installmentDTOList = List.of(installmentDTO);

    Mockito.when(authnServiceMock.getAccessToken()).thenReturn(VALID_ACCEESS_TOKEN);
    Mockito.when(paForNodeRequestValidatorServiceMock.paForNodeRequestValidate(retrievePaymentDTO, VALID_ACCEESS_TOKEN))
      .thenReturn(Pair.of(broker, organization));

    Mockito.when(organizationServiceMock.getOrganizationApiKey(organization.getOrganizationId(), OrganizationApiKeyType.SEND, null, VALID_ACCEESS_TOKEN))
      .thenReturn(null);

    Mockito.when(debtPositionServiceMock.getInstallmentsByOrganizationIdAndNav(
        organization.getOrganizationId(),
        retrievePaymentDTO.getNoticeNumber(),
        ORDINARY_DEBT_POSITION_ORIGINS,
        VALID_ACCEESS_TOKEN))
      .thenReturn(installmentDTOList);

    Mockito.when(synchronousPaymentStatusVerifierServiceMock.verifyPaymentStatus(
        organization, installmentDTOList, retrievePaymentDTO.getNoticeNumber(), retrievePaymentDTO.getPostalTransfer()))
      .thenReturn(installmentDTO);

    // When
    Triple<InstallmentDTO, Organization, Broker> response = synchronousPaymentService.retrievePayment(retrievePaymentDTO);

    // Then
    Assertions.assertNotNull(response);
    Assertions.assertEquals(installmentDTO, response.getLeft());
    Assertions.assertEquals(organization, response.getMiddle());
    Assertions.assertEquals(broker, response.getRight());
  }

  //endregion

  //region retrieveNotificationFee
  @Test
  void givenApiKeyIsPresentWhenRetrieveNotificationFeeThenReturnNotificationPrice() {
    Organization organization = podamFactory.manufacturePojo(Organization.class);
    String nav = "NAV";
    OrganizationApiKeys organizationApiKeys = new OrganizationApiKeys();
    organizationApiKeys.setApiKey("apiKey");
    organizationApiKeys.setKeyType(KeyTypeEnum.SEND);
    organizationApiKeys.serviceEnabled(true);
    Long orgId = organization.getOrganizationId();

    ActualizeAmountRequestDTO expectedRequest = ActualizeAmountRequestDTO.builder()
      .nav(nav)
      .organizationId(orgId)
      .newFeeCents(100L)
      .actualizedFromPuSil(false)
      .build();

    NotificationPriceResponseV23DTO mockResponse = Mockito.mock(NotificationPriceResponseV23DTO.class);

    Mockito.when(organizationServiceMock.getOrganizationApiKey(orgId, OrganizationApiKeyType.SEND, null, VALID_ACCEESS_TOKEN)).thenReturn(organizationApiKeys);
    Mockito.when(sendNotificationServiceMock.retrieveNotificationPrice(orgId, nav, VALID_ACCEESS_TOKEN)).thenReturn(mockResponse);
    Mockito.when(mockResponse.getTotalPrice()).thenReturn(Math.toIntExact(expectedRequest.getNewFeeCents()));


    ActualizeAmountRequestDTO result = synchronousPaymentService.retrieveNotificationFeeCents(organization, nav, VALID_ACCEESS_TOKEN);

    Assertions.assertEquals(expectedRequest, result);
  }

  @Test
  void givenApiKeyAbsentWhenRetrieveNotificationFeeThenReturnNotificationPrice() {
    Organization organization = podamFactory.manufacturePojo(Organization.class);
    String nav = "NAV";
    Long orgId = organization.getOrganizationId();

    ActualizeAmountRequestDTO expectedResult = ActualizeAmountRequestDTO.builder()
      .nav(nav)
      .organizationId(orgId)
      .newFeeCents(0L)
      .actualizedFromPuSil(false)
      .build();

    Mockito.when(organizationServiceMock.getOrganizationApiKey(orgId, OrganizationApiKeyType.SEND, null, VALID_ACCEESS_TOKEN)).thenReturn(null);

    ActualizeAmountRequestDTO result = synchronousPaymentService.retrieveNotificationFeeCents(organization, nav, VALID_ACCEESS_TOKEN);

    Assertions.assertEquals(expectedResult, result);
  }

  @Test
  void givenApiKeyIsPresentWhenRetrieveNotificationPriceThrowsExceptionThenReturnZero() {
    Organization organization = podamFactory.manufacturePojo(Organization.class);
    String nav = "NAV";
    OrganizationApiKeys organizationApiKeys = new OrganizationApiKeys();
    organizationApiKeys.setApiKey("apiKey");
    organizationApiKeys.setKeyType(KeyTypeEnum.SEND);
    organizationApiKeys.serviceEnabled(true);
    Long orgId = organization.getOrganizationId();

    ActualizeAmountRequestDTO expectedResult= ActualizeAmountRequestDTO.builder()
      .nav(nav)
      .organizationId(orgId)
      .newFeeCents(0L)
      .actualizedFromPuSil(false)
      .build();

    Mockito.when(organizationServiceMock.getOrganizationApiKey(orgId, OrganizationApiKeyType.SEND, null, VALID_ACCEESS_TOKEN)).thenReturn(organizationApiKeys);
    Mockito.when(sendNotificationServiceMock.retrieveNotificationPrice(orgId, nav, VALID_ACCEESS_TOKEN))
      .thenThrow(new RuntimeException("Not Found"));

    ActualizeAmountRequestDTO result = synchronousPaymentService.retrieveNotificationFeeCents(organization, nav, VALID_ACCEESS_TOKEN);

    Assertions.assertEquals(expectedResult, result);
  }

    //pu-sil region
    @Test
    void givenFlagAmountActualizationTrueAndFeeGreaterThanZeroWhenRetrieveNotificationFeeThenReturnSilFee() {
      Organization organization = podamFactory.manufacturePojo(Organization.class);
      String nav = "NAV";
      Long orgId = organization.getOrganizationId();

      ActualizationResultDTO amountUpdates = podamFactory.manufacturePojo(ActualizationResultDTO.class);
      amountUpdates.setNotificationFeeCents(150L);

      ActualizeAmountRequestDTO expectedResult = ActualizeAmountRequestDTO.builder()
        .nav(nav)
        .organizationId(orgId)
        .newFeeCents(150L)
        .actualizedFromPuSil(true)
        .balance(amountUpdates.getBalance())
        .notificationDate(amountUpdates.getDisplayDate())
        .iun(amountUpdates.getIun())
        .build();

      DebtPositionTypeOrg debtPositionTypeOrg = podamFactory.manufacturePojo(DebtPositionTypeOrg.class);
      debtPositionTypeOrg.setFlagAmountActualization(true);
      debtPositionTypeOrg.setAmountActualizationOrgSilServiceId(999L);
      String orgAccessToken = "ORGACCESSTOKEN";

      Mockito.when(authnServiceMock.getAccessToken(organization.getIpaCode()))
        .thenReturn(orgAccessToken);

      Mockito.when(debtPositionServiceMock.findDebtPositionTypeOrgByOrgIdAndNavAndOrigins(orgId, nav, ORDINARY_DEBT_POSITION_ORIGINS, VALID_ACCEESS_TOKEN))
        .thenReturn(debtPositionTypeOrg);
      Mockito.when(puSilServiceMock.actualize(999L, nav, orgAccessToken))
        .thenReturn(amountUpdates);

      ActualizeAmountRequestDTO result = synchronousPaymentService.retrieveNotificationFeeCents(organization, nav, VALID_ACCEESS_TOKEN);

      Assertions.assertEquals(expectedResult, result);
    }

  @Test
  void givenFlagAmountActualizationTrueAndFeeIsZeroWhenRetrieveNotificationFeeThenReturnZero() {
    Organization organization = podamFactory.manufacturePojo(Organization.class);
    String nav = "NAV";
    Long orgId = organization.getOrganizationId();

    ActualizeAmountRequestDTO expectedResult = ActualizeAmountRequestDTO.builder()
      .nav(nav)
      .organizationId(orgId)
      .newFeeCents(0L)
      .actualizedFromPuSil(true)
      .build();

    DebtPositionTypeOrg debtPositionTypeOrg = podamFactory.manufacturePojo(DebtPositionTypeOrg.class);
    debtPositionTypeOrg.setFlagAmountActualization(true);
    debtPositionTypeOrg.setAmountActualizationOrgSilServiceId(999L);

    ActualizationResultDTO amountUpdates = podamFactory.manufacturePojo(ActualizationResultDTO.class);
    amountUpdates.setNotificationFeeCents(0L);

    Mockito.when(debtPositionServiceMock.findDebtPositionTypeOrgByOrgIdAndNavAndOrigins(orgId, nav, ORDINARY_DEBT_POSITION_ORIGINS, VALID_ACCEESS_TOKEN))
      .thenReturn(debtPositionTypeOrg);
    Mockito.when(puSilServiceMock.actualize(999L, nav, VALID_ACCEESS_TOKEN))
      .thenReturn(amountUpdates);

    ActualizeAmountRequestDTO result = synchronousPaymentService.retrieveNotificationFeeCents(organization, nav, VALID_ACCEESS_TOKEN);

    Assertions.assertEquals(expectedResult, result);
  }

  @Test
  void givenFlagAmountActualizationTrueAndFeeIsNullWhenRetrieveNotificationFeeThenReturnZero() {
    Organization organization = podamFactory.manufacturePojo(Organization.class);
    String nav = "NAV";
    Long orgId = organization.getOrganizationId();

    ActualizeAmountRequestDTO expectedResult = ActualizeAmountRequestDTO.builder()
      .nav(nav)
      .organizationId(orgId)
      .newFeeCents(0L)
      .actualizedFromPuSil(true)
      .build();

    DebtPositionTypeOrg debtPositionTypeOrg = podamFactory.manufacturePojo(DebtPositionTypeOrg.class);
    debtPositionTypeOrg.setFlagAmountActualization(true);
    debtPositionTypeOrg.setAmountActualizationOrgSilServiceId(999L);

    ActualizationResultDTO amountUpdates = podamFactory.manufacturePojo(ActualizationResultDTO.class);
    amountUpdates.setNotificationFeeCents(null);

    Mockito.when(debtPositionServiceMock.findDebtPositionTypeOrgByOrgIdAndNavAndOrigins(
        orgId, nav, ORDINARY_DEBT_POSITION_ORIGINS, VALID_ACCEESS_TOKEN))
      .thenReturn(debtPositionTypeOrg);
    Mockito.when(puSilServiceMock.actualize(999L, nav, VALID_ACCEESS_TOKEN))
      .thenReturn(amountUpdates);

    ActualizeAmountRequestDTO result = synchronousPaymentService.retrieveNotificationFeeCents(organization, nav, VALID_ACCEESS_TOKEN);

    Assertions.assertEquals(expectedResult, result);
  }

  @Test
  void givenFlagAmountActualizationTrueAndServiceIdIsNullWhenRetrieveNotificationFeeThenReturnZero() {
    Organization organization = podamFactory.manufacturePojo(Organization.class);
    String nav = "NAV";
    Long orgId = organization.getOrganizationId();

    ActualizeAmountRequestDTO expectedResult = ActualizeAmountRequestDTO.builder()
      .nav(nav)
      .organizationId(orgId)
      .newFeeCents(0L)
      .actualizedFromPuSil(true)
      .build();

    DebtPositionTypeOrg debtPositionTypeOrg = podamFactory.manufacturePojo(DebtPositionTypeOrg.class);
    debtPositionTypeOrg.setFlagAmountActualization(true);
    debtPositionTypeOrg.setAmountActualizationOrgSilServiceId(null);

    Mockito.when(debtPositionServiceMock.findDebtPositionTypeOrgByOrgIdAndNavAndOrigins(
        orgId, nav, ORDINARY_DEBT_POSITION_ORIGINS, VALID_ACCEESS_TOKEN))
      .thenReturn(debtPositionTypeOrg);

    ActualizeAmountRequestDTO result = synchronousPaymentService.retrieveNotificationFeeCents(organization, nav, VALID_ACCEESS_TOKEN);

    Assertions.assertEquals(expectedResult, result);
  }

  @Test
  void givenFlagAmountActualizationTrueAndExceptionInTryBlockWhenRetrieveNotificationFeeThenReturnZero() {
    Organization organization = podamFactory.manufacturePojo(Organization.class);
    String nav = "NAV";
    Long orgId = organization.getOrganizationId();

    ActualizeAmountRequestDTO expectedResult = ActualizeAmountRequestDTO.builder()
      .nav(nav)
      .organizationId(orgId)
      .newFeeCents(0L)
      .actualizedFromPuSil(true)
      .build();

    DebtPositionTypeOrg debtPositionTypeOrg = podamFactory.manufacturePojo(DebtPositionTypeOrg.class);
    debtPositionTypeOrg.setFlagAmountActualization(true);
    debtPositionTypeOrg.setAmountActualizationOrgSilServiceId(999L);

    Mockito.when(debtPositionServiceMock.findDebtPositionTypeOrgByOrgIdAndNavAndOrigins(
        orgId, nav, ORDINARY_DEBT_POSITION_ORIGINS, VALID_ACCEESS_TOKEN))
      .thenReturn(debtPositionTypeOrg);
    Mockito.when(puSilServiceMock.actualize(999L, nav, VALID_ACCEESS_TOKEN))
      .thenThrow(new RuntimeException("Exception"));

    ActualizeAmountRequestDTO result = synchronousPaymentService.retrieveNotificationFeeCents(organization, nav, VALID_ACCEESS_TOKEN);

    Assertions.assertEquals(expectedResult, result);
  }

  @Test
  void givenFlagAmountActualizationTrueAndThrowsNotPayableSilActualizedAmountExceptionWhenRetrieveNotificationFeeThenThrowPagoPaNodeFaultException() {
    Organization organization = podamFactory.manufacturePojo(Organization.class);
    String nav = "NAV";
    DebtPositionTypeOrg debtPositionTypeOrg = podamFactory.manufacturePojo(DebtPositionTypeOrg.class);
    debtPositionTypeOrg.setFlagAmountActualization(true);
    debtPositionTypeOrg.setAmountActualizationOrgSilServiceId(999L);
    String orgAccessToken = "ORGACCESSTOKEN";

    Mockito.when(authnServiceMock.getAccessToken(organization.getIpaCode()))
        .thenReturn(orgAccessToken);
    Mockito.when(debtPositionServiceMock.findDebtPositionTypeOrgByOrgIdAndNavAndOrigins(
        organization.getOrganizationId(), nav, ORDINARY_DEBT_POSITION_ORIGINS, VALID_ACCEESS_TOKEN))
      .thenReturn(debtPositionTypeOrg);
    Mockito.when(puSilServiceMock.actualize(999L, nav, orgAccessToken))
      .thenThrow(new NotPayableSilActualizedAmountException("Not payable"));

    Assertions.assertThrows(PagoPaNodeFaultException.class, () ->
      synchronousPaymentService.retrieveNotificationFeeCents(organization, nav, VALID_ACCEESS_TOKEN));
  }
    //end pu-sil region
  //end region
}
