package com.core.querybuilder.Compilers;

import java.util.Collections;
import java.util.stream.Collectors;

import com.core.querybuilder.Clauses.ConditionClause.BasicDateCondition;
import com.core.querybuilder.Clauses.FromClause.AdHocTableFromClause;
import com.core.querybuilder.Query.Query;
import com.core.querybuilder.Query.SqlResult;

public class SqlServerCompiler extends Compiler {
    private boolean useLegacyPagination = false;

    public SqlServerCompiler() {
        openingIdentifier = "[";
        closingIdentifier = "]";
        lastId = "SELECT scope_identity() as Id";
    }

    @Override
    public String getEngineCode() {
        return EngineCodes.SQLSERVER;
    }

    public boolean isUseLegacyPagination() {
        return useLegacyPagination;
    }

    public void setUseLegacyPagination(boolean useLegacyPagination) {
        this.useLegacyPagination = useLegacyPagination;
    }

    @Override
    protected SqlResult compileSelectQuery(Query query) {
        String engineCode = getEngineCode();
        if (!useLegacyPagination || !query.hasOffset(engineCode)) {
            return super.compileSelectQuery(query);
        }

        query = query.clone();

        SqlResult ctx = new SqlResult(parameterPlaceholder, escapeCharacter);
        ctx.setQuery(query);

        int limit = query.getLimit(engineCode);
        long offset = query.getOffset(engineCode);

        if (!query.hasComponent("select")) {
            query.select("*");
        }

        String order = compileOrders(ctx);
        if (order == null) {
            order = "ORDER BY (SELECT 0)";
        }

        query.selectRaw("ROW_NUMBER() OVER (" + order + ") AS [row_num]", ctx.getBindings().toArray());

        query.clearComponent("order");

        SqlResult result = super.compileSelectQuery(query);

        if (limit == 0) {
            result.setRawSql("SELECT * FROM (" + result.getRawSql() + ") AS [results_wrapper] WHERE [row_num] >= "
                    + parameterPlaceholder);
            result.getBindings().add(offset + 1);
        } else {
            result.setRawSql("SELECT * FROM (" + result.getRawSql() + ") AS [results_wrapper] WHERE [row_num] BETWEEN "
                    + parameterPlaceholder + " AND " + parameterPlaceholder);
            result.getBindings().add(offset + 1);
            result.getBindings().add(limit + offset);
        }

        return result;
    }

    @Override
    protected String compileColumns(SqlResult ctx) {
        String engineCode = getEngineCode();
        String compiled = super.compileColumns(ctx);

        if (!useLegacyPagination) {
            return compiled;
        }

        // If there is a limit on the query, but not an offset, we will add the top
        // clause to the query, which serves as a "limit" type clause within the
        // SQL Server system similar to the limit keywords available in MySQL.
        int limit = ctx.getQuery().getLimit(engineCode);
        long offset = ctx.getQuery().getOffset(engineCode);

        if (limit > 0 && offset == 0) {
            // top bindings should be inserted first
            ctx.getBindings().add(0, limit);

            ctx.getQuery().clearComponent("limit");

            // handle distinct
            if (compiled.startsWith("SELECT DISTINCT")) {
                return "SELECT DISTINCT TOP (" + parameterPlaceholder + ")" + compiled.substring(15);
            }

            return "SELECT TOP (" + parameterPlaceholder + ")" + compiled.substring(6);
        }

        return compiled;
    }

    @Override
    public String compileLimit(SqlResult ctx) {
        String engineCode = getEngineCode();
        if (useLegacyPagination) {
            // in legacy versions of Sql Server, limit is handled by TOP
            // and ROW_NUMBER techniques
            return null;
        }

        int limit = ctx.getQuery().getLimit(engineCode);
        long offset = ctx.getQuery().getOffset(engineCode);

        if (limit == 0 && offset == 0) {
            return null;
        }

        String safeOrder = "";
        if (!ctx.getQuery().hasComponent("order")) {
            safeOrder = "ORDER BY (SELECT 0) ";
        }

        if (limit == 0) {
            ctx.getBindings().add(offset);
            return safeOrder + "OFFSET " + parameterPlaceholder + " ROWS";
        }

        ctx.getBindings().add(offset);
        ctx.getBindings().add(limit);

        return safeOrder + "OFFSET " + parameterPlaceholder + " ROWS FETCH NEXT " + parameterPlaceholder + " ROWS ONLY";
    }

    @Override
    public String compileRandom(String seed) {
        return "NEWID()";
    }

    @Override
    public String compileTrue() {
        return "cast(1 as bit)";
    }

    @Override
    public String compileFalse() {
        return "cast(0 as bit)";
    }

    @Override
    protected String compileBasicDateCondition(SqlResult ctx, BasicDateCondition condition) {
        String column = wrap(condition.getColumn());
        String part = condition.getPart().toUpperCase();

        String left;

        if ("TIME".equals(part) || "DATE".equals(part)) {
            left = "CAST(" + column + " AS " + part + ")";
        } else {
            left = "DATEPART(" + part + ", " + column + ")";
        }

        String sql = left + " " + condition.getOperator() + " " + parameter(ctx, condition.getValue());

        if (condition.isNot()) {
            return "NOT (" + sql + ")";
        }

        return sql;
    }

    @Override
    protected SqlResult compileAdHocQuery(AdHocTableFromClause adHoc) {
        SqlResult ctx = new SqlResult(parameterPlaceholder, escapeCharacter);

        String colNames = String.join(", ", adHoc.getColumns().stream()
                .map(this::wrap)
                .collect(Collectors.toList()));

        String valueRow = String.join(", ", Collections.nCopies(adHoc.getColumns().size(), parameterPlaceholder));
        String valueRows = String.join(", ",
                Collections.nCopies(adHoc.getValues().size() / adHoc.getColumns().size(), "(" + valueRow + ")"));
        String sql = "SELECT " + colNames + " FROM (VALUES " + valueRows + ") AS tbl (" + colNames + ")";

        ctx.setRawSql(sql);
        ctx.setBindings(adHoc.getValues());

        return ctx;
    }
}