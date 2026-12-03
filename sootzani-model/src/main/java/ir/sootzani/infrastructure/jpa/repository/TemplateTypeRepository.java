package ir.sootzani.infrastructure.jpa.repository;

import ir.sootzani.core.repository.BaseRepository;
import ir.sootzani.infrastructure.jpa.entity.TemplateTypeEntity;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TemplateTypeRepository extends BaseRepository<TemplateTypeEntity, UUID> {
    
    @Override
    @NonNull
    List<TemplateTypeEntity> findAll();
    
    Optional<TemplateTypeEntity> findByCode(String code);
}



