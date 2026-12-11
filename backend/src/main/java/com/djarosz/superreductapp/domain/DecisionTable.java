package com.djarosz.superreductapp.domain;
import java.util.List;

public record DecisionTable(
        String name,
        List<String> attributeCodes,     // f_1, f_2, ..., f_m
        List<String> originalHeaders,    // oryginalne nagłówki z CSV
        String decisionHeader,
        List<DataRow> rows
) {
    public int attributeCount() {
        return attributeCodes.size();
    }

    public int rowCount() {
        return rows.size();
    }

    public boolean isDegenerate() {
        if (rows.isEmpty()) {
            return true;
        }
        String firstDecision = rows.get(0).decision();
        return rows.stream().allMatch(r -> r.decision().equals(firstDecision));
    }
}