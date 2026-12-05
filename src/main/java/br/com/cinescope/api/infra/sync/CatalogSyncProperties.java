package br.com.cinescope.api.infra.sync;

import br.com.cinescope.api.dto.request.SearchRegion;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@ConfigurationProperties(prefix = "cinescope.sync")
public class CatalogSyncProperties {

    private boolean schedulerEnabled = false;
    private String cron = "0 0 3 * * *";
    private long requestDelayMs = 80L;
    private String adminToken = "";
    private List<SearchRegion> regions = List.of(SearchRegion.BR, SearchRegion.US);
    private LocalDate fallbackMinDate = LocalDate.of(1900, 1, 1);
}
