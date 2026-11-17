package br.org.sesisenai.estoqueapi.util;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// CSV no padrão do Excel em português: separador ";", decimais com vírgula e BOM UTF-8
// (sem o BOM o Excel mostra os acentos quebrados).
public class CsvWriter {

    private static final char SEPARATOR = ';';
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final MediaType TEXT_CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final StringBuilder content = new StringBuilder();

    public CsvWriter row(Object... values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                content.append(SEPARATOR);
            }
            content.append(format(values[i]));
        }
        content.append("\r\n");
        return this;
    }

    public byte[] toBytes() {
        return ("﻿" + content).getBytes(StandardCharsets.UTF_8);
    }

    public ResponseEntity<byte[]> toResponse(String filename) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename).build().toString())
                .contentType(TEXT_CSV)
                .body(toBytes());
    }

    private static String format(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof BigDecimal number) {
            return number.stripTrailingZeros().toPlainString().replace('.', ',');
        }
        if (value instanceof Number number) {
            return number.toString().replace('.', ',');
        }
        if (value instanceof LocalDateTime dateTime) {
            return dateTime.format(DATE_TIME);
        }
        if (value instanceof LocalDate date) {
            return date.format(DATE);
        }
        return escape(value.toString());
    }

    private static String escape(String text) {
        String value = text;

        // Proteção contra "CSV injection": um texto começando com = + - @ seria executado
        // como fórmula pelo Excel. O apóstrofo faz a célula ser tratada como texto.
        if (!value.isEmpty() && "=+-@\t\r".indexOf(value.charAt(0)) >= 0) {
            value = "'" + value;
        }

        if (value.indexOf(SEPARATOR) >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            value = '"' + value.replace("\"", "\"\"") + '"';
        }
        return value;
    }
}
