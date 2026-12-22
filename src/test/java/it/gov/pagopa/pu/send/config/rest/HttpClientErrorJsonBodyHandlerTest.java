package it.gov.pagopa.pu.send.config.rest;

import it.gov.pagopa.pu.send.config.json.JsonConfig;
import it.gov.pagopa.pu.send.dto.generated.SendNotificationErrorDTO;
import it.gov.pagopa.pu.send.dto.generated.SendNotificationErrorDTO.CategoryEnum;
import it.gov.pagopa.pu.send.dto.generated.ErrorFieldDTO;
import it.gov.pagopa.pu.send.exception.common.*;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.web.client.HttpClientErrorException;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

class HttpClientErrorJsonBodyHandlerTest {

  private final JsonMapper jsonMapper = new JsonConfig().objectMapperJackson3();

  HttpClientErrorJsonBodyHandlerTest() throws URISyntaxException {
  }

  private HttpClientErrorJsonBodyHandler<SendNotificationErrorDTO> buildHttpClientErrorHandler() {
    return new HttpClientErrorJsonBodyHandler<>(jsonMapper, "APPNAME",
      SendNotificationErrorDTO.class, e -> new PuErrorDTO(e.getCategory().getValue(), e.getCode(), e.getMessage(), e.getFields()));
  }

