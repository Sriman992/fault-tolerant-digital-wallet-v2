
package com.wallet.eureka;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.core.env.Environment;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
    classes = SoAprojectEurekaServerApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "eureka.client.register-with-eureka=false",
        "eureka.client.fetch-registry=false",
        "eureka.server.enable-self-preservation=false"
    }
)
class SoAprojectEurekaServerApplicationTests {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private Environment environment;

    @Test
    void contextLoads() {
        assertNotNull(restTemplate);
    }

    @Test
    void applicationNameIsConfigured() {
        assertEquals(
            "SOAproject-eureka-server",
            environment.getProperty("spring.application.name")
        );
    }

    @Test
    void eurekaDashboardIsAccessible() {

        ResponseEntity<String> response =
                restTemplate.getForEntity("/", String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().contains("Eureka"));
    }

    @Test
    void eurekaRegistryApiIsAccessible() {

        ResponseEntity<String> response =
                restTemplate.getForEntity("/eureka/apps", String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
    }
}
