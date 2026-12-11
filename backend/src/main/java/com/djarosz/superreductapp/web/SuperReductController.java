package com.djarosz.superreductapp.web;

import com.djarosz.superreductapp.algorithm.DistributedExperimentService.ExperimentComparisonResult;
import com.djarosz.superreductapp.csv.InvalidCsvDataException;
import com.djarosz.superreductapp.web.ApiDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/datasets")
@CrossOrigin(
        origins = {"http://localhost:5173", "http://127.0.0.1:5173"},
        exposedHeaders = "Content-Disposition"
)
public class SuperReductController {

    private final DatasetExperimentService experimentService;

    public SuperReductController(DatasetExperimentService experimentService) {
        this.experimentService = experimentService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DatasetUploadResponse> uploadCsv(@RequestParam("file") MultipartFile file) throws IOException {
        return ResponseEntity.ok(experimentService.uploadAndClean(file));
    }

    @PostMapping("/{datasetId}/partition")
    public ResponseEntity<PartitionResponse> partition(
            @PathVariable String datasetId,
            @Valid @RequestBody PartitionRequest request
    ) {
        return ResponseEntity.ok(experimentService.partitionDataset(datasetId, request));
    }

    @GetMapping("/{datasetId}/subtables/{subtableIndex}/export")
    public ResponseEntity<byte[]> exportSubtable(
            @PathVariable String datasetId,
            @PathVariable int subtableIndex
    ) {
        String csvContent = experimentService.exportSubtableCsv(datasetId, subtableIndex);
        byte[] bytes = csvContent.getBytes(StandardCharsets.UTF_8);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename("D_" + subtableIndex + ".csv", StandardCharsets.UTF_8)
                        .build()
        );

        return ResponseEntity.ok()
                .headers(headers)
                .body(bytes);
    }

    @PostMapping("/{datasetId}/induce")
    public ResponseEntity<ExperimentComparisonResult> induce(@PathVariable String datasetId) {
        return ResponseEntity.ok(experimentService.induceSuperReducts(datasetId));
    }

    @ExceptionHandler({InvalidCsvDataException.class, IllegalArgumentException.class, IllegalStateException.class})
    public ResponseEntity<ApiErrorResponse> handleBadRequest(RuntimeException ex) {
        return ResponseEntity.badRequest().body(
                new ApiErrorResponse(HttpStatus.BAD_REQUEST.value(), ex.getMessage(), Instant.now())
        );
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(NoSuchElementException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                new ApiErrorResponse(HttpStatus.NOT_FOUND.value(), ex.getMessage(), Instant.now())
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return ResponseEntity.badRequest().body(
                new ApiErrorResponse(HttpStatus.BAD_REQUEST.value(), message, Instant.now())
        );
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleFileTooLarge(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.valueOf(413)).body(
                new ApiErrorResponse(
                        413,
                        "Przesłany plik przekracza maksymalny dopuszczalny rozmiar.",
                        Instant.now()
                )
        );
    }
}