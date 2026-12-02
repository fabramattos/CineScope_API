package br.com.cinescope.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.cache.type=none",
        "management.health.redis.enabled=false"
})
@AutoConfigureMockMvc
class CineScopeApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoads() {
    }

    @Test
    void shouldExposePortugueseQueryParametersInOpenApiSpec() throws Exception {
        mockMvc.perform(get("/swagger.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/v1/streamings'].get.parameters[*].name")
                        .value(containsInAnyOrder(
                                "categorias",
                                "regiao",
                                "tipo",
                                "operador",
                                "ordenacao",
                                "anoInicio",
                                "anoFim"
                        )));
    }
}
