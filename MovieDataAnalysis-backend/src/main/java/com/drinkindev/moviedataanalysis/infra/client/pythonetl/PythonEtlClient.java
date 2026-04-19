package com.drinkindev.moviedataanalysis.infra.client.pythonetl;

public interface PythonEtlClient {

    void runSourceSyncJob(SourceSyncRunCommand command);

    void stopSourceSyncJob(SourceSyncStopCommand command);
}
