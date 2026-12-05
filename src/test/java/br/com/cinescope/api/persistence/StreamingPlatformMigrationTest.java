package br.com.cinescope.api.persistence;

import br.com.cinescope.api.entity.AccessType;
import br.com.cinescope.api.persistence.entity.StreamingPlatformEntity;
import br.com.cinescope.api.persistence.repository.StreamingPlatformRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.cache.type=none",
        "management.health.redis.enabled=false"
})
@Transactional(readOnly = true)
class StreamingPlatformMigrationTest {

    @Autowired
    private StreamingPlatformRepository platformRepository;

    @Test
    void shouldSeedAllPaidStreamingPlatformsWithAccessTypeAndBaseDependencies() {
        List<StreamingPlatformEntity> activePlatforms = platformRepository.findAllByActiveTrueOrderByIdAsc();
        assertEquals(13, activePlatforms.size());

        Map<String, StreamingPlatformEntity> byCode = activePlatforms.stream()
                .collect(Collectors.toMap(StreamingPlatformEntity::getCode, Function.identity()));

        // Existing V1 platforms updated with standalone access and reference prices
        assertEquals(AccessType.STANDALONE, byCode.get("NETFLIX").getAccessType());
        assertEquals(new BigDecimal("51.90"), byCode.get("NETFLIX").getReferenceMonthlyPrice());
        assertEquals(new BigDecimal("19.90"), byCode.get("PRIME_VIDEO").getReferenceMonthlyPrice());

        // New standalone paid SVOD platforms
        for (String standaloneCode : List.of("GLOBOPLAY", "APPLE_TV_PLUS", "PARAMOUNT_PLUS", "MUBI", "CRUNCHYROLL", "LOOKE")) {
            StreamingPlatformEntity platform = byCode.get(standaloneCode);
            assertNotNull(platform, "Missing platform " + standaloneCode);
            assertEquals(AccessType.STANDALONE, platform.getAccessType());
            assertNull(platform.getParentPlatform());
            assertNotNull(platform.getReferenceMonthlyPrice());
        }
        assertEquals("350", byCode.get("APPLE_TV_PLUS").getTmdbProviderIds());
        assertEquals("531|2303|2616", byCode.get("PARAMOUNT_PLUS").getTmdbProviderIds());

        // New add-on paid channels requiring a base platform subscription
        for (String addonCode : List.of("TELECINE", "UNIVERSAL_PLUS", "MGM_PLUS")) {
            StreamingPlatformEntity addon = byCode.get(addonCode);
            assertNotNull(addon, "Missing add-on " + addonCode);
            assertEquals(AccessType.ADDON, addon.getAccessType());
            assertNotNull(addon.getParentPlatform());
            assertEquals("PRIME_VIDEO", addon.getParentPlatform().getCode());
            assertNotNull(addon.getAlternativeBasePlatforms());
            assertNotNull(addon.getReferenceMonthlyPrice());
        }
        assertEquals("2156", byCode.get("TELECINE").getTmdbProviderIds());
        assertEquals("1889", byCode.get("UNIVERSAL_PLUS").getTmdbProviderIds());
        assertEquals("34|583|636|2141|2142", byCode.get("MGM_PLUS").getTmdbProviderIds());
    }
}
