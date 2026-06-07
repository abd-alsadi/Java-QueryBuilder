package com.core.querybuilder.Compilers;

import com.core.querybuilder.Clauses.ConditionClause.BasicDateCondition;
import com.core.querybuilder.Clauses.InsertClause.AbstractInsertClause;
import com.core.querybuilder.Query.Query;
import com.core.querybuilder.Query.SqlResult;

import java.util.List;

public class FirebirdCompiler extends Compiler {
    public FirebirdCompiler() {
        super();
    }

    @Override
    public String getEngineCode() {
        return EngineCodes.FIREBIRD;
    }

    @Override
    protected String getSingleRowDummyTableName() {
        return "RDB$DATABASE";
    }


    @Override
    protected SqlResult compileInsertQuery(Query query) {
        String engineCode = getEngineCode();
        SqlResult ctx = super.compileInsertQuery(query);

        List<AbstractInsertClause> inserts = ctx.getQuery().getComponents( "insert",
                engineCode);

        if (inserts.size() > 1) {
            ctx.setRawSql(ctx.getRawSql().replaceAll("\\)\\s+VALUES\\s+\\(", ") SELECT "));
            ctx.setRawSql(ctx.getRawSql().replaceAll("\\)\\,\\s*\\(", " FROM RDB$DATABASE UNION ALL SELECT "));
            ctx.setRawSql(ctx.getRawSql().replaceAll("\\)$", " FROM RDB$DATABASE"));
        }

        return ctx;
    }

    @Override
    public String compileLimit(SqlResult ctx) {
        String engineCode = getEngineCode();
        int limit = ctx.getQuery().getLimit(engineCode);
        long offset = ctx.getQuery().getOffset(engineCode);

        if (limit > 0 && offset > 0) {
            ctx.getBindings().add(offset + 1);
            ctx.getBindings().add(limit + offset);

            return "ROWS " + parameterPlaceholder + " TO " + parameterPlaceholder;
        }

        return null;
    }

    @Override
    protected String compileColumns(SqlResult ctx) {
        String engineCode = getEngineCode();
        String compiled = super.compileColumns(ctx);

        int limit = ctx.getQuery().getLimit(engineCode);
        long offset = ctx.getQuery().getOffset(engineCode);

        if (limit > 0 && offset == 0) {
            ctx.getBindings().add(0, limit);

            ctx.getQuery().clearComponent("limit");

            return "SELECT FIRST " + parameterPlaceholder + compiled.substring(6);
        } else if (limit == 0 && offset > 0) {
            ctx.getBindings().add(0, offset);

            ctx.getQuery().clearComponent("offset");

            return "SELECT SKIP " + parameterPlaceholder + compiled.substring(6);
        }

        return compiled;
    }

    @Override
    protected String compileBasicDateCondition(SqlResult ctx, BasicDateCondition condition) {
        String column = wrap(condition.getColumn());

        String left;

        if ("time".equals(condition.getPart())) {
            left = "CAST(" + column + " as TIME)";
        } else if ("date".equals(condition.getPart())) {
            left = "CAST(" + column + " as DATE)";
        } else {
            left = "EXTRACT(" + condition.getPart().toUpperCase() + " FROM " + column + ")";
        }

        String sql = left + " " + condition.getOperator() + " " + parameter(ctx, condition.getValue());

        if (condition.isNot()) {
            return "NOT (" + sql + ")";
        }

        return sql;
    }

    @Override
    public String wrapValue(String value) {
        return super.wrapValue(value).toUpperCase();
    }

    @Override
    public String compileTrue() {
        return "1";
    }

    @Override
    public String compileFalse() {
        return "0";
    }
}