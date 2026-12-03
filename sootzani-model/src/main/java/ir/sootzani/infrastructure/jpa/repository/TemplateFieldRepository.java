package ir.sootzani.infrastructure.jpa.repository;

import ir.sootzani.core.repository.BaseRepository;
import ir.sootzani.infrastructure.jpa.entity.TemplateFieldEntity;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface TemplateFieldRepository extends BaseRepository<TemplateFieldEntity, UUID> {
}





