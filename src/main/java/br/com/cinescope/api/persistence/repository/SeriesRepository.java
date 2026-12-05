package br.com.cinescope.api.persistence.repository;

import br.com.cinescope.api.persistence.entity.SeriesEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeriesRepository extends JpaRepository<SeriesEntity, Long> {
}