  private final URI url = new URI("http://www.sample.com");
  private final MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.GET, url);
  private final SendNotificationErrorDTO expectedSendNotificationErrorDTO = new SendNotificationErrorDTO(CategoryEnum.SEND_NOTIFICATION_BAD_REQUEST, "BADREQUEST", "MESSAGE", List.of(new ErrorFieldDTO("FIELD", "FIELDERRORCODE", "FIELDERRORMESSAGE")), "TRACEID");
  private final byte[] expectedErrorBytes = jsonMapper.writeValueAsBytes(expectedSendNotificationErrorDTO);

  @ParameterizedTest
  @EnumSource(HttpStatus.class)
  void testHandledStatus(HttpStatus httpStatus) {
    boolean expected = httpStatus.is4xxClientError() && httpStatus != HttpStatus.TOO_MANY_REQUESTS;

    Assertions.assertEquals(expected, HttpClientErrorJsonBodyHandler.HANDLED_STATUS.test(httpStatus));
  }

  @Test
  void testNoBodyException() {
    // Given
    HttpClientErrorJsonBodyHandler<SendNotificationErrorDTO> httpClientHandler = buildHttpClientErrorHandler();
    try (MockClientHttpResponse response = new MockClientHttpResponse(new byte[0], HttpStatus.BAD_REQUEST)) {

      // When
      RestInvokeInvalidValueException result = Assertions.assertThrows(RestInvokeInvalidValueException.class, () -> httpClientHandler.handle(request, response));

      // Then
      Assertions.assertEquals(HttpStatus.BAD_REQUEST, result.getHttpStatus());
      Assertions.assertEquals("APPNAME", result.getApplicationName());
      Assertions.assertNull(result.getCategory());
      Assertions.assertEquals("APPNAME_BAD_REQUEST", result.getCode());
      Assertions.assertEquals("400 Bad Request", result.getMessage());
      Assertions.assertNull(result.getFields());
      Assertions.assertEquals("", result.getBody());
    }
  }


  @Test
  void testBodyException() {
    // Given
    HttpClientErrorJsonBodyHandler<SendNotificationErrorDTO> httpClientHandler = buildHttpClientErrorHandler();
    try (MockClientHttpResponse response = new MockClientHttpResponse(expectedErrorBytes, HttpStatus.BAD_REQUEST)) {

      // When
      RestInvokeInvalidValueException result = Assertions.assertThrows(RestInvokeInvalidValueException.class, () -> httpClientHandler.handle(request, response));

      // Then
      Assertions.assertEquals(HttpStatus.BAD_REQUEST, result.getHttpStatus());
      Assertions.assertEquals("APPNAME", result.getApplicationName());
      Assertions.assertEquals(expectedSendNotificationErrorDTO.getCategory().getValue(), result.getCategory());
      Assertions.assertEquals(expectedSendNotificationErrorDTO.getCode(), result.getCode());
      Assertions.assertEquals(expectedSendNotificationErrorDTO.getMessage(), result.getMessage());
      Assertions.assertEquals(expectedSendNotificationErrorDTO.getFields(), result.getFields());
    }
  }

  @Test
  void testBodyExceptionWithCodeAndMessageFunctions() {
    // Given
    HttpClientErrorJsonBodyHandler<SendNotificationErrorDTO> httpClientHandler = new HttpClientErrorJsonBodyHandler<>(jsonMapper, "APPNAME",
      SendNotificationErrorDTO.class, SendNotificationErrorDTO::getCode, SendNotificationErrorDTO::getMessage);
    try (MockClientHttpResponse response = new MockClientHttpResponse(expectedErrorBytes, HttpStatus.BAD_REQUEST)) {

      // When
      RestInvokeInvalidValueException result = Assertions.assertThrows(RestInvokeInvalidValueException.class, () -> httpClientHandler.handle(request, response));

      // Then
      Assertions.assertEquals(HttpStatus.BAD_REQUEST, result.getHttpStatus());
      Assertions.assertEquals("APPNAME", result.getApplicationName());
      Assertions.assertNull(result.getCategory());
      Assertions.assertEquals(expectedSendNotificationErrorDTO.getCode(), result.getCode());
      Assertions.assertEquals(expectedSendNotificationErrorDTO.getMessage(), result.getMessage());
    }
  }

  @Test
  void testStatusOnly() {
    // Given
    HttpClientErrorJsonBodyHandler<Void> httpClientHandler = HttpClientErrorJsonBodyHandler.statusOnly("APPNAME");
    try (MockClientHttpResponse response = new MockClientHttpResponse("NOTJSON".getBytes(), HttpStatus.NOT_FOUND)) {

      // When
      RestInvokeNotFoundException result = Assertions.assertThrows(RestInvokeNotFoundException.class, () -> httpClientHandler.handle(request, response));

      // Then
      Assertions.assertEquals(HttpStatus.NOT_FOUND, result.getHttpStatus());
      Assertions.assertEquals("APPNAME", result.getApplicationName());
      Assertions.assertEquals("APPNAME_NOT_FOUND", result.getCode());
      Assertions.assertEquals("404 Not Found", result.getMessage());
      Assertions.assertEquals("NOTJSON", result.getBody());
    }
  }

  @Test
  void testNoJsonBodyException() {
    // Given
    HttpClientErrorJsonBodyHandler<SendNotificationErrorDTO> httpClientHandler = buildHttpClientErrorHandler();
    try (MockClientHttpResponse response = new MockClientHttpResponse("INVALIDJSON".getBytes(), HttpStatus.BAD_REQUEST)) {

      // When
      HttpClientErrorException result = Assertions.assertThrows(HttpClientErrorException.class, () -> httpClientHandler.handle(request, response));

      // Then
      Assertions.assertEquals(HttpStatus.BAD_REQUEST, result.getStatusCode());
      Assertions.assertEquals("INVALIDJSON", result.getResponseBodyAsString());
    }
  }

  private final Map<HttpStatus, Class<? extends BaseBusinessException>> httpStatus2ExpectedException = Map.of(
    HttpStatus.CONFLICT, RestInvokeConflictException.class,
    HttpStatus.FORBIDDEN, RestInvokeForbiddenException.class,
    HttpStatus.UNAUTHORIZED, RestInvokeNotAuthorizedException.class,
    HttpStatus.NOT_FOUND, RestInvokeNotFoundException.class
  );

  @Test
  void testBuildDefaultHttpClientExceptionTranscoder(){
    BiFunction<HttpClientErrorJsonBodyHandler.HttpErrorResponse, SendNotificationErrorDTO, RuntimeException> httpErrorTranscoder = HttpClientErrorJsonBodyHandler.buildDefaultHttpClientExceptionTranscoder("TEST", SendNotificationErrorDTO::getCode, SendNotificationErrorDTO::getMessage);
    SendNotificationErrorDTO SendNotificationErrorDTO = new SendNotificationErrorDTO(CategoryEnum.SEND_NOTIFICATION_BAD_REQUEST, "BAD_REQUEST", "MESSAGE", null, null);

    for (HttpStatus httpStatus : HttpStatus.values()) {
      RuntimeException result = httpErrorTranscoder
        .apply(new HttpClientErrorJsonBodyHandler.HttpErrorResponse(httpStatus, httpStatus.getReasonPhrase(), ""), SendNotificationErrorDTO);

      Assertions.assertInstanceOf(BaseBusinessException.class, result);
      Assertions.assertSame(SendNotificationErrorDTO.getCode(), ((BaseBusinessException)result).getCode());
      Assertions.assertSame(SendNotificationErrorDTO.getMessage(), result.getMessage());

      Assertions.assertInstanceOf(RestInvokeException.class, result);
      RestInvokeException resultRestInvokeException = (RestInvokeException)result;
      Assertions.assertEquals("TEST", resultRestInvokeException.getApplicationName());
      Assertions.assertEquals(httpStatus, resultRestInvokeException.getHttpStatus());
      Assertions.assertNull(resultRestInvokeException.getCategory());

      Class<? extends BaseBusinessException> expectedException = httpStatus2ExpectedException.getOrDefault(httpStatus, InvalidValueException.class);
      Assertions.assertInstanceOf(expectedException, result);
    }
  }

  @Test
  void testBuildDefaultHttpClientExceptionTranscoder_noErrorCodeFunction(){
    BiFunction<HttpClientErrorJsonBodyHandler.HttpErrorResponse, SendNotificationErrorDTO, RuntimeException> httpErrorTranscoder = HttpClientErrorJsonBodyHandler.buildDefaultHttpClientExceptionTranscoder("TEST", null, SendNotificationErrorDTO::getMessage);
    SendNotificationErrorDTO SendNotificationErrorDTO = new SendNotificationErrorDTO(CategoryEnum.SEND_NOTIFICATION_BAD_REQUEST, "BAD_REQUEST", "MESSAGE", null, null);

    for (HttpStatus httpStatus : HttpStatus.values()) {
      RuntimeException result = httpErrorTranscoder
        .apply(new HttpClientErrorJsonBodyHandler.HttpErrorResponse(httpStatus, httpStatus.getReasonPhrase(), ""), SendNotificationErrorDTO);

      Assertions.assertInstanceOf(BaseBusinessException.class, result);
      Assertions.assertEquals(
        "TEST_" + httpStatus.name(),
        ((BaseBusinessException)result).getCode());
      Assertions.assertSame(SendNotificationErrorDTO.getMessage(), result.getMessage());

      Class<? extends BaseBusinessException> expectedException = httpStatus2ExpectedException.getOrDefault(httpStatus, InvalidValueException.class);
      Assertions.assertInstanceOf(expectedException, result);
    }
  }
}
