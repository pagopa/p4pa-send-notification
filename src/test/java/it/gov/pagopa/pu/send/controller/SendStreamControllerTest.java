package it.gov.pagopa.pu.send.controller;

import it.gov.pagopa.pu.send.dto.generated.SendStreamDTO;
import it.gov.pagopa.pu.send.service.SendFacadeService;
import it.gov.pagopa.pu.send.utils.SecurityUtilsTest;
import it.gov.pagopa.send.dto.generated.ProgressResponseElementV28DTO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SendStreamControllerTest {

  @Mock
  private SendFacadeService sendFacadeServiceMock;

  @InjectMocks
  private SendStreamController sendStreamController;

  private final String accessToken = "ACCESSTOKEN";

  @BeforeEach
  void init(){
    SecurityUtilsTest.configureSecurityContext(accessToken, "USERID");
  }
  @AfterEach
  void clear(){
    SecurityUtilsTest.clearSecurityContext();
  }

  @Test
  void givenOrganizationIdAndStreamIdWhenGetStreamEventsThenOk(){
    Long organizationId = 1L;
    String streamId = "STREAMID";
    String subUnitCode = "subUnitCode";
    List<ProgressResponseElementV28DTO> expectedResult = List.of();

    when(sendFacadeServiceMock.getStreamEvents(streamId, organizationId, subUnitCode, accessToken))
      .thenReturn(expectedResult);

    ResponseEntity<List<ProgressResponseElementV28DTO>> response = sendStreamController
      .getStreamEvents(organizationId, subUnitCode, streamId);

    Assertions.assertNotNull(response);
    Assertions.assertEquals(HttpStatus.OK, response.getStatusCode());
    Assertions.assertSame(expectedResult, response.getBody());
  }

  @Test
  void givenOrganizationIdWhenGetStreamThenOk(){
    String streamId = "streamId";
    SendStreamDTO expectedResult = new SendStreamDTO();

    when(sendFacadeServiceMock.getStream(streamId, accessToken))
      .thenReturn(expectedResult);

    ResponseEntity<SendStreamDTO> actualResponse = sendStreamController
      .getStream(streamId);

    Assertions.assertNotNull(actualResponse);
    Assertions.assertEquals(HttpStatus.OK, actualResponse.getStatusCode());
    Assertions.assertSame(expectedResult, actualResponse.getBody());
  }

  @Test
  void givenValidInputWhenUpdateStreamLastEventIdThenOk(){
    //GIVEN
    String streamId = "streamId";
    String lastEventId = "lastEventId";

    Mockito.doNothing().when(sendFacadeServiceMock)
      .updateStreamLastEventId(streamId, lastEventId);

    //WHEN
    ResponseEntity<Void> actualResponse = sendStreamController.updateStreamLastEventId(streamId, lastEventId);

    //THEN
    Assertions.assertNotNull(actualResponse);
    Assertions.assertEquals(HttpStatus.OK, actualResponse.getStatusCode());
  }
}
