package net.rcetech.orders.status;

import net.rcetech.meta.orders.OrderStatus;
import org.springframework.stereotype.Component;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

import java.util.Optional;
import java.util.Set;

@Component
public class LevelPayOrderStatusResolver implements OrderStatusResolver {
    @Override
    public Set<ProviderAccount> getMerchants() {
        return Set.of(
                ProviderAccount.MERIDIAN_PAY, ProviderAccount.MERIDIAN_PAY_HIGH_CHECK, ProviderAccount.MERIDIAN_PAY_LOW_CHECK,
                ProviderAccount.MERIDIAN_PAY_NSPK, ProviderAccount.MERIDIAN_PAY_SIM,
                ProviderAccount.PLATA_18, ProviderAccount.PLATA_PAYMENT
        );
    }

    @Override
    public Optional<OrderStatus> resolve(String status) {
        return Optional.ofNullable(
                switch (status) {
                    case "PENDING" -> OrderStatus.NEW;
                    case "SUCCESS" -> OrderStatus.SUCCESS;
                    case "FAIL" -> OrderStatus.CANCELED;
                    default -> null;
                }
        );
    }
}
