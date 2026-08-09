package io.github.jiahao6635.repodoctor.cli;

import io.github.jiahao6635.repodoctor.core.RuleEngine;
import io.github.jiahao6635.repodoctor.core.ScanResult;
import io.github.jiahao6635.repodoctor.output.ConsoleReporter;
import io.github.jiahao6635.repodoctor.output.JsonReporter;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;
import picocli.CommandLine.Model.CommandSpec;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.Callable;

@Command(
        name = "check",
        description = "Inspect a repository and report reproducibility problems.",
        mixinStandardHelpOptions = true
)
public final class CheckCommand implements Callable<Integer> {
    @Parameters(
            index = "0",
            arity = "0..1",
            defaultValue = ".",
            paramLabel = "[path]",
            description = "Repository directory. Defaults to the current directory."
    )
    private Path path;

    @Option(
            names = "--format",
            defaultValue = "console",
            converter = OutputFormat.Converter.class,
            description = "Output format: console or json. Default: console."
    )
    private OutputFormat format;

    @Spec
    private CommandSpec spec;

    private final RuleEngine ruleEngine;
    private final ConsoleReporter consoleReporter;
    private final JsonReporter jsonReporter;

    public CheckCommand() {
        this(
                RuleEngine.withBuiltInRules(),
                new ConsoleReporter(),
                new JsonReporter()
        );
    }

    CheckCommand(
            RuleEngine ruleEngine,
            ConsoleReporter consoleReporter,
            JsonReporter jsonReporter
    ) {
        this.ruleEngine = ruleEngine;
        this.consoleReporter = consoleReporter;
        this.jsonReporter = jsonReporter;
    }

    @Override
    public Integer call() {
        try {
            ScanResult result = ruleEngine.scan(path);
            String rendered = switch (format) {
                case CONSOLE -> consoleReporter.render(result);
                case JSON -> jsonReporter.render(result);
            };
            spec.commandLine().getOut().println(rendered);
            return result.hasFailures() ? 1 : 0;
        } catch (IllegalArgumentException | IOException exception) {
            spec.commandLine().getErr().println("repo-doctor: " + exception.getMessage());
            return 2;
        }
    }
}
