package com.cine.benja.cine_kafka_admin.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.Map;

public record ConfigRequest(@NotEmpty(message = "Debe indicar al menos una configuración") Map<String, String> configs) { }
