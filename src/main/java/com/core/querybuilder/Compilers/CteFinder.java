package com.core.querybuilder.Compilers;

import com.core.querybuilder.Clauses.FromClause.AbstractFrom;
import com.core.querybuilder.Clauses.FromClause.QueryFromClause;
import com.core.querybuilder.Query.Query;

import java.util.*;

public class CteFinder {
    private final Query query;
    private final String engineCode;
    private Set<String> namesOfPreviousCtes;
    private List<AbstractFrom> orderedCteList;

    public CteFinder(Query query, String engineCode) {
        this.query = query;
        this.engineCode = engineCode;
    }

    public List<AbstractFrom> find() {
        if (orderedCteList != null) return orderedCteList;
        namesOfPreviousCtes = new HashSet<>();
        orderedCteList = findInternal(query);
        namesOfPreviousCtes = null;
        return orderedCteList;
    }

    private List<AbstractFrom> findInternal(Query queryToSearch) {
        List<AbstractFrom> cteList = queryToSearch.getComponents("cte", engineCode);
        List<AbstractFrom> resultList = new ArrayList<>();
        for (AbstractFrom cte : cteList) {
            if (namesOfPreviousCtes.contains(cte.getAlias())) continue;
            namesOfPreviousCtes.add(cte.getAlias());
            resultList.add(cte);
            if (cte instanceof QueryFromClause) {
                resultList.addAll(0, findInternal(((QueryFromClause) cte).getQuery()));
            }
        }
        return resultList;
    }
}