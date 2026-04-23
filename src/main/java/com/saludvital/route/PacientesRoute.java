package com.saludvital.route;

import com.saludvital.processor.CsvValidatorProcessor;
import org.apache.camel.Exchange;
import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;

public class PacientesRoute extends RouteBuilder {

    @Override
    public void configure() {

        // Manejo global de excepciones inesperadas
        onException(Exception.class)
                .log(LoggingLevel.ERROR,
                        "ERROR inesperado al procesar '${header.CamelFileName}': ${exception.message}")
                .handled(true);

        from("file:input?include=.*\\.csv&delete=true")
                .routeId("saludvital-preregistros")

                .log(">>> [DETECTADO] Archivo: ${header.CamelFileName}")

                .process(new CsvValidatorProcessor())

                .choice()

                    .when(header("CsvValid").isEqualTo(true))
                        .log(">>> [VÁLIDO]   ${header.CamelFileName} → output/ y archive/")

                        // 1. Enviar copia válida a output
                        .to("file:output")

                        // 2. Archivar con timestamp
                        .setHeader(Exchange.FILE_NAME, simple("${header.ArchivedFileName}"))
                        .to("file:archive")

                        .log(">>> [ARCHIVADO] ${header.ArchivedFileName}")

                    .otherwise()
                        .log(">>> [INVÁLIDO]  ${header.CamelFileName} → error/ | Motivo: ${header.ValidationError}")

                        // 1. Enviar copia inválida a error
                        .to("file:error")

                        // 2. Archivar con timestamp
                        .setHeader(Exchange.FILE_NAME, simple("${header.ArchivedFileName}"))
                        .to("file:archive")

                        .log(">>> [ARCHIVADO] ${header.ArchivedFileName}")

                .end();
    }
}
