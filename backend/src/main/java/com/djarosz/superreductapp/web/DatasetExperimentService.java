package com.djarosz.superreductapp.web;

import com.djarosz.superreductapp.algorithm.DistributedExperimentService;
import com.djarosz.superreductapp.algorithm.DistributedExperimentService.ExperimentComparisonResult;
import com.djarosz.superreductapp.csv.DecisionTableCsvExporter;
import com.djarosz.superreductapp.csv.DecisionTableCsvParser;
import com.djarosz.superreductapp.csv.InvalidCsvDataException;
import com.djarosz.superreductapp.domain.DataRow;
import com.djarosz.superreductapp.domain.DecisionTable;
import com.djarosz.superreductapp.domain.DecisionTableCleaner.CleaningResult;
import com.djarosz.superreductapp.partition.HorizontalPartitioner;
import com.djarosz.superreductapp.partition.HorizontalPartitioner.PartitionResult;
import com.djarosz.superreductapp.web.ApiDtos.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class DatasetExperimentService {

    private static final int PREVIEW_ROW_LIMIT = 15;

    private static class DatasetSession {
        final CleaningResult cleaningResult;
        volatile PartitionResult latestPartition;

        DatasetSession(CleaningResult cleaningResult) {
            this.cleaningResult = cleaningResult;
        }
    }

    private final DecisionTableCsvParser csvParser;
    private final DecisionTableCsvExporter csvExporter;
    private final HorizontalPartitioner partitioner;
    private final DistributedExperimentService experimentService;

    private final Map<String, DatasetSession> sessions = new ConcurrentHashMap<>();

    public DatasetExperimentService(
            DecisionTableCsvParser csvParser,
            DecisionTableCsvExporter csvExporter,
            HorizontalPartitioner partitioner,
            DistributedExperimentService experimentService
    ) {
        this.csvParser = csvParser;
        this.csvExporter = csvExporter;
        this.partitioner = partitioner;
        this.experimentService = experimentService;
    }

    public DatasetUploadResponse uploadAndClean(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new InvalidCsvDataException("Nie wybrano pliku CSV lub plik jest pusty.");
        }

        String originalFilename = file.getOriginalFilename() != null
                ? file.getOriginalFilename()
                : "dataset.csv";

        CleaningResult cleaningResult = csvParser.parseAndClean(originalFilename, file.getInputStream());
        DecisionTable table = cleaningResult.cleanedTable();

        String datasetId = UUID.randomUUID().toString();
        sessions.put(datasetId, new DatasetSession(cleaningResult));

        List<AttributeMappingDto> mappings = new ArrayList<>(table.attributeCount());
        for (int i = 0; i < table.attributeCount(); i++) {
            mappings.add(new AttributeMappingDto(
                    table.attributeCodes().get(i),
                    table.originalHeaders().get(i)
            ));
        }

        List<PreviewRowDto> preview = table.rows().stream()
                .limit(PREVIEW_ROW_LIMIT)
                .map(this::toPreviewRow)
                .toList();

        return new DatasetUploadResponse(
                datasetId,
                table.name(),
                cleaningResult.initialRowCount(),
                table.rowCount(),
                table.attributeCount(),
                table.decisionHeader(),
                mappings,
                cleaningResult.exactDuplicatesRemoved(),
                cleaningResult.inconsistentGroupsResolved(),
                cleaningResult.inconsistentRowsRemoved(),
                cleaningResult.wasConsistentInitially(),
                table.isDegenerate(),
                preview
        );
    }

    public PartitionResponse partitionDataset(String datasetId, PartitionRequest request) {
        DatasetSession session = getSessionOrThrow(datasetId);
        DecisionTable sourceTable = session.cleaningResult.cleanedTable();

        PartitionResult partitionResult = partitioner.partition(
                sourceTable,
                request.subtableCount(),
                request.rowPercentage(),
                request.seed()
        );
        session.latestPartition = partitionResult;

        return new PartitionResponse(
                datasetId,
                partitionResult.subtableCount(),
                partitionResult.rowPercentage(),
                partitionResult.usedSeed(),
                partitionResult.characteristics()
        );
    }

    public String exportSubtableCsv(String datasetId, int subtableIndex) {
        DatasetSession session = getSessionOrThrow(datasetId);
        PartitionResult partition = session.latestPartition;

        if (partition == null) {
            throw new IllegalStateException("Najpierw wykonaj podział horyzontalny tablicy.");
        }
        if (subtableIndex < 1 || subtableIndex > partition.subtables().size()) {
            throw new IllegalArgumentException(
                    "Nieprawidłowy numer podtablicy: " + subtableIndex
                            + " (dostępne: 1.." + partition.subtables().size() + ")."
            );
        }

        DecisionTable subtable = partition.subtables().get(subtableIndex - 1);
        return csvExporter.exportToCsv(subtable);
    }

    public ExperimentComparisonResult induceSuperReducts(String datasetId) {
        DatasetSession session = getSessionOrThrow(datasetId);
        PartitionResult partition = session.latestPartition;

        if (partition == null) {
            throw new IllegalStateException("Najpierw wykonaj podział horyzontalny tablicy.");
        }

        return experimentService.runExperiment(partition.subtables());
    }

    private DatasetSession getSessionOrThrow(String datasetId) {
        DatasetSession session = sessions.get(datasetId);
        if (session == null) {
            throw new NoSuchElementException("Nie znaleziono zbioru danych o ID: " + datasetId + ". Wgraj plik ponownie.");
        }
        return session;
    }

    private PreviewRowDto toPreviewRow(DataRow row) {
        return new PreviewRowDto(row.originalIndex(), row.conditionValues(), row.decision());
    }
}