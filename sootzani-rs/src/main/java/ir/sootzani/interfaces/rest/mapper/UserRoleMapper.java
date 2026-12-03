package ir.sootzani.interfaces.rest.mapper;

import ir.sootzani.infrastructure.jpa.entity.UserRoleEntity;
import ir.sootzani.interfaces.rest.dto.UserRoleDto;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface UserRoleMapper {
    UserRoleDto toDto(UserRoleEntity entity);
    
    List<UserRoleDto> toDtos(List<UserRoleEntity> entities);
}


