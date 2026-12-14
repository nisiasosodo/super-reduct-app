package com.djarosz.superreductapp.algorithm;

import com.djarosz.superreductapp.domain.DataRow;
import com.djarosz.superreductapp.domain.DecisionTable;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GreedySuperReductSolverTest {

    private final GreedySuperReductSolver solver = new GreedySuperReductSolver();
    private final DistributedExperimentService experimentService = new DistributedExperimentService(solver);

    @Test
    void shouldReturnEmptyReductForDegenerateTable() {
        DecisionTable degenerate = new DecisionTable(
                "D_deg",
                List.of("f_1", "f_2", "f_3"),
                List.of("a", "b", "c"),
                "d",
                List.of(
                        new DataRow(0, List.of("1", "2", "3"), "tak"),
                        new DataRow(1, List.of("2", "2", "1"), "tak")
                )
        );

        var result = solver.induceForSingleTable(degenerate);

        assertEquals(0, result.totalPairsCount());
        assertTrue(result.attributes().isEmpty());
        assertTrue(result.steps().isEmpty());
    }

    @Test
    void shouldThrowIllegalStateExceptionForInconsistentTable() {
        DecisionTable inconsistent = new DecisionTable(
                "D_inc",
                List.of("f_1", "f_2"),
                List.of("a", "b"),
                "d",
                List.of(
                        new DataRow(0, List.of("1", "1"), "0"),
                        new DataRow(1, List.of("1", "1"), "1") // identyczne warunki, inna decyzja
                )
        );

        assertThrows(IllegalStateException.class, () -> solver.induceForSingleTable(inconsistent));
    }

    @Test
    void shouldInduceSmallerSharedReductThanSumOfLocalReducts() {
        List<String> codes = List.of("f_1", "f_2", "f_3", "f_4");
        List<String> headers = List.of("a1", "a2", "a3", "a4");

        // Podtablica D_1: f_1 rozróżnia wszystkie pary (redukt lokalny: {f_1})
        DecisionTable d1 = new DecisionTable("D_1", codes, headers, "d", List.of(
                new DataRow(0, List.of("1", "0", "1", "0"), "A"),
                new DataRow(1, List.of("2", "0", "2", "0"), "B")
        ));

        // Podtablica D_2: f_2 rozróżnia wszystkie pary (redukt lokalny: {f_2}),
        // ale w D_1 i D_2 łącznie f_3 rozróżnia wszystko jednym atrybutem
        DecisionTable d2 = new DecisionTable("D_2", codes, headers, "d", List.of(
                new DataRow(2, List.of("0", "1", "1", "0"), "A"),
                new DataRow(3, List.of("0", "2", "2", "0"), "B")
        ));

        var exp = experimentService.runExperiment(List.of(d1, d2));

        // Lokalne redukty: P_1 = [f_1], P_2 = [f_2] -> suma = 2, unia = [f_1, f_2] (moc 2)
        assertEquals(2, exp.localReductsSumCardinality());
        assertEquals(List.of("f_1", "f_2"), exp.localReductsUnion());

        // Wspólny redukt dla D = (D_1, D_2): f_3 rozróżnia oba zbiory -> moc = 1
        assertEquals(List.of("f_3"), exp.sharedReduct().attributes());
        assertEquals(1, exp.sharedReductCardinality());
        assertTrue(exp.sharedSmallerThanSum());
    }

    @Test
    void shouldInduceExpectedLocalAndSharedSuperReductsForThesisExample() {
        List<String> codes = List.of("f_1", "f_2", "f_3", "f_4");
        List<String> headers = List.of("f_1", "f_2", "f_3", "f_4");

        // Tabela 3.2: Podtablica D_1 (5 obiektów)
        DecisionTable d1 = new DecisionTable("D_1", codes, headers, "d", List.of(
                new DataRow(0, List.of("1", "1", "0", "1"), "0"), // x_1
                new DataRow(1, List.of("1", "0", "0", "1"), "2"), // x_2
                new DataRow(2, List.of("1", "1", "1", "1"), "1"), // x_3
                new DataRow(3, List.of("0", "1", "0", "1"), "1"), // x_4
                new DataRow(4, List.of("0", "1", "1", "1"), "0")  // x_5
        ));

        // Tabela 3.3: Podtablica D_2 (4 obiekty)
        DecisionTable d2 = new DecisionTable("D_2", codes, headers, "d", List.of(
                new DataRow(0, List.of("1", "1", "0", "0"), "1"), // x_1
                new DataRow(1, List.of("1", "0", "0", "1"), "2"), // x_2
                new DataRow(2, List.of("0", "0", "0", "0"), "0"), // x_3
                new DataRow(3, List.of("1", "1", "1", "0"), "1")  // x_4
        ));

        var exp = experimentService.runExperiment(List.of(d1, d2));

        // 1. Lokalny super-redukt P_1 dla D_1
        var resD1 = exp.localResults().get(0);
        assertEquals(8, resD1.localReduct().totalPairsCount());
        assertEquals(List.of("f_1", "f_3", "f_2"), resD1.localReduct().attributes());
        assertEquals(3, resD1.localReduct().cardinality());

        // 2. Lokalny super-redukt P_2 dla D_2
        var resD2 = exp.localResults().get(1);
        assertEquals(5, resD2.localReduct().totalPairsCount());
        assertEquals(List.of("f_2", "f_1"), resD2.localReduct().attributes());
        assertEquals(2, resD2.localReduct().cardinality());

        // 3. Wspólny super-redukt P (shared test) dla D = (D_1, D_2)
        assertEquals(13, exp.sharedReduct().totalPairsCount());
        assertEquals(List.of("f_2", "f_1", "f_3"), exp.sharedReduct().attributes());
        assertEquals(3, exp.sharedReductCardinality());

        // 4. Porównanie z unią i sumą lokalnych super-reduktów
        assertEquals(List.of("f_1", "f_2", "f_3"), exp.localReductsUnion());
        assertEquals(3, exp.localReductsUnionCardinality());
        assertEquals(5, exp.localReductsSumCardinality());
        assertTrue(exp.sharedSmallerThanSum());
        assertTrue(exp.sharedSmallerOrEqualUnion());
    }
}