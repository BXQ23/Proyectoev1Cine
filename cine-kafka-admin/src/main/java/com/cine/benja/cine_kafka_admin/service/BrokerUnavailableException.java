package com.cine.benja.cine_kafka_admin.service;

/** Kafka no respondió dentro del tiempo configurado. */
public class BrokerUnavailableException extends RuntimeException {
    public BrokerUnavailableException(String message, Throwable cause) { super(message, cause); }
}
