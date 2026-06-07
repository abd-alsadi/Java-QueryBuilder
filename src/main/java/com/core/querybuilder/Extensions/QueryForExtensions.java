package com.core.querybuilder.Extensions;

import com.core.querybuilder.Compilers.EngineCodes;
import com.core.querybuilder.Query.Query;

import java.util.function.Function;

public final class QueryForExtensions {
    private QueryForExtensions() {}

    public static Query forFirebird(Query query, Function<Query, Query> fn) {
        return query.forEngine(EngineCodes.FIREBIRD, fn);
    }

    public static Query forMySql(Query query, Function<Query, Query> fn) {
        return query.forEngine(EngineCodes.MYSQL, fn);
    }

    public static Query forOracle(Query query, Function<Query, Query> fn) {
        return query.forEngine(EngineCodes.ORACLE, fn);
    }

    public static Query forPostgreSql(Query query, Function<Query, Query> fn) {
        return query.forEngine(EngineCodes.POSTGRESQL, fn);
    }

    public static Query forSqlite(Query query, Function<Query, Query> fn) {
        return query.forEngine(EngineCodes.SQLITE, fn);
    }

    public static Query forSqlServer(Query query, Function<Query, Query> fn) {
        return query.forEngine(EngineCodes.SQLSERVER, fn);
    }
}