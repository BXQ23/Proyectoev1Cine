package com.cine.benja.cine_kafka_admin.service;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AlterConfigOp;
import org.apache.kafka.clients.admin.Config;
import org.apache.kafka.clients.admin.ConfigEntry;
import org.apache.kafka.clients.admin.DescribeClusterResult;
import org.apache.kafka.clients.admin.ListTopicsOptions;
import org.apache.kafka.clients.admin.NewPartitions;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.common.KafkaFuture;
import org.apache.kafka.common.Node;
import org.apache.kafka.common.config.ConfigResource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/** Crea, consulta, modifica y elimina tópicos del clúster Kafka usando el AdminClient. */
@Service
public class KafkaTopicAdminService {
    private final AdminClient admin;
    private final Set<String> protectedTopics;
    private final long timeoutMs;

    public KafkaTopicAdminService(AdminClient admin,
            @Value("${app.kafka.admin.protected-topics:}") String protectedTopics,
            @Value("${app.kafka.admin.timeout-ms:15000}") long timeoutMs) {
        this.admin = admin;
        this.protectedTopics = Arrays.stream(protectedTopics.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.toUnmodifiableSet());
        this.timeoutMs = timeoutMs;
    }

    public Map<String, Object> cluster() {
        DescribeClusterResult result = admin.describeCluster();
        List<Map<String, Object>> brokers = new ArrayList<>();
        for (Node node : await(result.nodes())) {
            Map<String, Object> broker = new LinkedHashMap<>();
            broker.put("id", node.id());
            broker.put("host", node.host());
            broker.put("port", node.port());
            brokers.add(broker);
        }
        brokers.sort(Comparator.comparing(b -> (Integer) b.get("id")));
        Node controller = await(result.controller());
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("clusterId", await(result.clusterId()));
        response.put("controller", controller == null ? -1 : controller.id());
        response.put("brokers", brokers);
        return response;
    }

    public List<Map<String, Object>> listTopics() {
        Set<String> names = await(admin.listTopics(new ListTopicsOptions().listInternal(false)).names());
        if (names.isEmpty()) {
            return List.of();
        }
        Map<String, TopicDescription> descriptions = await(admin.describeTopics(names).allTopicNames());
        return descriptions.values().stream()
            .sorted(Comparator.comparing(TopicDescription::name))
            .map(this::resumen)
            .toList();
    }

    public Map<String, Object> describe(String name, boolean allConfigs) {
        TopicDescription description = await(admin.describeTopics(List.of(name)).allTopicNames()).get(name);

        List<Map<String, Object>> partitions = new ArrayList<>();
        description.partitions().forEach(p -> {
            Map<String, Object> partition = new LinkedHashMap<>();
            partition.put("partition", p.partition());
            partition.put("leader", p.leader() == null ? -1 : p.leader().id());
            partition.put("replicas", p.replicas().stream().map(Node::id).toList());
            partition.put("isr", p.isr().stream().map(Node::id).toList());
            partitions.add(partition);
        });

        ConfigResource resource = new ConfigResource(ConfigResource.Type.TOPIC, name);
        Config config = await(admin.describeConfigs(List.of(resource)).all()).get(resource);
        Map<String, String> configs = new TreeMap<>();
        for (ConfigEntry entry : config.entries()) {
            if (allConfigs || entry.source() == ConfigEntry.ConfigSource.DYNAMIC_TOPIC_CONFIG) {
                configs.put(entry.name(), entry.value());
            }
        }

        Map<String, Object> response = resumen(description);
        response.put("partitionDetails", partitions);
        response.put("configs", configs);
        return response;
    }

    public Map<String, Object> create(String name, int partitions, int replicationFactor, Map<String, String> configs) {
        rechazarInternos(name);
        NewTopic topic = new NewTopic(name, partitions, (short) replicationFactor);
        if (configs != null && !configs.isEmpty()) {
            topic.configs(configs);
        }
        await(admin.createTopics(List.of(topic)).all());
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("created", true);
        response.put("name", name);
        response.put("partitions", partitions);
        response.put("replicationFactor", replicationFactor);
        response.put("configs", configs == null ? Map.of() : configs);
        return response;
    }

    public Map<String, Object> updateConfigs(String name, Map<String, String> configs) {
        rechazarInternos(name);
        ConfigResource resource = new ConfigResource(ConfigResource.Type.TOPIC, name);
        Collection<AlterConfigOp> operations = configs.entrySet().stream()
            .map(e -> new AlterConfigOp(new ConfigEntry(e.getKey(), e.getValue()), AlterConfigOp.OpType.SET))
            .collect(Collectors.toList());
        await(admin.incrementalAlterConfigs(Map.of(resource, operations)).all());
        return describe(name, false);
    }

    public Map<String, Object> setPartitions(String name, int total) {
        rechazarInternos(name);
        rechazarProtegido(name, "cambiar las particiones de");
        await(admin.createPartitions(Map.of(name, NewPartitions.increaseTo(total))).all());
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("name", name);
        response.put("partitions", total);
        return response;
    }

    public void delete(String name) {
        rechazarInternos(name);
        rechazarProtegido(name, "eliminar");
        await(admin.deleteTopics(List.of(name)).all());
    }

    private Map<String, Object> resumen(TopicDescription description) {
        int replicas = description.partitions().isEmpty() ? 0 : description.partitions().get(0).replicas().size();
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("name", description.name());
        summary.put("partitions", description.partitions().size());
        summary.put("replicationFactor", replicas);
        summary.put("protected", protectedTopics.contains(description.name()));
        return summary;
    }

    private void rechazarInternos(String name) {
        if (name == null || name.isBlank() || name.startsWith("__")) {
            throw new IllegalArgumentException("No se permite operar sobre tópicos internos de Kafka");
        }
    }

    private void rechazarProtegido(String name, String accion) {
        if (protectedTopics.contains(name)) {
            throw new ProtectedTopicException("El tópico " + name + " es parte del sistema: no se puede " + accion + " él");
        }
    }

    private <T> T await(KafkaFuture<T> future) {
        try {
            return future.get(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new IllegalStateException("Error de Kafka: " + cause, cause);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Operación interrumpida", ex);
        } catch (java.util.concurrent.TimeoutException ex) {
            throw new BrokerUnavailableException("Kafka no respondió en " + timeoutMs + " ms", ex);
        }
    }
}
