package com.djarosz.superreductapp.partition;

import com.djarosz.superreductapp.domain.DataRow;
import com.djarosz.superreductapp.domain.DecisionTable;

import java.util.*;
import java.util.stream.Collectors;

public class HorizontalPartitioner {

    private static final Set<Integer> ALLOWED_PERCENTAGES = Set.of(30, 40, 50, 60);
    private static final int MAX_GENERATION_ATTEMPTS = 100;

    public record SubtableCharacteristics(
            int index,                              // 1..n
            String name,                            // D_1 .. D_n
            int rowCount,                           // |U_j|
            int attributeCount,                     // m
            boolean degenerate,
            long discerniblePairsCount,             // |Q(D_j)|
            Map<String, Long> decisionDistribution  // liczność klas decyzyjnych
    ) {}

    public record PartitionResult(
            int subtableCount,
            int rowPercentage,
            long usedSeed,
            List<DecisionTable> subtables,
            List<SubtableCharacteristics> characteristics
    ) {}

    public PartitionResult partition(
            DecisionTable sourceTable,
            int subtableCount,
            int rowPercentage,
            Long seed
    ) {
        if (sourceTable == null || sourceTable.isDegenerate()) {
            throw new IllegalArgumentException("Tablica wejściowa jest pusta lub zdegenerowana — nie można wykonać podziału.");
        }
        if (subtableCount < 2 || subtableCount > 10) {
            throw new IllegalArgumentException("Liczba podtablic musi mieścić się w przedziale od 2 do 10.");
        }
        if (!ALLOWED_PERCENTAGES.contains(rowPercentage)) {
            throw new IllegalArgumentException("Procent wierszy podtablicy musi wynosić 30%, 40%, 50% lub 60%.");
        }

        long effectiveSeed = (seed != null)
                ? seed
                : java.util.concurrent.ThreadLocalRandom.current().nextLong(0L, 9_007_199_254_740_991L);
        Random random = new Random(effectiveSeed);

        int totalRows = sourceTable.rowCount();
        int sampleSize = Math.max(1, (int) Math.round(totalRows * (rowPercentage / 100.0)));

        for (int attempt = 0; attempt < MAX_GENERATION_ATTEMPTS; attempt++) {
            List<DecisionTable> candidateSubtables = new ArrayList<>(subtableCount);

            for (int j = 1; j <= subtableCount; j++) {
                List<DataRow> shuffled = new ArrayList<>(sourceTable.rows());
                Collections.shuffle(shuffled, random);

                List<DataRow> sampled = new ArrayList<>(shuffled.subList(0, sampleSize));
                sampled.sort(Comparator.comparingInt(DataRow::originalIndex));

                candidateSubtables.add(new DecisionTable(
                        "D_" + j,
                        sourceTable.attributeCodes(),
                        sourceTable.originalHeaders(),
                        sourceTable.decisionHeader(),
                        List.copyOf(sampled)
                ));
            }

            boolean allDegenerate = candidateSubtables.stream().allMatch(DecisionTable::isDegenerate);
            if (!allDegenerate) {
                List<SubtableCharacteristics> stats = buildCharacteristics(candidateSubtables);
                return new PartitionResult(
                        subtableCount,
                        rowPercentage,
                        effectiveSeed,
                        List.copyOf(candidateSubtables),
                        stats
                );
            }
        }

        throw new IllegalStateException(
                "Nie udało się wygenerować niezdegenerowanej tablicy rozproszonej w "
                        + MAX_GENERATION_ATTEMPTS + " próbach. Zwiększ procent wierszy lub liczbę podtablic."
        );
    }

    private List<SubtableCharacteristics> buildCharacteristics(List<DecisionTable> subtables) {
        List<SubtableCharacteristics> result = new ArrayList<>(subtables.size());

        for (int j = 0; j < subtables.size(); j++) {
            DecisionTable table = subtables.get(j);
            Map<String, Long> distribution = table.rows().stream()
                    .collect(Collectors.groupingBy(
                            DataRow::decision,
                            LinkedHashMap::new,
                            Collectors.counting()
                    ));

            long n = table.rowCount();
            long sumOfSquares = distribution.values().stream()
                    .mapToLong(count -> count * count)
                    .sum();
            long discerniblePairs = (n * n - sumOfSquares) / 2L;

            result.add(new SubtableCharacteristics(
                    j + 1,
                    table.name(),
                    table.rowCount(),
                    table.attributeCount(),
                    table.isDegenerate(),
                    discerniblePairs,
                    distribution
            ));
        }

        return List.copyOf(result);
    }
}