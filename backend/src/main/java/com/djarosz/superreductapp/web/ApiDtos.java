package com.djarosz.superreductapp.web;

import com.djarosz.superreductapp.partition.HorizontalPartitioner.SubtableCharacteristics;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public final class ApiDtos {

    private ApiDtos() {}

    public record AttributeMappingDto(String code, String originalName) {}

    public record PreviewRowDto(int originalIndex, List<String> values, String decision) {}

    public record DatasetUploadResponse(
            String datasetId,
            String datasetName,
            int initialRowCount,
            int finalRowCount,
            int attributeCount,
            String originalDecisionHeader,
            List<AttributeMappingDto> attributes,
            int exactDuplicatesRemoved,
            int inconsistentGroupsResolved,
            int inconsistentRowsRemoved,
            boolean wasConsistentInitially,
            boolean degenerate,
            List<PreviewRowDto> previewRows
    ) {}

    public record PartitionRequest(
            @NotNull(message = "Liczba podtablic jest wymagana.")
            @Min(value = 2, message = "Minimalna liczba podtablic to 2.")
            @Max(value = 10, message = "Maksymalna liczba podtablic to 10.")
            Integer subtableCount,

            @NotNull(message = "Procent wierszy jest wymagany.")
            Integer rowPercentage,

            Long seed
    ) {}

    public record PartitionResponse(
            String datasetId,
            int subtableCount,
            int rowPercentage,
            long usedSeed,
            List<SubtableCharacteristics> subtables
    ) {}

    public record ApiErrorResponse(
            int status,
            String error,
            Instant timestamp
    ) {}
}