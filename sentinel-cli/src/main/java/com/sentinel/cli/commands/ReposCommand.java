package com.sentinel.cli.commands;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinel.cli.config.ConfigManager;
import com.sentinel.cli.http.ApiClient;
import picocli.CommandLine.Command;

import java.util.concurrent.Callable;

@Command(name = "repos", description = "List all accessible repositories")
public class ReposCommand implements Callable<Integer> {

    @Override
    public Integer call() throws Exception {
        ApiClient apiClient = new ApiClient(new ConfigManager());
        // Mocking the behavior if /api/metrics/repos doesn't exist, but we assume it does based on prompt
        String response = apiClient.get("/api/metrics/repos");

        ObjectMapper mapper = new ObjectMapper();
        JsonNode arr = mapper.readTree(response);

        if (arr.isEmpty()) {
            System.out.println("You do not have access to any repositories.");
            return 0;
        }

        System.out.println("Accessible repositories:");
        for (JsonNode repo : arr) {
            System.out.println(" - " + repo.asText());
        }

        return 0;
    }
}
