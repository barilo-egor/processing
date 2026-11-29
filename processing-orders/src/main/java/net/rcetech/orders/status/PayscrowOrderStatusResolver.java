package net.rcetech.orders.status;

import net.rcetech.meta.orders.OrderStatus;
import org.springframework.stereotype.Component;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

import java.util.Optional;
import java.util.Set;

@Component
public class PayscrowOrderStatusResolver implements OrderStatusResolver {
    @Override
    public Set<ProviderAccount> getMerchants() {
        return Set.of(
                ProviderAccount.PAYSCROW, ProviderAccount.PAYSCROW_LOW, ProviderAccount.PAYSCROW_HIGH_CHECK,
                ProviderAccount.PAYSCROW_SIM, ProviderAccount.PAYSCROW_TRANSGRAN, ProviderAccount.PAYSCROW_WHITE_TRIANGLE
        );
    }

    @Override
    public Optional<OrderStatus> resolve(String status) {
        return Optional.ofNullable(
                switch (status) {
                    case "UNPAID" -> OrderStatus.NEW;
                    case "COMPLETED" -> OrderStatus.SUCCESS;
                    case "CANCELED_BY_SERVICE" -> OrderStatus.CANCELED;
                    case "CANCELED_BY_TIMEOUT" -> OrderStatus.TIMEOUT;
                    default -> null;
                }
        );
    }
}
