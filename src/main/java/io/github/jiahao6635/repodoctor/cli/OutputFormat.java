package io.github.jiahao6635.repodoctor.cli;

import picocli.CommandLine;

import java.util.Locale;

public enum OutputFormat {
    CONSOLE,
    JSON;

    public static final class Converter implements CommandLine.ITypeConverter<OutputFormat> {
        @Override
        public OutputFormat convert(String value) {
            try {
                return OutputFormat.valueOf(value.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                throw new CommandLine.TypeConversionException("expected one of: console, json");
            }
        }
    }
}
