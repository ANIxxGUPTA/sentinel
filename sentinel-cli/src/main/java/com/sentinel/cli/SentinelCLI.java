package com.sentinel.cli;

import com.sentinel.cli.commands.AlertsCommand;
import com.sentinel.cli.commands.LoginCommand;
import com.sentinel.cli.commands.ReposCommand;
import com.sentinel.cli.commands.StatusCommand;
import picocli.CommandLine;
import picocli.CommandLine.Command;

@Command(name = "sentinel", mixinStandardHelpOptions = true, version = "1.0.0",
        description = "Sentinel Developer Operations CLI",
        subcommands = {StatusCommand.class, AlertsCommand.class, LoginCommand.class, ReposCommand.class})
public class SentinelCLI implements Runnable {

    public static void main(String[] args) {
        int exitCode = new CommandLine(new SentinelCLI()).execute(args);
        System.exit(exitCode);
    }

    @Override
    public void run() {
        CommandLine.usage(this, System.out);
    }
}
