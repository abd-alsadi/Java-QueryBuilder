package com.core.querybuilder.Compilers;

import java.util.Arrays;
import com.core.querybuilder.Clauses.ConditionClause.BasicDateCondition;
import com.core.querybuilder.Clauses.ConditionClause.BasicStringCondition;
import com.core.querybuilder.Query.SqlResult;
import com.core.querybuilder.Query.UnsafeLiteral;

public class PostgresCompiler extends Compiler {
    public PostgresCompiler() {
        lastId = "SELECT lastval() AS id";
        supportsFilterClause = true;
    }

    @Override
    public String getEngineCode() {
        return EngineCodes.POSTGRESQL;
    }

    @Override
    protected String compileBasicStringCondition(SqlResult ctx, BasicStringCondition x) {
        String column = wrap(x.getColumn());

        Object resolvedValue = resolve(ctx, x.getValue());
        if (!(resolvedValue instanceof String)) {
            throw new IllegalArgumentException("Expecting a non nullable string");
        }
        String value = (String) resolvedValue;

        String method = x.getOperator();

        if (Arrays.asList("starts", "ends", "contains", "like", "ilike").contains(x.getOperator())) {
            method = x.isCaseSensitive() ? "LIKE" : "ILIKE";

            switch (x.getOperator()) {
                case "starts":
                    value = value + "%";
                    break;
                case "ends":
                    value = "%" + value;
                    break;
                case "contains":
                    value = "%" + value + "%";
                    break;
            }
        }

        String sql;

        if (x.getValue() instanceof UnsafeLiteral) {
            sql = column + " " + checkOperator(method) + " " + value;
        } else {
            sql = column + " " + checkOperator(method) + " " + parameter(ctx, value);
        }

        if (x.getEscapeCharacter() != null && !x.getEscapeCharacter().isEmpty()) {
            sql = sql + " ESCAPE '" + x.getEscapeCharacter() + "'";
        }

        return x.isNot() ? "NOT (" + sql + ")" : sql;
    }

    @Override
    protected String compileBasicDateCondition(SqlResult ctx, BasicDateCondition condition) {
        String column = wrap(condition.getColumn());

        String left;

        if ("time".equals(condition.getPart())) {
            left = column + "::time";
        } else if ("date".equals(condition.getPart())) {
            left = column + "::date";
        } else {
            left = "DATE_PART('" + condition.getPart().toUpperCase() + "', " + column + ")";
        }

        String sql = left + " " + condition.getOperator() + " " + parameter(ctx, condition.getValue());

        if (condition.isNot()) {
            return "NOT (" + sql + ")";
        }

        return sql;
    }
}