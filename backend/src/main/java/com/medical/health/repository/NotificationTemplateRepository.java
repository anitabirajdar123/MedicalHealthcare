package com.medical.health.repository;

import com.medical.health.entity.NotificationTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, UUID> {

    Optional<NotificationTemplate> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    @Query("""
            SELECT t FROM NotificationTemplate t
            WHERE (:active IS NULL OR t.active = :active)
              AND (:search IS NULL
                   OR LOWER(t.code) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(t.description) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<NotificationTemplate> search(@Param("search") String search,
                                      @Param("active") Boolean active,
                                      Pageable pageable);
}
