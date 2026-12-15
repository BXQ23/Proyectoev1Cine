package com.cine.benja.cine_kafka_admin.controller;

import com.cine.benja.cine_kafka_admin.service.BrokerUnavailableException;
import com.cine.benja.cine_kafka_admin.service.ProtectedTopicException;
import org.apache.kafka.common.KafkaException;
import org.apache.kafka.common.errors.ApiException;
import org.apache.kafka.common.errors.InvalidConfigurationException;
import org.apache.kafka.common.errors.InvalidPartitionsException;
import org.apache.kafka.common.errors.InvalidReplicationFactorException;
import org.apache.kafka.common.errors.InvalidTopicException;
import org.apache.kafka.common.errors.TopicExistsException;
import org.apache.kafka.common.errors.UnknownTopicOrPartitionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", message));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
            .map(e -> e.getField() + ": " + e.getDefaultMessage())
            .collect(Collectors.joining("; "));
        return error(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> unreadable(HttpMessageNotReadableException ex) {
        return error(HttpStatus.BAD_REQUEST, "El cuerpo de la petición no es un JSON válido");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> badRequest(IllegalArgumentException ex) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(TopicExistsException.class)
    public ResponseEntity<Map<String, Object>> exists(TopicExistsException ex) {
        return error(HttpStatus.CONFLICT, "El tópico ya existe");
    }

    @ExceptionHandler(ProtectedTopicException.class)
    public ResponseEntity<Map<String, Object>> protectedTopic(ProtectedTopicException ex) {
        return error(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(UnknownTopicOrPartitionException.class)
    public ResponseEntity<Map<String, Object>> notFound(UnknownTopicOrPartitionException ex) {
        return error(HttpStatus.NOT_FOUND, "El tópico no existe");
    }

    @ExceptionHandler({InvalidTopicException.class, InvalidPartitionsException.class,
            InvalidReplicationFactorException.class, InvalidConfigurationException.class})
    public ResponseEntity<Map<String, Object>> invalid(ApiException ex) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler({BrokerUnavailableException.class, org.apache.kafka.common.errors.TimeoutException.class})
    public ResponseEntity<Map<String, Object>> unavailable(RuntimeException ex) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, "Kafka no está disponible o no respondió a tiempo");
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> rejected(ApiException ex) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(KafkaException.class)
    public ResponseEntity<Map<String, Object>> brokerError(KafkaException ex) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, "Kafka rechazó la operación");
    }
}
