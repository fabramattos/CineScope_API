package br.com.cinescope.api.persistence.repository;

import br.com.cinescope.api.persistence.entity.MovieEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovieRepository extends JpaRepository<MovieEntity, Long> {
}
