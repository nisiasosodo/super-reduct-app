package com.djarosz.superreductapp.algorithm;

import com.djarosz.superreductapp.algorithm.GreedySuperReductSolver.SuperReductResult;
import com.djarosz.superreductapp.domain.DecisionTable;

import java.util.*;

public class DistributedExperimentService {

    private final GreedySuperReductSolver solver;

    public DistributedExperimentService(GreedySuperReductSolver solver) {
        this.solver = solver;
    }

    public record SubtableReductSummary(
            int subtableIndex,              // 1..n
            String subtableName,
            int rowCount,
            SuperReductResult localReduct
    ) {}

    public record ExperimentComparisonResult(
            int subtableCount,
            List<SubtableReductSummary> localResults,
            SuperReductResult sharedReduct,
            int sharedReductCardinality,        // |P|
            int localReductsSumCardinality,     // suma |P_j| dla j = 1..n
            List<String> localReductsUnion,     // unia mnogościowa U P_j posortowana wg indeksu f_i
            int localReductsUnionCardinality,   // |U P_j|
            boolean sharedSmallerThanSum,       // |P| < suma |P_j|
            boolean sharedSmallerOrEqualUnion,  // |P| <= |U P_j|
            double executionTimeMillis
    ) {}

    public ExperimentComparisonResult runExperiment(List<DecisionTable> subtables) {
        if (subtables == null || subtables.isEmpty()) {
            throw new IllegalArgumentException("Lista podtablic nie może być pusta.");
        }

        long startTime = System.nanoTime();

        List<String> allAttributeCodes = subtables.get(0).attributeCodes();
        List<SubtableReductSummary> localResults = new ArrayList<>(subtables.size());

        // Zbiór indeksów 1-based wszystkich atrybutów występujących w lokalnych reduktach (TreeSet sortuje rosnąco)
        Set<Integer> unionIndices = new TreeSet<>();
        int sumOfLocalCardinalities = 0;

        // 1. Wyznaczenie lokalnych super-reduktów P_1, ..., P_n dla każdej podtablicy osobno
        for (int j = 0; j < subtables.size(); j++) {
            DecisionTable subtable = subtables.get(j);
            SuperReductResult local = solver.induceForSingleTable(subtable);

            localResults.add(new SubtableReductSummary(
                    j + 1,
                    subtable.name(),
                    subtable.rowCount(),
                    local
            ));

            sumOfLocalCardinalities += local.cardinality();
            unionIndices.addAll(local.attributeIndices());
        }

        // 2. Wyznaczenie wspólnego super-reduktu P (shared test) dla całej tablicy rozproszonej D
        SuperReductResult shared = solver.induceForDistributedTable(subtables);

        // Odtworzenie kodów atrybutów dla unii lokalnych reduktów w kolejności indeksów f_1, f_2, ...
        List<String> unionAttributes = unionIndices.stream()
                .map(idx -> allAttributeCodes.get(idx - 1))
                .toList();

        double executionTimeMillis = (System.nanoTime() - startTime) / 1_000_000.0;

        int sharedCard = shared.cardinality();
        int unionCard = unionAttributes.size();

        return new ExperimentComparisonResult(
                subtables.size(),
                localResults,
                shared,
                sharedCard,
                sumOfLocalCardinalities,
                unionAttributes,
                unionCard,
                sharedCard < sumOfLocalCardinalities,
                sharedCard <= unionCard,
                executionTimeMillis
        );
    }
}