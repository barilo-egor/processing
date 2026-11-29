package net.rcetech.orders.status;

import net.rcetech.meta.orders.OrderStatus;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

import java.util.Optional;
import java.util.Set;

public interface OrderStatusResolver {

    Set<ProviderAccount> getMerchants();

    Optional<OrderStatus> resolve(String status);
}
