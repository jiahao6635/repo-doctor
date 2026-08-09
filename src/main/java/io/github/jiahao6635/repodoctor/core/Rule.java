package io.github.jiahao6635.repodoctor.core;

import java.util.List;

public interface Rule {
    String id();

    List<Finding> evaluate(RepositoryContext repository) throws Exception;
}
