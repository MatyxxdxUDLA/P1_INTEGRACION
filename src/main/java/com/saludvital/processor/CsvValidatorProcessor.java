package com.saludvital.processor;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Set;

public class CsvValidatorProcessor implements Processor {

    private static final String EXPECTED_HEADER = "patient_id,full_name,appointment_date,insurance_code";
    private static final Set<String> VALID_INSURANCE_CODES = Set.of("IESS", "PRIVADO", "NINGUNO");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter ARCHIVE_TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss");

    @Override
    public void process(Exchange exchange) {
        String body = exchange.getIn().getBody(String.class);
        String originalFileName = exchange.getIn().getHeader(Exchange.FILE_NAME, String.class);

        // Generar nombre archivado con timestamp antes de cualquier validación
        String timestamp = LocalDateTime.now().format(ARCHIVE_TIMESTAMP);
        String baseName = originalFileName.replace(".csv", "");
        exchange.getIn().setHeader("ArchivedFileName", baseName + "_" + timestamp + ".csv");

        // Archivo vacío
        if (body == null || body.isBlank()) {
            setInvalid(exchange, "El archivo está vacío");
            return;
        }

        String[] lines = body.split("\\r?\\n");

        // Validar encabezado
        String header = lines[0].trim();
        if (!EXPECTED_HEADER.equals(header)) {
            setInvalid(exchange, "Encabezado incorrecto: se encontró [" + header + "]");
            return;
        }

        // Validar cada fila de datos
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) {
                continue; // saltar líneas vacías al final del archivo
            }

            String[] fields = line.split(",", -1); // -1 para detectar campos vacíos al final

            if (fields.length != 4) {
                setInvalid(exchange, "Fila " + i + " tiene " + fields.length + " columnas, se esperan 4");
                return;
            }

            // Verificar campos vacíos
            for (int col = 0; col < fields.length; col++) {
                if (fields[col].trim().isEmpty()) {
                    String[] colNames = {"patient_id", "full_name", "appointment_date", "insurance_code"};
                    setInvalid(exchange, "Fila " + i + ": campo '" + colNames[col] + "' está vacío");
                    return;
                }
            }

            // Verificar formato de appointment_date (YYYY-MM-DD)
            String appointmentDate = fields[2].trim();
            try {
                LocalDate.parse(appointmentDate, DATE_FORMAT);
            } catch (DateTimeParseException e) {
                setInvalid(exchange, "Fila " + i + ": fecha inválida '" + appointmentDate + "' (se requiere YYYY-MM-DD)");
                return;
            }

            // Verificar insurance_code
            String insuranceCode = fields[3].trim();
            if (!VALID_INSURANCE_CODES.contains(insuranceCode)) {
                setInvalid(exchange, "Fila " + i + ": código de seguro inválido '" + insuranceCode
                        + "' (valores permitidos: IESS, PRIVADO, NINGUNO)");
                return;
            }
        }

        // Si llegó hasta aquí, el archivo es válido
        exchange.getIn().setHeader("CsvValid", true);
        exchange.getIn().setHeader("ValidationError", "");
    }

    private void setInvalid(Exchange exchange, String reason) {
        exchange.getIn().setHeader("CsvValid", false);
        exchange.getIn().setHeader("ValidationError", reason);
    }
}
