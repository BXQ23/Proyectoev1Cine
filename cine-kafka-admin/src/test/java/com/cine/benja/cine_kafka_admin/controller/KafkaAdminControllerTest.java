package com.cine.benja.cine_kafka_admin.controller;

import com.cine.benja.cine_kafka_admin.service.KafkaTopicAdminService;
import com.cine.benja.cine_kafka_admin.service.ProtectedTopicException;
import org.apache.kafka.common.errors.TopicExistsException;
import org.apache.kafka.common.errors.UnknownTopicOrPartitionException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(value = KafkaAdminController.class, properties = "app.kafka.admin.api-key=test-key")
class KafkaAdminControllerTest {
    private static final String KEY = "X-Admin-Key";

    @Autowired MockMvc mvc;
    @MockBean KafkaTopicAdminService service;

    @Test
    void sinClaveAdministrativaDevuelve401() throws Exception {
        mvc.perform(get("/admin/topics")).andExpect(status().isUnauthorized());
    }

    @Test
    void conClaveListaLosTopicos() throws Exception {
        when(service.listTopics()).thenReturn(List.of(Map.of("name", "cine.reservas.eventos", "partitions", 3)));
        mvc.perform(get("/admin/topics").header(KEY, "test-key"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value("cine.reservas.eventos"));
    }

    @Test
    void creaUnTopicoYDevuelve201() throws Exception {
        when(service.create(eq("cine.demo"), eq(3), eq(3), any())).thenReturn(Map.of("created", true, "name", "cine.demo"));
        mvc.perform(post("/admin/topics").header(KEY, "test-key")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"cine.demo\",\"partitions\":3,\"replicationFactor\":3}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("cine.demo"));
    }

    @Test
    void particionesInvalidasDevuelve400() throws Exception {
        mvc.perform(post("/admin/topics").header(KEY, "test-key")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"cine.demo\",\"partitions\":0}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void topicoDuplicadoDevuelve409() throws Exception {
        when(service.create(eq("cine.demo"), eq(3), eq(3), any())).thenThrow(new TopicExistsException("existe"));
        mvc.perform(post("/admin/topics").header(KEY, "test-key")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"cine.demo\"}"))
            .andExpect(status().isConflict());
    }

    @Test
    void topicoInexistenteDevuelve404() throws Exception {
        when(service.describe(eq("no.existe"), anyBoolean())).thenThrow(new UnknownTopicOrPartitionException("no existe"));
        mvc.perform(get("/admin/topics/no.existe").header(KEY, "test-key")).andExpect(status().isNotFound());
    }

    @Test
    void eliminarUnTopicoProtegidoDevuelve409() throws Exception {
        doThrow(new ProtectedTopicException("protegido")).when(service).delete("cine.reservas.eventos");
        mvc.perform(delete("/admin/topics/cine.reservas.eventos").header(KEY, "test-key")).andExpect(status().isConflict());
    }

    @Test
    void eliminarUnTopicoNormalDevuelve204() throws Exception {
        mvc.perform(delete("/admin/topics/cine.demo").header(KEY, "test-key")).andExpect(status().isNoContent());
    }
}
