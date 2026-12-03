package ir.sootzani.interfaces.rest.dto;

import ir.sootzani.infrastructure.jpa.entity.TemplateTypeEntity;

import java.util.List;

public record TemplateFieldsResponseDto(
        List<TemplateFieldWithRelationDto> fields,
        List<TemplateTypeEntity> templateTypes
) {
}


