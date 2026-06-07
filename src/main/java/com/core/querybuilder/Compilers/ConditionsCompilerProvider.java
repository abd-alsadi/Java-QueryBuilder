package com.core.querybuilder.Compilers;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.core.querybuilder.Query.SqlResult;

public class ConditionsCompilerProvider {
    private final Class<?> compilerType;
    private final Map<String, Method> methodsCache = new ConcurrentHashMap<>();

    public ConditionsCompilerProvider(Compiler compiler) {
        this.compilerType = compiler.getClass();
    }

    public Method getMethodInfo(Class<?> clauseType, String methodName) {
        String cacheKey = methodName + "::" + clauseType.getName();
        return methodsCache.computeIfAbsent(cacheKey, k -> findMethodInfo(clauseType, methodName));
    }

    private Method findMethodInfo(Class<?> clauseType, String methodName) {
        try {
            var parentCompiler = compilerType.getSuperclass();
            try {
                Method method = compilerType.getDeclaredMethod(methodName, SqlResult.class, clauseType);
                method.setAccessible(true);
                return method;
            } catch (Exception e) {
                Method method = parentCompiler.getDeclaredMethod(methodName, SqlResult.class, clauseType);
                method.setAccessible(true);
                return method;
            }
        } catch (NoSuchMethodException e) {
            throw new RuntimeException("Failed to locate a compiler for '" + methodName + "'", e);
        }
    }
}