package it.gov.pagopa.pu.send.service;

import it.gov.pagopa.pu.send.exception.DeleteFileException;
import it.gov.pagopa.pu.send.exception.UploadFileException;
import it.gov.pagopa.pu.send.utils.AESUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static it.gov.pagopa.pu.send.service.SendNotificationServiceImpl.concatenatePaths;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.*;

@ExtendWith(MockitoExtension.class)
class FileStorerServiceTest {

  private static final String FILE_ENCRYPT_PASSWORD = "testPassword123";
  private static final String SEND_FILE_PATH = "send";
  private static final String SHARED_FOLDER = "/shared";
  private static final String FILECONTENT = "TEST FILE HASH P4PA SEND";

  private FileStorerService fileStorerService;

  @BeforeEach
  void setUp() {
    fileStorerService = new FileStorerService(
      FILE_ENCRYPT_PASSWORD,
      SEND_FILE_PATH,
      SHARED_FOLDER
    );
  }

  @Test
  void givenCorrectPathWhenRetrieveFileThenReturnDecryptFile() {
    // Given
    Long organizationId = 1L;
    String sendNotificationId = "SENDID";
    String fileName = "test.pdf";
    InputStream expectedInputStream = new ByteArrayInputStream(FILECONTENT.getBytes());
    Path expectedPath = Path.of(SHARED_FOLDER, String.valueOf(organizationId), SEND_FILE_PATH, sendNotificationId);

    try (MockedStatic<AESUtils> aesUtils = Mockito.mockStatic(AESUtils.class)) {
      aesUtils.when(() -> AESUtils.decrypt(
        eq(FILE_ENCRYPT_PASSWORD),
        eq(expectedPath),
        eq(fileName)
      )).thenReturn(expectedInputStream);

      // When
      InputStream result = fileStorerService.retrieveFile(organizationId, sendNotificationId, fileName);

      // Then
      assertNotNull(result);
      assertEquals(expectedInputStream, result);
    }
  }

  @Test
  void givenCorrectParametersWhenDecryptFileThenReturnInputStream() {
    // Given
    Path filePath = Path.of("/test/path");
    String fileName = "test.pdf";
    InputStream expectedInputStream = new ByteArrayInputStream(FILECONTENT.getBytes());

    try (MockedStatic<AESUtils> aesUtils = Mockito.mockStatic(AESUtils.class)) {
      aesUtils.when(() -> AESUtils.decrypt(
        eq(FILE_ENCRYPT_PASSWORD),
        eq(filePath),
        eq(fileName)
      )).thenReturn(expectedInputStream);

      // When
      InputStream result = fileStorerService.decryptFile(filePath, fileName);

      // Then
      assertNotNull(result);
      assertEquals(expectedInputStream, result);
    }
  }

  @Test
  void givenInvalidFileWhenSaveToSharedFolderThenUploadFileException() {
    Assertions.assertThrows(UploadFileException.class, () ->
      fileStorerService.saveToSharedFolder(0L, "ID", null,""));
  }

  @ParameterizedTest
  @ValueSource(strings = {"","../test.txt"})
  void givenInvalidFilenameWhenSaveToSharedFolderThenUploadFileException(String fileName) {
    byte[] fileContent = new byte[0];
    Assertions.assertThrows(UploadFileException.class, () ->
    fileStorerService.saveToSharedFolder(0L, "ID", fileContent, fileName));
  }

  @Test
  void givenErrorWhenSaveToSharedFolderThenFileUploadException() {
    byte[] fileContent = new byte[0];
    String fileName = "legalFactFile";
    long organizationId = 0L;

    try (MockedStatic<AESUtils> aesUtilsMockedStatic = Mockito.mockStatic(AESUtils.class)) {
      aesUtilsMockedStatic.when(() -> AESUtils.encryptAndSave(any(), any(), any(), any()))
        .thenThrow(new RuntimeException());

      Assertions.assertThrows(UploadFileException.class, () ->
        fileStorerService.saveToSharedFolder(organizationId, "ID", fileContent, fileName));
    }
  }

