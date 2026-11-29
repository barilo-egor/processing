package net.rcetech.support.service;

import net.rcetech.meta.support.dto.MerchantConfigResponseDTO;
import net.rcetech.meta.support.dto.MerchantConfigUpdateDTO;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

import java.util.List;
import java.util.UUID;

@Service
@Profile("merchant-details-stub")
public class MerchantConfigServiceStub implements MerchantConfigService{
    @Override
    public List<MerchantConfigResponseDTO> findAll(UUID clientId) {
        return List.of(
                new MerchantConfigResponseDTO(1L, true, ProviderAccount.ALFA_TEAM, 10000, 100, 1, "RUB", "ALFA_TEAM"),
                new MerchantConfigResponseDTO(2L, true, ProviderAccount.FIAT_CUT, 4500, 500, 2, "RUB", "FIAT_CUT"),
                new MerchantConfigResponseDTO(3L, false, ProviderAccount.EXTASY_PAY, 10000, 100, 3, "RUB", "EXTASY_PAY"),
                new MerchantConfigResponseDTO(4L, true, ProviderAccount.ASGARD, 15000, 10000, 4, "RUB", "ASGARD")
        );
    }

    @Override
    public MerchantConfigResponseDTO update(Long id, MerchantConfigUpdateDTO updateDTO, String ownerId, String ownerFiatCurrency) {
        return new MerchantConfigResponseDTO(id, true, ProviderAccount.ALFA_TEAM, 10000, 100, 2, "RUB", "ALFA_TEAM");
    }
}
