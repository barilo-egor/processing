package net.rcetech.meta.support.dto;

import tgb.cryptoexchange.commons.enums.ProviderAccount;

public record MerchantConfigResponseDTO(
        Long id,
        Boolean isOn,
        ProviderAccount merchant,
        Integer maxAmount,
        Integer minAmount,
        Integer merchantOrder,
        String currency,
        String family
) {}
