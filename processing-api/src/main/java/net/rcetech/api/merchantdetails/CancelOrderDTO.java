package net.rcetech.api.merchantdetails;

import net.rcetech.meta.orders.RequestMethod;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

public record CancelOrderDTO(ProviderAccount merchant, String merchantOrderId, RequestMethod method) {

}
