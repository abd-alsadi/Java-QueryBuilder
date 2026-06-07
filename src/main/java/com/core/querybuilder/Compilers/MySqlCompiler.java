package com.core.querybuilder.Compilers;

import com.core.querybuilder.Query.SqlResult;

public class MySqlCompiler extends Compiler {
    public MySqlCompiler() {
        openingIdentifier = "`";
        closingIdentifier = "`";
        lastId = "SELECT last_insert_id() as Id";
    }

    @Override
    public String getEngineCode() {
        return EngineCodes.MYSQL;
    }

    @Override
    public String compileLimit(SqlResult ctx) {
        String engineCode = getEngineCode();
        int limit = ctx.getQuery().getLimit(engineCode);
        long offset = ctx.getQuery().getOffset(engineCode);
        if (offset == 0 && limit == 0) return null;
        if (offset == 0) {
            ctx.getBindings().add(limit);
            return "LIMIT " + parameterPlaceholder;
        }
        if (limit == 0) {
            ctx.getBindings().add(offset);
            return "LIMIT 18446744073709551615 OFFSET " + parameterPlaceholder;
        }
        ctx.getBindings().add(limit);
        ctx.getBindings().add(offset);
        return "LIMIT " + parameterPlaceholder + " OFFSET " + parameterPlaceholder;
    }
}