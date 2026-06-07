package com.core.querybuilder.Clauses.JoinClause;

import java.util.function.Function;

import com.core.querybuilder.Clauses.AbstractClause;

public class DeepJoin extends AbstractJoin {
    private String type;
    private String expression;
    private String sourceKeySuffix;
    private String targetKey;
    private Function<String, String> sourceKeyGenerator;
    private Function<String, String> targetKeyGenerator;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getExpression() {
        return expression;
    }

    public void setExpression(String expression) {
        this.expression = expression;
    }

    public String getSourceKeySuffix() {
        return sourceKeySuffix;
    }

    public void setSourceKeySuffix(String sourceKeySuffix) {
        this.sourceKeySuffix = sourceKeySuffix;
    }

    public String getTargetKey() {
        return targetKey;
    }

    public void setTargetKey(String targetKey) {
        this.targetKey = targetKey;
    }

    public Function<String, String> getSourceKeyGenerator() {
        return sourceKeyGenerator;
    }

    public void setSourceKeyGenerator(Function<String, String> sourceKeyGenerator) {
        this.sourceKeyGenerator = sourceKeyGenerator;
    }

    public Function<String, String> getTargetKeyGenerator() {
        return targetKeyGenerator;
    }

    public void setTargetKeyGenerator(Function<String, String> targetKeyGenerator) {
        this.targetKeyGenerator = targetKeyGenerator;
    }

    @Override
    public AbstractClause clone() {
        DeepJoin clone = new DeepJoin();
        clone.setEngine(getEngine());
        clone.setComponent(getComponent());
        clone.setType(type);
        clone.setExpression(expression);
        clone.setSourceKeySuffix(sourceKeySuffix);
        clone.setTargetKey(targetKey);
        clone.setSourceKeyGenerator(sourceKeyGenerator);
        clone.setTargetKeyGenerator(targetKeyGenerator);
        return clone;
    }
}