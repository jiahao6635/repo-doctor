package io.github.jiahao6635.repodoctor;

import io.github.jiahao6635.repodoctor.cli.CheckCommand;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.IVersionProvider;
import picocli.CommandLine.Spec;
import picocli.CommandLine.Model.CommandSpec;

@Command(
        name = "repo-doctor",
        description = "Evidence-first diagnostics for repositories that will not run.",
        mixinStandardHelpOptions = true,
        versionProvider = RepoDoctor.VersionProvider.class,
        subcommands = CheckCommand.class
)
public final class RepoDoctor implements Runnable {
    @Spec
    private CommandSpec spec;

    @Override
    public void run() {
        spec.commandLine().usage(spec.commandLine().getOut());
    }

    public static CommandLine commandLine() {
        return new CommandLine(new RepoDoctor());
    }

    public static int execute(String... args) {
        return commandLine().execute(args);
    }

    public static void main(String[] args) {
        System.exit(execute(args));
    }

    public static final class VersionProvider implements IVersionProvider {
        @Override
        public String[] getVersion() {
            return new String[]{"repo-doctor " + BuildInfo.version()};
        }
    }
}
