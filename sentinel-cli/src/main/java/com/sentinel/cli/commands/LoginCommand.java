package com.sentinel.cli.commands;

import com.sentinel.cli.config.ConfigManager;
import com.sentinel.cli.http.ApiClient;
import picocli.CommandLine.Command;

import java.awt.Desktop;
import java.net.URI;
import java.util.concurrent.Callable;

@Command(name = "login", description = "Login to Sentinel via GitHub OAuth")
public class LoginCommand implements Callable<Integer> {

    @Override
    public Integer call() throws Exception {
        System.out.println("Initiating GitHub OAuth flow...");
        ConfigManager configManager = new ConfigManager();
        
        // This simulates a device code flow: you would typically call an endpoint to get a device code + URI.
        // We will mock this by directing the user to a specific backend endpoint or providing instructions.
        String authUrl = configManager.getApiUrl() + "/api/auth/device-login";
        System.out.println("Please visit the following URL to authenticate:");
        System.out.println(authUrl);

        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Desktop.getDesktop().browse(new URI(authUrl));
        }

        System.out.println("Waiting for authentication...");
        
        // We mock a polling loop here, but without the backend we can't fully do it yet unless we implemented it.
        // I will write the structure. 
        // For the sake of the exercise, let's assume the user finishes and we get a token.
        // In a real device flow:
        /*
        while (true) {
            String tokenResponse = apiClient.post("/api/auth/status", "{\"deviceCode\":\"...\"}");
            if (tokenResponse != null) {
                configManager.saveToken(tokenResponse);
                System.out.println("Login successful!");
                break;
            }
            Thread.sleep(5000);
        }
        */
        
        System.out.println("Login command stub - in a full environment this polls the backend.");
        return 0;
    }
}
