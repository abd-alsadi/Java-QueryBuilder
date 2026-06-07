package com.core.querybuilder.Clauses.ConditionClause;

import com.core.querybuilder.Clauses.AbstractClause;

public class BasicStringCondition extends BasicCondition {
    private boolean caseSensitive = false;
    private String escapeCharacter = null;

    public boolean isCaseSensitive() {
        return caseSensitive;
    }

    public void setCaseSensitive(boolean caseSensitive) {
        this.caseSensitive = caseSensitive;
    }

    public String getEscapeCharacter() {
        return escapeCharacter;
    }

    public void setEscapeCharacter(String escapeCharacter) {
        if (escapeCharacter == null || escapeCharacter.trim().isEmpty()) {
            this.escapeCharacter = null;
        } else if (escapeCharacter.length() > 1) {
            throw new IllegalArgumentException("The EscapeCharacter can only contain a single character!");
        } else {
            this.escapeCharacter = escapeCharacter;
        }
    }

    @Override
    public AbstractClause clone() {
        BasicStringCondition clone = new BasicStringCondition();
        clone.setEngine(getEngine());
        clone.setColumn(getColumn());
        clone.setOperator(getOperator());
        clone.setValue(getValue());
        clone.setOr(isOr());
        clone.setNot(isNot());
        clone.setCaseSensitive(caseSensitive);
        clone.setEscapeCharacter(escapeCharacter);
        clone.setComponent(getComponent());
        return clone;
    }
}
