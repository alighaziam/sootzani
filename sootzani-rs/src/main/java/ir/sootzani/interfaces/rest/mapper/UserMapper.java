package ir.sootzani.interfaces.rest.mapper;

import ir.sootzani.beans.model.UserSummary;
import ir.sootzani.infrastructure.jpa.entity.UserEntity;
import ir.sootzani.interfaces.rest.dto.UserDto;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface UserMapper {
    @org.mapstruct.Mapping(target = "id", expression = "java(ir.sootzani.interfaces.rest.util.EntityDtoMapper.uuidToString(entity.getId()))")
    UserDto toDto(UserEntity entity);
    
    UserDto toDto(UserSummary summary);
    
    List<UserDto> toDtos(List<UserEntity> entities);
    
    List<UserDto> toDtosFromSummary(List<UserSummary> summaries);
}


