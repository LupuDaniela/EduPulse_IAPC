package com.therapypulse.retrievalpre.filter;

import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder.Op;

public class FilterExpressionMapper {

    public Filter.Expression toExpression(MetadataFilter filter) {
        FilterExpressionBuilder b = new FilterExpressionBuilder();
        Op combined = null;
        for (FilterClause clause : filter.clauses()) {
            Op next = toOp(b, clause);
            if (combined == null) {
                combined = next;
            } else if (filter.logic() == LogicalOperator.AND) {
                combined = b.and(combined, next);
            } else {
                combined = b.or(combined, next);
            }
        }
        return combined.build();
    }

    private Op toOp(FilterExpressionBuilder b, FilterClause clause) {
        String key = clause.field();
        return switch (clause.operator()) {
            case EQ -> b.eq(key, clause.value());
            case NE -> b.ne(key, clause.value());
            case GT -> b.gt(key, clause.value());
            case GTE -> b.gte(key, clause.value());
            case LT -> b.lt(key, clause.value());
            case LTE -> b.lte(key, clause.value());
            case IN -> b.in(key, clause.values());
            case NIN -> b.nin(key, clause.values());
        };
    }
}