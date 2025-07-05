package com._projects.registration.service.audit;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

@Component
public class MultiFormatLocalDateConverter implements Converter<String, LocalDate> {
    private static final List<DateTimeFormatter> FORMATTERS = Arrays.asList(
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy")
    );

    @Override
    public LocalDate convert(String source) {
        if (source == null || source.trim().isEmpty()) {
            throw new IllegalArgumentException("La date ne peut pas être vide");
        }
        
        String trimmedSource = source.trim();
        
        for (DateTimeFormatter formatter : FORMATTERS) {
            try {
                return LocalDate.parse(trimmedSource, formatter);
            } catch (Exception ignored) {}
        }
        
        throw new IllegalArgumentException(
            "Format de date non supporté: " + source + 
            ". Formats acceptés: yyyy-MM-dd, yyyy/MM/dd, dd-MM-yyyy, dd/MM/yyyy"
        );
    }
} 