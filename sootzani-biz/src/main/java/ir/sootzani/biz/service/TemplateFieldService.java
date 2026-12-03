package ir.sootzani.biz.service;

import ir.sootzani.core.service.BaseServiceImpl;
import ir.sootzani.infrastructure.jpa.entity.TemplateFieldEntity;
import ir.sootzani.infrastructure.jpa.repository.TemplateFieldRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class TemplateFieldService extends BaseServiceImpl<TemplateFieldEntity, UUID> {
    public TemplateFieldService(TemplateFieldRepository repository) {
        super(repository);
    }
}





