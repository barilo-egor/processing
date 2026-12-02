package net.rcetech.orders.status;

import net.rcetech.meta.orders.OrderStatus;
import org.springframework.stereotype.Component;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

import java.util.Optional;
import java.util.Set;

@Component
public class CanPayOrderStatusResolver implements OrderStatusResolver {
    @Override
    public Set<ProviderAccount> getMerchants() {
        return Set.of(ProviderAccount.CANPAY);
    }

    @Override
    public Optional<OrderStatus> resolve(String status) {
        return Optional.ofNullable(
                switch (status) {
                    case "AWAITING_EMAIL", "AWAITING_KYC", "KYC_PENDING", "PROCESSING_LINK", "PENDING" -> OrderStatus.NEW;
                    case "SUCCEEDED" -> OrderStatus.SUCCESS;
                    case "FAILED" -> OrderStatus.CANCELED;
                    case "EXPIRED" -> OrderStatus.TIMEOUT;
                    default -> null;
                }
        );
    }
}
