package com.core.querybuilder.Compilers;

import java.util.HashMap;
import java.util.Map;
import com.core.querybuilder.Clauses.ConditionClause.BasicDateCondition;
import com.core.querybuilder.Query.SqlResult;

public class SqliteCompiler extends Compiler {
    public SqliteCompiler() {
        openingIdentifier = "\"";
        closingIdentifier = "\"";
        lastId = "select last_insert_rowid() as id";
        supportsFilterClause = true;
    }

    @Override
    public String getEngineCode() {
        return EngineCodes.SQLITE;
    }

    @Override
    public String compileTrue() {
        return "1";
    }

    @Override
    public String compileFalse() {
        return "0";
    }

    @Override
    public String compileLimit(SqlResult ctx) {
        String engineCode = getEngineCode();
        int limit = ctx.getQuery().getLimit(engineCode);
        long offset = ctx.getQuery().getOffset(engineCode);
        if (limit == 0 && offset > 0) {
            ctx.getBindings().add(offset);
            return "LIMIT -1 OFFSET " + parameterPlaceholder;
        }
        return super.compileLimit(ctx);
    }

    @Override
    protected String compileBasicDateCondition(SqlResult ctx, BasicDateCondition condition) {
        String column = wrap(condition.getColumn());
        String value = parameter(ctx, condition.getValue());

        Map<String, String> formatMap = new HashMap<>();
        formatMap.put("date", "%Y-%m-%d");
        formatMap.put("time", "%H:%M:%S");
        formatMap.put("year", "%Y");
        formatMap.put("month", "%m");
        formatMap.put("day", "%d");
        formatMap.put("hour", "%H");
        formatMap.put("minute", "%M");

        if (!formatMap.containsKey(condition.getPart())) {
            return column + " " + condition.getOperator() + " " + value;
        }

        String sql = "strftime('" + formatMap.get(condition.getPart()) + "', " + column +
                ") " + condition.getOperator() + " cast(" + value + " as text)";

        if (condition.isNot()) {
            return "NOT (" + sql + ")";
        }

        return sql;
    }
}