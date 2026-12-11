package com.djarosz.superreductapp.algorithm;

import com.djarosz.superreductapp.domain.DataRow;
import com.djarosz.superreductapp.domain.DecisionTable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GreedySuperReductSolver {

    public record InductionStep(
            String attributeCode,
            int attributeIndex,       // 1-based (np. 1 dla f_1)
            int newlySeparatedPairs,
            int remainingPairs
    ) {}

    public record SuperReductResult(
            List<String> attributes,          // kolejność zachłanna, np. ["f_2", "f_1", "f_3"]
            List<Integer> attributeIndices,   // odpowiadające indeksy 1-based: [2, 1, 3]
            int totalPairsCount,              // |Q(D)| lub |Q(D_j)|
            List<InductionStep> steps
    ) {
        public int cardinality() {
            return attributes.size();
        }
    }

    public SuperReductResult induceForSingleTable(DecisionTable table) {
        if (table == null) {
            return new SuperReductResult(List.of(), List.of(), 0, List.of());
        }
        return induceForDistributedTable(List.of(table));
    }

    public SuperReductResult induceForDistributedTable(List<DecisionTable> subtables) {
        if (subtables == null || subtables.isEmpty()) {
            return new SuperReductResult(List.of(), List.of(), 0, List.of());
        }

        int tableCount = subtables.size();
        int m = subtables.get(0).attributeCount();
        List<String> attributeCodes = subtables.get(0).attributeCodes();

        // 1. Kodowanie wartości String -> int dla każdej podtablicy i kolumny (szybkie porównanie != zamiast String.equals)
        int[][][] encodedTables = new int[tableCount][][];
        int totalPairsEstimate = 0;

        for (int t = 0; t < tableCount; t++) {
            List<DataRow> rows = subtables.get(t).rows();
            int rowCount = rows.size();
            int[][] encodedRows = new int[rowCount][m];

            for (int col = 0; col < m; col++) {
                Map<String, Integer> dictionary = new HashMap<>();
                int nextId = 0;
                for (int r = 0; r < rowCount; r++) {
                    String val = rows.get(r).conditionValues().get(col);
                    Integer id = dictionary.get(val);
                    if (id == null) {
                        id = nextId++;
                        dictionary.put(val, id);
                    }
                    encodedRows[r][col] = id;
                }
            }
            encodedTables[t] = encodedRows;
            totalPairsEstimate += (rowCount * (rowCount - 1)) / 2;
        }

        // 2. Budowa zbioru par rozróżnialnych Q(D) w płaskich tablicach typów prostych
        int[] pairTable = new int[totalPairsEstimate];
        int[] pairRow1 = new int[totalPairsEstimate];
        int[] pairRow2 = new int[totalPairsEstimate];
        int activePairsCount = 0;

        for (int t = 0; t < tableCount; t++) {
            List<DataRow> rows = subtables.get(t).rows();
            int rowCount = rows.size();
            for (int i = 0; i < rowCount; i++) {
                String dec1 = rows.get(i).decision();
                for (int k = i + 1; k < rowCount; k++) {
                    if (!dec1.equals(rows.get(k).decision())) {
                        pairTable[activePairsCount] = t;
                        pairRow1[activePairsCount] = i;
                        pairRow2[activePairsCount] = k;
                        activePairsCount++;
                    }
                }
            }
        }

        int totalPairs = activePairsCount;
        if (totalPairs == 0) {
            return new SuperReductResult(List.of(), List.of(), 0, List.of());
        }

        boolean[] selected = new boolean[m];
        List<String> resultAttributes = new ArrayList<>();
        List<Integer> resultIndices = new ArrayList<>();
        List<InductionStep> steps = new ArrayList<>();

        // 3. Pętla główna algorytmu zachłannego G_0 (alfa = 0)
        while (activePairsCount > 0) {
            int bestAttrIndex = -1;
            int maxSeparated = -1;

            for (int attrIdx = 0; attrIdx < m; attrIdx++) {
                if (selected[attrIdx]) {
                    continue;
                }

                int separatedCount = 0;
                for (int p = 0; p < activePairsCount; p++) {
                    int[][] tableData = encodedTables[pairTable[p]];
                    if (tableData[pairRow1[p]][attrIdx] != tableData[pairRow2[p]][attrIdx]) {
                        separatedCount++;
                    }
                }

                if (separatedCount > maxSeparated) {
                    maxSeparated = separatedCount;
                    bestAttrIndex = attrIdx;
                }
            }

            if (bestAttrIndex == -1 || maxSeparated <= 0) {
                throw new IllegalStateException(
                        "Nie można rozróżnić pozostałych par wierszy (" + activePairsCount
                                + ") — tablica decyzyjna jest niespójna."
                );
            }

            selected[bestAttrIndex] = true;
            String chosenCode = attributeCodes.get(bestAttrIndex);
            int oneBasedIndex = bestAttrIndex + 1;

            resultAttributes.add(chosenCode);
            resultIndices.add(oneBasedIndex);

            // Kompaktowanie tablicy par w miejscu (usuwanie rozdzielonych par bez alokacji pamięci)
            int writeIdx = 0;
            for (int readIdx = 0; readIdx < activePairsCount; readIdx++) {
                int t = pairTable[readIdx];
                int r1 = pairRow1[readIdx];
                int r2 = pairRow2[readIdx];
                if (encodedTables[t][r1][bestAttrIndex] == encodedTables[t][r2][bestAttrIndex]) {
                    pairTable[writeIdx] = t;
                    pairRow1[writeIdx] = r1;
                    pairRow2[writeIdx] = r2;
                    writeIdx++;
                }
            }

            int newlySeparated = activePairsCount - writeIdx;
            activePairsCount = writeIdx;

            steps.add(new InductionStep(
                    chosenCode,
                    oneBasedIndex,
                    newlySeparated,
                    activePairsCount
            ));
        }

        return new SuperReductResult(resultAttributes, resultIndices, totalPairs, steps);
    }
}