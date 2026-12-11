package com.djarosz.superreductapp.csv;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import com.djarosz.superreductapp.domain.DataRow;
import com.djarosz.superreductapp.domain.DecisionTableCleaner;
import com.djarosz.superreductapp.domain.DecisionTableCleaner.CleaningResult;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class DecisionTableCsvParser {

    private static final Set<String> MISSING_VALUE_TOKENS = Set.of(
            "", "?", "na", "n/a", "nan", "null", "none", "brak"
    );

    private static final Set<String> METADATA_TYPE_TOKENS = Set.of(
            "c", "d", "n", "s", "discrete", "continuous", "string", "nominal", "numeric", "class", "meta"
    );

    private final DecisionTableCleaner cleaner;

    public DecisionTableCsvParser(DecisionTableCleaner cleaner) {
        this.cleaner = cleaner;
    }

    public CleaningResult parseAndClean(String datasetName, InputStream inputStream) throws IOException {
        String content = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        if (content.isBlank()) {
            throw new InvalidCsvDataException("Przesłany plik CSV jest pusty.");
        }

        char delimiter = detectDelimiter(extractFirstNonEmptyLine(content));

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setDelimiter(delimiter)
                .setTrim(true)
                .setIgnoreEmptyLines(true)
                .get();

        try (Reader reader = new StringReader(content);
             CSVParser parser = format.parse(reader)) {

            List<CSVRecord> records = parser.getRecords();
            if (records.size() < 2) {
                throw new InvalidCsvDataException("Plik CSV musi zawierać wiersz nagłówka oraz co najmniej jeden wiersz danych.");
            }

            CSVRecord headerRecord = records.get(0);
            int totalColumns = headerRecord.size();
            if (totalColumns < 2) {
                throw new InvalidCsvDataException("Tablica decyzyjna musi mieć co najmniej jeden atrybut warunkowy i kolumnę decyzyjną.");
            }

            List<String> allHeaders = new ArrayList<>(totalColumns);
            for (int col = 0; col < totalColumns; col++) {
                String header = headerRecord.get(col);
                if (col == 0 && header.startsWith("\uFEFF")) {
                    header = header.substring(1); // Usunięcie UTF-8 BOM
                }
                if (header.isBlank()) {
                    throw new InvalidCsvDataException("Pusta nazwa kolumny w nagłówku (kolumna nr " + (col + 1) + ").");
                }
                allHeaders.add(header);
            }

            List<String> conditionHeaders = List.copyOf(allHeaders.subList(0, totalColumns - 1));
            String decisionHeader = allHeaders.get(totalColumns - 1);

            // Sprawdzenie, czy 2. wiersz pliku to metadane typów (np. "c,c,c,...,c")
            int dataStartIndex = 1;
            if (isMetadataTypeRow(records.get(1), totalColumns)) {
                dataStartIndex = 2;
            }

            if (records.size() <= dataStartIndex) {
                throw new InvalidCsvDataException("Plik CSV nie zawiera żadnych wierszy z danymi.");
            }

            List<DataRow> rawRows = new ArrayList<>(records.size() - dataStartIndex);
            int objectIndex = 0;

            for (int r = dataStartIndex; r < records.size(); r++) {
                CSVRecord record = records.get(r);
                long fileLineNumber = record.getRecordNumber();

                if (record.size() != totalColumns) {
                    throw new InvalidCsvDataException(
                            "Nieprawidłowa liczba kolumn w wierszu " + fileLineNumber
                                    + " (oczekiwano " + totalColumns + ", otrzymano " + record.size() + ")."
                    );
                }

                List<String> conditionValues = new ArrayList<>(totalColumns - 1);
                for (int col = 0; col < totalColumns - 1; col++) {
                    String value = record.get(col);
                    validateNotMissing(value, fileLineNumber, allHeaders.get(col));
                    conditionValues.add(value);
                }

                String decisionValue = record.get(totalColumns - 1);
                validateNotMissing(decisionValue, fileLineNumber, decisionHeader);

                rawRows.add(new DataRow(objectIndex++, List.copyOf(conditionValues), decisionValue));
            }

            return cleaner.clean(datasetName, conditionHeaders, decisionHeader, rawRows);
        }
    }

    private boolean isMetadataTypeRow(CSVRecord secondRecord, int expectedColumns) {
        if (secondRecord.size() != expectedColumns) {
            return false;
        }
        for (int col = 0; col < expectedColumns; col++) {
            String token = secondRecord.get(col).toLowerCase(Locale.ROOT);
            if (!METADATA_TYPE_TOKENS.contains(token)) {
                return false;
            }
        }
        return true;
    }

    private void validateNotMissing(String value, long lineNumber, String columnName) {
        if (value == null || MISSING_VALUE_TOKENS.contains(value.trim().toLowerCase(Locale.ROOT))) {
            throw new InvalidCsvDataException(
                    "Wykryto brakującą wartość (missing value) w wierszu " + lineNumber
                            + ", kolumna '" + columnName + "'."
            );
        }
    }

    private String extractFirstNonEmptyLine(String content) {
        int start = 0;
        int len = content.length();
        while (start < len) {
            int end = start;
            while (end < len && content.charAt(end) != '\n' && content.charAt(end) != '\r') {
                end++;
            }
            String line = content.substring(start, end);
            if (!line.isBlank()) {
                return line;
            }
            start = end + 1;
        }
        return "";
    }

    private char detectDelimiter(String headerLine) {
        int commas = 0;
        int semicolons = 0;
        boolean inQuotes = false;

        for (int i = 0; i < headerLine.length(); i++) {
            char ch = headerLine.charAt(i);
            if (ch == '"') {
                inQuotes = !inQuotes;
            } else if (!inQuotes) {
                if (ch == ',') commas++;
                else if (ch == ';') semicolons++;
            }
        }
        return semicolons > commas ? ';' : ',';
    }
}