package com.therapypulse.retrievalpre.filter;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.filter.Filter;

class FilterExpressionMapperTest {

    private final FilterParser parser = new FilterParser();
    private final FilterExpressionMapper mapper = new FilterExpressionMapper();

    private Filter.Expression map(String logic, String... clauses) {
        return mapper.toExpression(parser.parse(List.of(clauses), logic).orElseThrow());
    }

    @Test
    void mapsSingleEquality() {
        Filter.Expression expression = map(null, "source_type:eq:PDF");
        assertThat(expression.type()).isEqualTo(Filter.ExpressionType.EQ);
        assertThat(((Filter.Key) expression.left()).key()).isEqualTo("source_type");
        assertThat(((Filter.Value) expression.right()).value()).isEqualTo("PDF");
    }

    @Test
    void mapsAndOfTwoClauses() {
        Filter.Expression expression = map("and", "source_type:eq:PDF", "page:gte:10");
        assertThat(expression.type()).isEqualTo(Filter.ExpressionType.AND);
        Filter.Expression right = (Filter.Expression) expression.right();
        assertThat(right.type()).isEqualTo(Filter.ExpressionType.GTE);
        assertThat(((Filter.Value) right.right()).value()).isEqualTo(10);
    }

    @Test
    void mapsOrOfTwoClauses() {
        assertThat(map("or", "version:eq:1", "version:eq:2").type()).isEqualTo(Filter.ExpressionType.OR);
    }

    @Test
    void mapsInWithAllValues() {
        Filter.Expression expression = map(null, "source_type:in:PDF|HTML");
        assertThat(expression.type()).isEqualTo(Filter.ExpressionType.IN);
        Object values = ((Filter.Value) expression.right()).value();
        assertThat(values).isEqualTo(List.of("PDF", "HTML"));
    }
}