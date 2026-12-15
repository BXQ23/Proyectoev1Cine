package com.cine.benja.cine_kafka_admin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.Map;

/** Si no se indican particiones ni réplicas se usan 3 y 3, igual que los tópicos del sistema. */
public record TopicRequest(
    @NotBlank @Pattern(regexp = "[A-Za-z0-9._-]{1,249}", message = "Nombre de tópico inválido (letras, números, punto, guion y guion bajo)") String name,
    @Min(1) @Max(100) Integer partitions,
    @Min(1) @Max(10) Integer replicationFactor,
    Map<String, String> configs
) { }
