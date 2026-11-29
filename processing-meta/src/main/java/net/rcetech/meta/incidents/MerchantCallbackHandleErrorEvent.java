package net.rcetech.meta.incidents;

import tgb.cryptoexchange.commons.enums.ProviderAccount;

public record MerchantCallbackHandleErrorEvent(
        ProviderAccount merchant,
        String status,
        String statusDescription,
        String merchantOrderId,
        long errorTimestamp
) implements IncidentEvent {

    @Override
    public IncidentType type() {
        return IncidentType.MERCHANT_CALLBACK_HANDLE_ERROR;
    }
}
