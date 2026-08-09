package io.github.jiahao6635.repodoctor.output;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import io.github.jiahao6635.repodoctor.core.ScanResult;
import io.github.jiahao6635.repodoctor.security.Redactor;

import java.util.Objects;

public final class JsonReporter {
    private final ObjectMapper objectMapper;
    private final Redactor redactor;

    public JsonReporter() {
        this(new ObjectMapper(), new Redactor());
    }

    JsonReporter(ObjectMapper objectMapper, Redactor redactor) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper")
                .setSerializationInclusion(JsonInclude.Include.NON_NULL)
                .enable(SerializationFeature.INDENT_OUTPUT);
        this.redactor = Objects.requireNonNull(redactor, "redactor");
    }

    public String render(ScanResult result) {
        try {
            return objectMapper.writeValueAsString(redactor.redact(result));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("could not serialize scan result", exception);
        }
    }
}
