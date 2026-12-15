package com.cine.benja.cine_kafka_admin.service;

/** Se intentó eliminar o reparticionar un tópico protegido del sistema. */
public class ProtectedTopicException extends RuntimeException {
    public ProtectedTopicException(String message) { super(message); }
}
