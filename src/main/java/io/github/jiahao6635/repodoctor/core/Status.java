package io.github.jiahao6635.repodoctor.core;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum Status {
    PASS,
    WARN,
    FAIL,
    SKIP,
    ERROR;

    @JsonValue
    public String jsonValue() {
        return name().toLowerCase(Locale.ROOT);
    }

    @JsonCreator
    public static Status fromJson(String value) {
        return valueOf(value.toUpperCase(Locale.ROOT));
    }
}
