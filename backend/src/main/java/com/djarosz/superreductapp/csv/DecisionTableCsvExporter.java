package com.djarosz.superreductapp.csv;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import com.djarosz.superreductapp.domain.DataRow;
import com.djarosz.superreductapp.domain.DecisionTable;

import java.io.IOException;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;

public class DecisionTableCsvExporter {

    public String exportToCsv(DecisionTable table) {
        List<String> headers = new ArrayList<>(table.attributeCount() + 1);
        headers.addAll(table.attributeCodes()); // f_1, f_2, ..., f_m
        headers.add("d");

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader(headers.toArray(new String[0]))
                .get();

        StringWriter writer = new StringWriter();
        try (CSVPrinter printer = new CSVPrinter(writer, format)) {
            for (DataRow row : table.rows()) {
                List<String> recordValues = new ArrayList<>(table.attributeCount() + 1);
                recordValues.addAll(row.conditionValues());
                recordValues.add(row.decision());
                printer.printRecord(recordValues);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Błąd podczas generowania pliku CSV dla tablicy " + table.name(), e);
        }
        return writer.toString();
    }
}
