package br.com.cinescope.api.persistence.repository;

import br.com.cinescope.api.persistence.entity.CategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<CategoryEntity, Short> {
}
