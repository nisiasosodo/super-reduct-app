package com.djarosz.superreductapp.csv;

public class InvalidCsvDataException extends RuntimeException {
    public InvalidCsvDataException(String message) {
        super(message);
    }
}