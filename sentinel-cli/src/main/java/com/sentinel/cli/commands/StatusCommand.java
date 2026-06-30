package com.sentinel.cli.commands;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinel.cli.config.ConfigManager;
import com.sentinel.cli.http.ApiClient;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.util.concurrent.Callable;

@Command(name = "status", description = "Get DORA metrics for a repository")
public class StatusCommand implements Callable<Integer> {

    @Option(names = {"--repo"}, required = true, description = "Repository name")
    private String repoName;

    @Option(names = {"--window"}, description = "Time window (7d, 24h, 30d)")
    private String window = "7d";

    @Option(names = {"--json"}, description = "Output as raw JSON")
    private boolean json;

    private ApiClient apiClient;

    public StatusCommand() {
        this.apiClient = new ApiClient(new ConfigManager());
    }

    // For testing
    public StatusCommand(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    @Override
    public Integer call() throws Exception {
        String url = "/api/metrics/" + repoName + "/dora";
        String response = apiClient.get(url);

        if (json) {
            System.out.println(response);
            return 0;
        }

        ObjectMapper mapper = new ObjectMapper();
        JsonNode node = mapper.readTree(response);

        double df = node.get("deploymentFrequency").asDouble();
        double lt = node.get("leadTime").asDouble();
        double cfr = node.get("changeFailureRate").asDouble();
        double mttr = node.get("mttr").asDouble();

        String dfTier = df >= 1 ? "ELITE" : df >= 0.14 ? "HIGH" : df >= 0.033 ? "MEDIUM" : "LOW";
        String ltTier = lt < 1 ? "ELITE" : lt < 24 ? "HIGH" : lt < 168 ? "MEDIUM" : "LOW";
        String cfrTier = cfr < 0.05 ? "ELITE" : cfr < 0.10 ? "HIGH" : cfr < 0.15 ? "MEDIUM" : "LOW";
        String mttrTier = mttr < 1 ? "ELITE" : mttr < 24 ? "HIGH" : mttr < 168 ? "MEDIUM" : "LOW";

        System.out.println("┌─────────────────────────┬──────────────────┬────────┐");
        System.out.println("│ Metric                  │ Value            │ Tier   │");
        System.out.println("├─────────────────────────┼──────────────────┼────────┤");
        System.out.printf("│ Deployment Frequency    │ %-16s │ %-6s │\n", String.format("%.1f /day", df), dfTier);
        System.out.printf("│ Lead Time               │ %-16s │ %-6s │\n", String.format("%.1f hours", lt), ltTier);
        System.out.printf("│ Change Failure Rate     │ %-16s │ %-6s │\n", String.format("%.1f%%", cfr * 100), cfrTier);
        System.out.printf("│ MTTR                    │ %-16s │ %-6s │\n", String.format("%.1f hours", mttr), mttrTier);
        System.out.println("└─────────────────────────┴──────────────────┴────────┘");

        return 0;
    }
}
