package com.sentinel.cli.commands;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinel.cli.config.ConfigManager;
import com.sentinel.cli.http.ApiClient;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.util.concurrent.Callable;

@Command(name = "alerts", description = "Get open alerts for a repository")
public class AlertsCommand implements Callable<Integer> {

    @Option(names = {"--repo"}, required = true, description = "Repository name")
    private String repoName;

    @Option(names = {"--severity"}, description = "Filter by severity (WARNING, CRITICAL)")
    private String severity;

    @Option(names = {"--open-only"}, description = "Show only OPEN alerts")
    private boolean openOnly;

    @Override
    public Integer call() throws Exception {
        ApiClient apiClient = new ApiClient(new ConfigManager());
        String response = apiClient.get("/api/alerts/" + repoName);

        ObjectMapper mapper = new ObjectMapper();
        JsonNode arr = mapper.readTree(response);

        if (arr.isEmpty()) {
            System.out.println("No alerts found for repository: " + repoName);
            return 0;
        }

        for (JsonNode alert : arr) {
            String alertSeverity = alert.get("severity").asText();
            if (severity != null && !alertSeverity.equalsIgnoreCase(severity)) continue;
            
            String status = alert.get("status").asText();
            if (openOnly && !status.equalsIgnoreCase("OPEN")) continue;

            String message = alert.get("message").asText();
            String color = alertSeverity.equals("CRITICAL") ? "\u001B[31m" : "\u001B[33m"; // Red or Yellow
            String reset = "\u001B[0m";

            System.out.printf("[%s%s%s] %s - %s\n", color, alertSeverity, reset, alert.get("ruleName").asText(), message);
        }

        return 0;
    }
}
