package net.rcetech.meta.billing.dto;

import net.rcetech.meta.serialize.InstantToMillisSerializer;
import tgb.cryptoexchange.commons.enums.ProviderAccount;
import tools.jackson.databind.annotation.JsonSerialize;

import java.time.Instant;
import java.util.UUID;

public record MerchantCallbackResponse(
        Long id,
        @JsonSerialize(using = InstantToMillisSerializer.class)
        Instant createdAt,
        @JsonSerialize(using = InstantToMillisSerializer.class)
        Instant processedAt,
        UUID orderId,
        ProviderAccount merchant,
        String merchantOrderId,
        String status,
        String statusDescription
) {}
