package com.djarosz.superreductapp.domain;

import java.util.*;

public class DecisionTableCleaner {

    public record CleaningResult(
            DecisionTable cleanedTable,
            int initialRowCount,
            int exactDuplicatesRemoved,
            int inconsistentGroupsResolved,
            int inconsistentRowsRemoved,
            boolean wasConsistentInitially
    ) {}

    public CleaningResult clean(
            String name,
            List<String> originalHeaders,
            String decisionHeader,
            List<DataRow> rawRows
    ) {
        int attrCount = originalHeaders.size();
        List<String> attributeCodes = new ArrayList<>(attrCount);
        for (int i = 1; i <= attrCount; i++) {
            attributeCodes.add("f_" + i);
        }

        // Grupowanie wierszy po identycznym wektorze atrybutów warunkowych (zachowanie kolejności)
        Map<List<String>, List<DataRow>> groups = new LinkedHashMap<>();
        for (DataRow row : rawRows) {
            groups.computeIfAbsent(row.conditionValues(), k -> new ArrayList<>()).add(row);
        }

        List<DataRow> cleanedRows = new ArrayList<>(groups.size());
        int exactDuplicatesRemoved = 0;
        int inconsistentGroupsResolved = 0;
        int inconsistentRowsRemoved = 0;

        for (List<DataRow> group : groups.values()) {
            if (group.size() == 1) {
                cleanedRows.add(group.get(0));
                continue;
            }

            // Zliczanie częstości decyzji w grupie
            Map<String, Integer> decisionFreq = new HashMap<>();
            for (DataRow r : group) {
                decisionFreq.merge(r.decision(), 1, Integer::sum);
            }

            if (decisionFreq.size() == 1) {
                // Wyłącznie dokładne duplikaty – zostawiamy wiersz o najmniejszym originalIndex
                DataRow earliest = group.stream()
                        .min(Comparator.comparingInt(DataRow::originalIndex))
                        .orElseThrow();
                cleanedRows.add(earliest);
                exactDuplicatesRemoved += (group.size() - 1);
            } else {
                // Grupa niespójna – wybieramy najczęstszą decyzję; remis rozstrzyga najmniejszy originalIndex
                DataRow representative = group.stream()
                        .min(Comparator
                                .comparingInt((DataRow r) -> decisionFreq.get(r.decision())).reversed()
                                .thenComparingInt(DataRow::originalIndex))
                        .orElseThrow();
                cleanedRows.add(representative);
                inconsistentGroupsResolved++;
                inconsistentRowsRemoved += (group.size() - 1);
            }
        }

        // Przywrócenie kolejności według oryginalnego indeksu
        cleanedRows.sort(Comparator.comparingInt(DataRow::originalIndex));

        DecisionTable cleanedTable = new DecisionTable(
                name,
                attributeCodes,
                originalHeaders,
                decisionHeader,
                cleanedRows
        );

        return new CleaningResult(
                cleanedTable,
                rawRows.size(),
                exactDuplicatesRemoved,
                inconsistentGroupsResolved,
                inconsistentRowsRemoved,
                inconsistentGroupsResolved == 0
        );
    }
}