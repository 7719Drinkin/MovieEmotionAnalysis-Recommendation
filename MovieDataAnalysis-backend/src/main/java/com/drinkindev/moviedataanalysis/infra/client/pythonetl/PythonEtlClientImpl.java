package com.drinkindev.moviedataanalysis.infra.client.pythonetl;

import com.drinkindev.moviedataanalysis.config.properties.PythonEtlProperties;
import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
public class PythonEtlClientImpl implements PythonEtlClient {

    private static final String JOB_TYPE_SOURCE_SYNC = "SOURCE_SYNC";
    private static final String JOB_TYPE_ETL = "ETL";

    private final RestClient restClient;

    public PythonEtlClientImpl(PythonEtlProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(properties.getConnectTimeout());
        requestFactory.setReadTimeout(properties.getReadTimeout());
        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl(trimTrailingSlash(properties.getBaseUrl()))
                .build();
    }

    @Override
    public void runSourceSyncJob(SourceSyncRunCommand command) {
        PythonJobRunRequest request = new PythonJobRunRequest(
                JOB_TYPE_SOURCE_SYNC,
                command.jobId(),
                command.runId(),
                command.traceId(),
                null,
                command.callbackUrl(),
                command.payload());
        post("/jobs/run", request, "start source sync job");
    }

    @Override
    public void stopSourceSyncJob(SourceSyncStopCommand command) {
        PythonJobStopRequest request = new PythonJobStopRequest(
                JOB_TYPE_SOURCE_SYNC,
                command.jobId(),
                command.runId(),
                command.traceId());
        post("/jobs/stop", request, "stop source sync job");
    }

    @Override
    public void runEtlJob(EtlRunCommand command) {
        PythonJobRunRequest request = new PythonJobRunRequest(
                JOB_TYPE_ETL,
                command.jobId(),
                command.runId(),
                command.traceId(),
                null,
                command.callbackUrl(),
                command.payload());
        post("/jobs/run", request, "start etl job");
    }

    @Override
    public void stopEtlJob(EtlStopCommand command) {
        PythonJobStopRequest request = new PythonJobStopRequest(
                JOB_TYPE_ETL,
                command.jobId(),
                command.runId(),
                command.traceId());
        post("/jobs/stop", request, "stop etl job");
    }

    private void post(String path, Object request, String action) {
        try {
            restClient.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            log.warn("Failed to {} via Python ETL: {}", action, exception.getMessage());
            throw new BusinessException(ErrorCode.INTEGRATION_002);
        }
    }

    private static String trimTrailingSlash(String value) {
        if (value == null || value.isBlank()) {
            return "http://127.0.0.1:9000";
        }
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}
