package com.sentinel.cli.commands;

import com.sentinel.cli.http.ApiClient;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StatusCommandTest {

    @Test
    void testStatusCommandOutput() throws Exception {
        ApiClient mockClient = mock(ApiClient.class);
        String mockResponse = "{\"deploymentFrequency\":2.3,\"leadTime\":4.2,\"changeFailureRate\":0.031,\"mttr\":0.3}";
        
        when(mockClient.get("/api/metrics/my-repo/dora")).thenReturn(mockResponse);

        StatusCommand command = new StatusCommand(mockClient);
        
        // Inject repo param
        java.lang.reflect.Field field = StatusCommand.class.getDeclaredField("repoName");
        field.setAccessible(true);
        field.set(command, "my-repo");

        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        System.setOut(new PrintStream(outContent, true, "UTF-8"));

        command.call();

        String output = outContent.toString("UTF-8");
        
        assertTrue(output.contains("ELITE"));
        assertTrue(output.contains("2.3 /day"));
        assertTrue(output.contains("4.2 hours"));
        assertTrue(output.contains("3.1%"));
        assertTrue(output.contains("0.3 hours")); // MTTR formatted as 0.3 hours, close to 18 min
        assertTrue(output.contains("┌─────────────────────────┬──────────────────┬────────┐"));
    }
}
