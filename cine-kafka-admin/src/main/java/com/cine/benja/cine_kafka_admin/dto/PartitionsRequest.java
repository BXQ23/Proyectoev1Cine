package com.cine.benja.cine_kafka_admin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Total de particiones deseado; Kafka solo permite aumentar. */
public record PartitionsRequest(@NotNull @Min(1) @Max(100) Integer partitions) { }
