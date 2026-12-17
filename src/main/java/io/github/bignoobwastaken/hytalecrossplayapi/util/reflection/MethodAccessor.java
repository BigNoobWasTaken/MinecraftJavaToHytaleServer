package io.github.bignoobwastaken.hytalecrossplayapi.util.reflection;

public interface MethodAccessor {
    Object invoke(Object target, Object... args);
    boolean hasMethod(Object target);
}
