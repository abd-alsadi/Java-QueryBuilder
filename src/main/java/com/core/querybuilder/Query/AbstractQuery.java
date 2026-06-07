package com.core.querybuilder.Query;

public abstract class AbstractQuery {
    protected AbstractQuery parent;

    public AbstractQuery getParent() {
        return parent;
    }

    // public void setParent(AbstractQuery parent) {
    //     this.parent = parent;
    // }
}