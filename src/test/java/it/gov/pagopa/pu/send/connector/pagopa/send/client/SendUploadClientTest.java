package it.gov.pagopa.pu.send.connector.pagopa.send.client;

import it.gov.pagopa.pu.send.connector.pagopa.send.config.PagopaSendApiClientConfig;
import it.gov.pagopa.pu.send.dto.DocumentDTO;
import it.gov.pagopa.pu.send.exception.UploadFileException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.match.MockRestRequestMatchers;
import org.springframework.test.web.client.response.MockRestResponseCreators;
import org.springframework.web.client.RestClient;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;

@ExtendWith(MockitoExtension.class)
class SendUploadClientTest {

  private MockRestServiceServer server;

  private SendUploadClient sendUploadClient;

  @BeforeEach
  public void setUp() {
    RestClient.Builder restClientBuilder = RestClient.builder();
    server = MockRestServiceServer.bindTo(restClientBuilder).ignoreExpectOrder(true).build();

    sendUploadClient = new SendUploadClient(
      restClientBuilder,
      PagopaSendApiClientConfig
        .builder()
        .printBodyWhenError(true)
        .build());
  }

  @AfterEach
  void clear() {
    server.verify();
    server.reset();
  }

  @Test
  void givenValidFileWhenUploadThenReturnsVersionId() {
    //GIVEN
    String versionId = "VERSIONID";
    byte[] fileBytes = "TEST FILE HASH P4PA SEND".getBytes();

    DocumentDTO documentDTO = DocumentDTO.builder()
      .fileName("file.pdf")
      .digest("9e9LsYp4qQ4bjyGI4Mp/jmBN2jKehKTTaonMr1AJEPU=")
      .contentType("application/pdf")
      .httpMethod("PUT")
      .url("https://test.com/upload")
      .secret("SECRET")
      .build();

    server.expect(ExpectedCount.once(), requestTo("https://test.com/upload"))
      .andExpect(method(HttpMethod.PUT))
      .andExpect(MockRestRequestMatchers.header(HttpHeaders.CONTENT_TYPE, documentDTO.getContentType()))
      .andExpect(MockRestRequestMatchers.header("x-amz-meta-secret", documentDTO.getSecret()))
      .andExpect(MockRestRequestMatchers.header("x-amz-checksum-sha256", documentDTO.getDigest()))
      .andExpect(MockRestRequestMatchers.content().bytes(fileBytes))
      .andRespond(MockRestResponseCreators.withSuccess()
        .body("Success")
        .header("x-amz-version-id", versionId)
      );

    // WHEN
    Optional<String> result = sendUploadClient.upload(documentDTO, fileBytes);

    // THEN
    assertTrue(result.isPresent());
    assertEquals(versionId, result.get());
    server.verify();
  }

  @Test
  void givenErrorWhenUploadThenThrowException(){
    // Given
    DocumentDTO documentDTO = DocumentDTO.builder()
      .fileName("file.pdf")
      .digest("9e9LsYp4qQ4bjyGI4Mp/jmBN2jKehKTTaonMr1AJEPU=")
      .contentType("application/pdf")
      .httpMethod("PUT")
      .url("https://test.com/upload")
      .secret("SECRET")
      .build();
    byte[] fileBytes = new byte[0];

    server.expect(ExpectedCount.once(), requestTo("https://test.com/upload"))
      .andExpect(method(HttpMethod.PUT))
      .andExpect(MockRestRequestMatchers.header(HttpHeaders.CONTENT_TYPE, documentDTO.getContentType()))
      .andExpect(MockRestRequestMatchers.header("x-amz-meta-secret", documentDTO.getSecret()))
      .andExpect(MockRestRequestMatchers.header("x-amz-checksum-sha256", documentDTO.getDigest()))
      .andExpect(MockRestRequestMatchers.content().bytes(fileBytes))
      .andRespond(MockRestResponseCreators.withServerError());

    // When, Then
    Assertions.assertThrows(UploadFileException.class, () ->  sendUploadClient.upload(documentDTO, fileBytes));
  }
}
