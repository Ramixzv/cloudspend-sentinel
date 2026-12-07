package com.cloudspend.backend.importacion;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.cloudspend.backend.exception.ImportacionException;

/**
 * Lector CSV mínimo (RFC 4180): comillas, comillas dobles escapadas, saltos de línea dentro de comillas,
 * BOM de Excel, CRLF y separador coma o punto y coma (se detecta en el encabezado).
 */
public final class LectorCsv {

    /** Una fila con el número de línea física donde empieza (la 1 es el encabezado). */
    public record FilaCsv(int linea, List<String> campos) {
    }

    private LectorCsv() {
    }

    public static List<FilaCsv> leer(InputStream entrada) throws IOException {
        String texto = new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
        if (!texto.isEmpty() && texto.charAt(0) == '\uFEFF') {
            texto = texto.substring(1);
        }
        char separador = detectarSeparador(texto);

        List<FilaCsv> filas = new ArrayList<>();
        List<String> campos = new ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean enComillas = false;
        boolean hayContenido = false;
        int linea = 1;
        int lineaFila = 1;

        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (enComillas) {
                if (c == '"') {
                    if (i + 1 < texto.length() && texto.charAt(i + 1) == '"') {
                        campo.append('"');
                        i++;
                    } else {
                        enComillas = false;
                    }
                } else {
                    if (c == '\n') {
                        linea++;
                    }
                    campo.append(c);
                }
            } else if (c == '"') {
                enComillas = true;
                hayContenido = true;
            } else if (c == separador) {
                campos.add(campo.toString());
                campo.setLength(0);
                hayContenido = true;
            } else if (c == '\r') {
                continue;
            } else if (c == '\n') {
                if (hayContenido) {
                    campos.add(campo.toString());
                    filas.add(new FilaCsv(lineaFila, campos));
                }
                campos = new ArrayList<>();
                campo.setLength(0);
                hayContenido = false;
                linea++;
                lineaFila = linea;
            } else {
                campo.append(c);
                hayContenido = true;
            }
        }
        if (enComillas) {
            throw new ImportacionException("El archivo tiene unas comillas sin cerrar (fila que empieza en la línea "
                    + lineaFila + ").");
        }
        if (hayContenido) {
            campos.add(campo.toString());
            filas.add(new FilaCsv(lineaFila, campos));
        }
        return filas;
    }

    private static char detectarSeparador(String texto) {
        int fin = texto.indexOf('\n');
        String primera = fin < 0 ? texto : texto.substring(0, fin);
        return primera.contains(";") && !primera.contains(",") ? ';' : ',';
    }
}
