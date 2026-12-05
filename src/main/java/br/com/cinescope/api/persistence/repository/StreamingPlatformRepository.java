package br.com.cinescope.api.persistence.repository;

import br.com.cinescope.api.persistence.entity.StreamingPlatformEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StreamingPlatformRepository extends JpaRepository<StreamingPlatformEntity, Short> {

    List<StreamingPlatformEntity> findAllByActiveTrueOrderByIdAsc();

    List<StreamingPlatformEntity> findAllByActiveTrueAndCodeInOrderByIdAsc(Collection<String> codes);

    Optional<StreamingPlatformEntity> findByCode(String code);
}
