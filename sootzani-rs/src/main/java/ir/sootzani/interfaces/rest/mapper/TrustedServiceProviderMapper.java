package ir.sootzani.interfaces.rest.mapper;

import ir.sootzani.infrastructure.jpa.entity.TrustedServiceProviderEntity;
import ir.sootzani.interfaces.rest.dto.TrustedServiceProviderDto;
import org.springframework.stereotype.Component;

@Component
public class TrustedServiceProviderMapper {

    public TrustedServiceProviderDto toDto(TrustedServiceProviderEntity entity) {
        return new TrustedServiceProviderDto(
                entity.getId().toString(),
                entity.getCode(),
                entity.getName(),
                entity.getContactName(),
                entity.getContactPhone(),
                entity.getContactEmail(),
                entity.getWebsite(),
                entity.getIsActive()
        );
    }
}


