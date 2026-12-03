package ir.sootzani.infrastructure.jpa.repository;

import ir.sootzani.infrastructure.jpa.entity.ServiceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ServiceRepository extends JpaRepository<ServiceEntity, UUID> {
    
    Optional<ServiceEntity> findByCode(String code);
    
    boolean existsByCode(String code);
}