  @Test
  void givenValidFileWhenSaveToSharedFolderThenOK() {
    String sendNotificationId = "ID";
    long organizationId = 0L;

    byte[] fileContent = new byte[0];
    String fileName = "legalFactFile";

    try (MockedStatic<AESUtils> aesUtilsMockedStatic = Mockito.mockStatic(AESUtils.class)) {

      Path relativeSendPath =  fileStorerService.buildRelativeSendPath(organizationId, sendNotificationId);
      Path absolutePath = concatenatePaths(relativeSendPath.toString(), fileName);

      String result = fileStorerService.saveToSharedFolder(organizationId, sendNotificationId, fileContent, fileName);

      Assertions.assertEquals(fileName, result);
      aesUtilsMockedStatic.verify(() -> AESUtils.encryptAndSave(eq(FILE_ENCRYPT_PASSWORD),
        argThat(is -> {
          try {
            return new String(is.readAllBytes()).equals(new String(fileContent));
          } catch (IOException e) {
            return false;
          }
        }),
        eq(absolutePath.getParent()),
        eq(absolutePath.getFileName().toString())));
    }
  }

  @Test
  void givenInvalidPathWhenConcatenatePathsThenUploadFileException() {
    MockMultipartFile fileSpy = Mockito.spy(new MockMultipartFile(
      "legalFactFile",
      "test.txt",
      MediaType.TEXT_PLAIN_VALUE,
      "this is a test file".getBytes()
    ));
    String fileName = fileSpy.getOriginalFilename();

    Assertions.assertThrows(UploadFileException.class, () ->
        concatenatePaths("", fileName));
  }

  @Test
  void givenValidFileWhenDeleteFromSharedFolderThenOK() {
    Long organizationId = 1L;
    String sendNotificationId = "SENDID";
    String fileName = "filename";

    Path expectedPath = Path.of(SHARED_FOLDER, String.valueOf(organizationId), SEND_FILE_PATH, sendNotificationId)
      .resolve(fileName + AESUtils.CIPHER_EXTENSION);

    try (MockedStatic<Files> filesMockedStatic = Mockito.mockStatic(Files.class)) {
      filesMockedStatic.when(() -> Files.deleteIfExists(eq(expectedPath)))
        .thenReturn(true);

      Assertions.assertDoesNotThrow(() ->
        fileStorerService.deleteFromSharedFolder(organizationId, sendNotificationId, fileName));

      filesMockedStatic.verify(() -> Files.deleteIfExists(eq(expectedPath)));
    }
  }

  @Test
  void givenNonExistentFileWhenDeleteFromSharedFolderThenLogInfo() {
    Long organizationId = 1L;
    String sendNotificationId = "SENDID";
    String fileName = "filename";

    try (MockedStatic<Files> filesMockedStatic = Mockito.mockStatic(Files.class)) {
      filesMockedStatic.when(() -> Files.deleteIfExists(any()))
        .thenReturn(false);

      Assertions.assertDoesNotThrow(() ->
        fileStorerService.deleteFromSharedFolder(organizationId, sendNotificationId, fileName));
    }
  }

  @Test
  void givenIOExceptionWhenDeleteFromSharedFolderThenIllegalStateException() {
    Long organizationId = 1L;
    String sendNotificationId = "SENDID";
    String fileName = "filename";

    try (MockedStatic<Files> filesMockedStatic = Mockito.mockStatic(Files.class)) {
      filesMockedStatic.when(() -> Files.deleteIfExists(any()))
        .thenThrow(new IOException("disk error"));

      Assertions.assertThrows(IllegalStateException.class, () ->
        fileStorerService.deleteFromSharedFolder(organizationId, sendNotificationId, fileName));
    }
  }

  @Test
  void givenEmptyFilenameWhenDeleteFromSharedFolderThenDeleteFileException() {
    Assertions.assertThrows(DeleteFileException.class, () ->
      fileStorerService.deleteFromSharedFolder(1L, "SENDID", ""));
  }

  @Test
  void givenNullFilenameWhenDeleteFromSharedFolderThenDeleteFileException() {
    Assertions.assertThrows(DeleteFileException.class, () ->
      fileStorerService.deleteFromSharedFolder(1L, "SENDID", null));
  }
}
