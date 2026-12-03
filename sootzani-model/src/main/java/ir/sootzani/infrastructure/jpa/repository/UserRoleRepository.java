package ir.sootzani.infrastructure.jpa.repository;

import ir.sootzani.core.repository.BaseRepository;

import ir.sootzani.infrastructure.jpa.entity.UserRoleEntity;

import java.util.List;
import java.util.UUID;

public interface UserRoleRepository extends BaseRepository<UserRoleEntity, UserRoleEntity.Pk> {
    List<UserRoleEntity> findByUserId(UUID userId);
    List<UserRoleEntity> findByRoleId(UUID roleId);
}



