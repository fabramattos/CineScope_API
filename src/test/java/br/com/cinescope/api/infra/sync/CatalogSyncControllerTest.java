package br.com.cinescope.api.infra.sync;

import br.com.cinescope.api.infra.exception.GlobalExceptionHandler;
import br.com.cinescope.api.persistence.repository.CatalogSyncRunRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = CatalogSyncController.class,
        properties = {
                "spring.cache.type=none",
                "cinescope.sync.admin-token=secret-sync-token"
        }
)
@Import({GlobalExceptionHandler.class, CatalogSyncProperties.class})
class CatalogSyncControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CatalogSyncService catalogSyncService;

    @MockitoBean
    private CatalogSyncRunRepository syncRunRepository;

    @Test
    void shouldReturn401WhenSyncTokenIsMissingOrInvalid() throws Exception {
        mockMvc.perform(post("/internal/sync"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/internal/sync").header("X-Sync-Token", "wrong-token"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(catalogSyncService);
    }

    @Test
    void shouldReturn202WhenSyncStartsWithValidToken() throws Exception {
        when(catalogSyncService.triggerAsyncSync()).thenReturn(true);

        mockMvc.perform(post("/internal/sync").header("X-Sync-Token", "secret-sync-token"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.message").value("Catalog sync started in background"));
    }

    @Test
    void shouldReturn409WhenSyncIsAlreadyRunning() throws Exception {
        when(catalogSyncService.triggerAsyncSync()).thenReturn(false);

        mockMvc.perform(post("/internal/sync").header("X-Sync-Token", "secret-sync-token"))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturnSyncStatusWhenAuthorized() throws Exception {
        when(catalogSyncService.isSyncInProgress()).thenReturn(false);
        when(syncRunRepository.findTop20RecentWithPlatform()).thenReturn(List.of());

        mockMvc.perform(get("/internal/sync/status").header("X-Sync-Token", "secret-sync-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.running").value(false))
                .andExpect(jsonPath("$.recentRuns").isArray());
    }
}
