package net.rcetech.orders.status;

import net.rcetech.meta.orders.OrderStatus;
import org.springframework.stereotype.Component;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

import java.util.Optional;
import java.util.Set;

@Component
public class GoatXOrderStatusResolver implements OrderStatusResolver {
    @Override
    public Set<ProviderAccount> getMerchants() {
        return Set.of(
                ProviderAccount.GOAT_X, ProviderAccount.GOAT_X_SIM
        );
    }

    @Override
    public Optional<OrderStatus> resolve(String status) {
        return Optional.ofNullable(
                switch (status) {
                    case "PENDING" -> OrderStatus.NEW;
                    case "CONFIRMED" -> OrderStatus.SUCCESS;
                    case "CANCELED" -> OrderStatus.CANCELED;
                    case "DISPUTE" -> OrderStatus.DISPUTE;
                    default -> null;
                }
        );
    }
}
