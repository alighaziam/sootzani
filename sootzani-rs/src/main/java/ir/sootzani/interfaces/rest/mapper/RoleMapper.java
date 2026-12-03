package ir.sootzani.interfaces.rest.mapper;

import ir.sootzani.infrastructure.jpa.entity.RoleEntity;
import ir.sootzani.interfaces.rest.dto.RoleDto;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface RoleMapper {
    RoleDto toDto(RoleEntity role);
}


