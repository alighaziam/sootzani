package ir.sootzani.infrastructure.jpa.repository;

import ir.sootzani.core.repository.BaseRepository;

import ir.sootzani.infrastructure.jpa.entity.TrustedServiceProviderEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TrustedServiceProviderRepository extends BaseRepository<TrustedServiceProviderEntity, UUID> {

    Optional<TrustedServiceProviderEntity> findByCode(String code);

    List<TrustedServiceProviderEntity> findByIsActiveTrueOrderByNameAsc();
}


