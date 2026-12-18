package it.gov.pagopa.pu.send.connector.workflow.config;

import it.gov.pagopa.pu.send.config.json.JsonConfig;
import it.gov.pagopa.pu.send.connector.BaseApiHolderTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkflowApisHolderTest extends BaseApiHolderTest {
    @Mock
    private RestTemplateBuilder restTemplateBuilderMock;

    private WorkflowApisHolder apisHolder;
    private WorkflowApiClientConfig apiClientConfig;

    @BeforeEach
    void init() {
        when(restTemplateBuilderMock.build()).thenReturn(restTemplateMock);
        when(restTemplateMock.getUriTemplateHandler()).thenReturn(new DefaultUriBuilderFactory());

        apiClientConfig = WorkflowApiClientConfig.builder()
          .baseUrl("http://example.com")
          .maxAttempts(3)
          .build();
        apisHolder = new WorkflowApisHolder(apiClientConfig, restClientBuilder, new JsonConfig().objectMapperJackson3());

      verifyApplicationNameConfiguration(apisHolder.getSendNotificationApi(null));
    }

    @AfterEach
    void verifyNoMoreInteractions() {
        Mockito.verifyNoMoreInteractions(
                restTemplateBuilderMock,
                restTemplateMock
        );
    }

  @Test
  void testRetryConfiguration() {
    assertRetry(apiClientConfig,
      accessToken -> apisHolder.getSendNotificationApi(accessToken)
        .sendNotificationProcess("sendNotificationId")
    );
  }

  @Test
  void testClientErrorHandling() {
    assertClientErrorTranscodedWithoutRetry(accessToken -> apisHolder.getSendNotificationApi(accessToken)
        .sendNotificationProcess("sendNotificationId")
    );
  }

    @Test
    void whenSendNotificationApiThenAuthenticationShouldBeSetInThreadSafeMode() throws InterruptedException {
        assertAuthenticationShouldBeSetInThreadSafeMode(
                accessToken -> apisHolder.getSendNotificationApi(accessToken)
                  .sendNotificationProcess("sendNotificationId"),
                new ParameterizedTypeReference<>() {},
                apisHolder::unload);
    }

}
