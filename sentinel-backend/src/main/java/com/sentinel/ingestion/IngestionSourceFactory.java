package com.sentinel.ingestion;

/*
 * INTERVIEW NOTE: This class implements the Factory pattern. 
 * During an interview, be prepared to explain: 
 * (1) why this pattern was chosen over alternatives (centralizes the creation logic of different ingestion adapters), 
 * (2) what problem it solves here specifically (allows the API controller to remain agnostic of whether it's handling a GitHub, GitLab, or Bitbucket webhook), 
 * (3) how it would extend to a new [source/metric/calculator] (simply add a new case to the switch statement returning the new adapter instance).
 */

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Factory pattern implementation for resolving IngestionAdapters.
 */
public class IngestionSourceFactory {

    private final Map<String, IngestionAdapter> adapters = new ConcurrentHashMap<>();

    public IngestionSourceFactory() {
        register(new GitHubWebhookAdapter());
        register(new CIPipelineAdapter());
        register(new CustomSDKAdapter());
    }

    private void register(IngestionAdapter adapter) {
        adapters.put(adapter.getSourceType(), adapter);
    }

    public IngestionAdapter getAdapter(String sourceType) {
        IngestionAdapter adapter = adapters.get(sourceType);
        if (adapter == null) {
            throw new IllegalArgumentException("No adapter found for source type: " + sourceType);
        }
        return adapter;
    }
}
