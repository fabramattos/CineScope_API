package br.com.cinescope.api.persistence.repository;

import br.com.cinescope.api.persistence.entity.CatalogSyncRunEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CatalogSyncRunRepository extends JpaRepository<CatalogSyncRunEntity, Long> {

    @Query("SELECT r FROM CatalogSyncRunEntity r JOIN FETCH r.platform ORDER BY r.startedAt DESC")
    List<CatalogSyncRunEntity> findRecentWithPlatform(Pageable pageable);
}
