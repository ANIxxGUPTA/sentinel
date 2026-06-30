package com.sentinel.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinel.model.DoraMetrics;
import com.sentinel.model.MetricResult;
import com.sentinel.repository.AlertRepository;
import com.sentinel.repository.MetricRepository;
import graphql.ExecutionInput;
import graphql.ExecutionResult;
import graphql.GraphQL;
import graphql.schema.DataFetcher;
import graphql.schema.GraphQLSchema;
import graphql.schema.idl.RuntimeWiring;
import graphql.schema.idl.SchemaGenerator;
import graphql.schema.idl.SchemaParser;
import graphql.schema.idl.TypeDefinitionRegistry;
import io.javalin.http.Context;

import java.util.List;

public class GraphQLController {

    private final GraphQL graphQL;
    private final MetricRepository metricRepository;
    private final AlertRepository alertRepository;
    private final ObjectMapper mapper = new ObjectMapper();

    public GraphQLController(MetricRepository metricRepository, AlertRepository alertRepository) {
        this.metricRepository = metricRepository;
        this.alertRepository = alertRepository;
        this.graphQL = buildGraphQL();
    }

    private GraphQL buildGraphQL() {
        String schema = "type Query { metrics(repoName: String!, window: String!): [MetricResult!]! doraMetrics(repoName: String!): DoraMetrics! alerts(repoName: String!, status: String): [Alert!]! repos: [String!]! } " +
                "type Mutation { acknowledgeAlert(alertId: String!): Alert! } " +
                "type MetricResult { metricName: String value: Float unit: String repoName: String } " +
                "type DoraMetrics { deploymentFrequency: Float leadTime: Float changeFailureRate: Float mttr: Float } " +
                "type Alert { alertId: String repoName: String ruleName: String severity: String message: String status: String }";

        SchemaParser schemaParser = new SchemaParser();
        TypeDefinitionRegistry typeDefinitionRegistry = schemaParser.parse(schema);

        RuntimeWiring runtimeWiring = RuntimeWiring.newRuntimeWiring()
                .type("Query", builder -> builder
                        .dataFetcher("doraMetrics", doraMetricsFetcher())
                        .dataFetcher("metrics", metricsFetcher())
                        .dataFetcher("alerts", alertsFetcher())
                )
                .type("Mutation", builder -> builder
                        .dataFetcher("acknowledgeAlert", acknowledgeAlertFetcher())
                )
                .build();

        SchemaGenerator schemaGenerator = new SchemaGenerator();
        GraphQLSchema graphQLSchema = schemaGenerator.makeExecutableSchema(typeDefinitionRegistry, runtimeWiring);

        return GraphQL.newGraphQL(graphQLSchema).build();
    }

    private DataFetcher<DoraMetrics> doraMetricsFetcher() {
        return env -> {
            String repoName = env.getArgument("repoName");
            double leadTime = getLatestMetricValue(repoName, "Lead Time for Changes");
            double deployFreq = getLatestMetricValue(repoName, "Deployment Frequency");
            double cfr = getLatestMetricValue(repoName, "Change Failure Rate");
            double mttr = getLatestMetricValue(repoName, "MTTR");
            return new DoraMetrics(deployFreq, leadTime, cfr, mttr);
        };
    }

    private DataFetcher<List<MetricResult>> metricsFetcher() {
        return env -> {
            String repoName = env.getArgument("repoName");
            return metricRepository.findByRepoAndMetric(repoName, "Lead Time for Changes"); // Simplification
        };
    }

    private DataFetcher<List<com.sentinel.model.Alert>> alertsFetcher() {
        return env -> {
            String repoName = env.getArgument("repoName");
            return alertRepository.findOpenAlertsByRepo(repoName);
        };
    }

    private DataFetcher<com.sentinel.model.Alert> acknowledgeAlertFetcher() {
        return env -> {
            String alertId = env.getArgument("alertId");
            alertRepository.acknowledge(alertId);
            return new com.sentinel.model.Alert(alertId, null, null, null, null, null, "ACKNOWLEDGED");
        };
    }

    private double getLatestMetricValue(String repoName, String metricName) {
        List<MetricResult> results = metricRepository.findByRepoAndMetric(repoName, metricName);
        if (results.isEmpty()) return 0.0;
        return results.get(results.size() - 1).value();
    }

    public void handle(Context ctx) {
        try {
            JsonNode body = mapper.readTree(ctx.body());
            String query = body.get("query").asText();
            
            ExecutionInput executionInput = ExecutionInput.newExecutionInput()
                    .query(query)
                    .build();
            
            ExecutionResult executionResult = graphQL.execute(executionInput);
            ctx.json(executionResult.toSpecification());
        } catch (Exception e) {
            ctx.status(400).json("{\"errors\":[{\"message\":\"Bad Request\"}]}");
        }
    }
}
