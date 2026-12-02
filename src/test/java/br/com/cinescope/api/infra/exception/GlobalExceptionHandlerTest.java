package br.com.cinescope.api.infra.exception;

import br.com.cinescope.api.entity.CategoryOperator;
import br.com.cinescope.api.entity.SortOption;
import jakarta.validation.Valid;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = GlobalExceptionHandlerTest.DummyTestController.class, properties = "spring.cache.type=none")
@Import({GlobalExceptionHandler.class, GlobalExceptionHandlerTest.DummyTestController.class})
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @RestController
    static class DummyTestController {

        record JsonPayload(CategoryOperator operator, SortOption sortBy) {
        }

        @PostMapping("/test/json-enum")
        String postJson(@Valid @RequestBody JsonPayload payload) {
            return payload.operator().name();
        }

        @GetMapping("/test/param-enum")
        String getParam(@RequestParam CategoryOperator operator) {
            return operator.name();
        }

        @GetMapping("/test/external-error")
        String triggerExternalError() {
            throw new ExternalCommunicationException(ErrorCodes.EXTERNAL_API_AUTH_ERROR, ErrorCodes.ARG_TMDB, 401);
        }
    }

    @Test
    void shouldReturn400WithAcceptedValuesWhenJsonEnumDeserializationFails() throws Exception {
        mockMvc.perform(post("/test/json-enum")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"operator\":\"XOR\",\"sortBy\":\"NOTA\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage", containsString("XOR")))
                .andExpect(jsonPath("$.errorMessage", containsString("operator")))
                .andExpect(jsonPath("$.errorMessage", containsString("[OR, AND]")));
    }

    @Test
    void shouldReturn400WithAcceptedValuesWhenRequestParamEnumMismatchOccurs() throws Exception {
        mockMvc.perform(get("/test/param-enum").param("operator", "INVALID"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage", containsString("INVALID")))
                .andExpect(jsonPath("$.errorMessage", containsString("operator")))
                .andExpect(jsonPath("$.errorMessage", containsString("[OR, AND]")));
    }

    @Test
    void shouldReturn502WithFormattedErrorMessageWhenExternalCommunicationFails() throws Exception {
        mockMvc.perform(get("/test/external-error"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.errorMessage", containsString("HTTP 401")));
    }

    @Test
    void shouldReturn405WhenHttpMethodIsNotSupported() throws Exception {
        mockMvc.perform(post("/test/param-enum"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.errorMessage", containsString("POST")));
    }
}
