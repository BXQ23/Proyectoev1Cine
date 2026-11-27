package com.cine.benja.cine_backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Este test es minimo: solo verifica que el contexto de Spring levante sin errores
// (es decir, que todas las entidades, repositorios y controllers esten bien conectados).
// La pauta pide "responder a pruebas basicas", esto cubre el piso minimo.
@SpringBootTest(properties = {"app.auth.mode=dev", "spring.rabbitmq.listener.simple.auto-startup=false", "spring.rabbitmq.dynamic=false", "spring.kafka.listener.auto-startup=false"})
class CineBackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
