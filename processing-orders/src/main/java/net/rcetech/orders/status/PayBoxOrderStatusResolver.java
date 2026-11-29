package net.rcetech.orders.status;

import net.rcetech.meta.orders.OrderStatus;
import org.springframework.stereotype.Component;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

import java.util.Optional;
import java.util.Set;

@Component
public class PayBoxOrderStatusResolver implements OrderStatusResolver {
    @Override
    public Set<ProviderAccount> getMerchants() {
        return Set.of(
                ProviderAccount.HELLBIT, ProviderAccount.HELLBIT_BT, ProviderAccount.HELLBIT_RECEIPT,
                ProviderAccount.PRIME_WALLET, ProviderAccount.PRIME_WALLET_LOW_CHECK, ProviderAccount.PRIME_WALLET_HIGH_CHECK,
                ProviderAccount.PW_PAY,
                ProviderAccount.BIT_BOLIDE, ProviderAccount.BIT_BOLIDE_WT, ProviderAccount.BIT_BOLIDE_DEEP_LINK
        );
    }

    @Override
    public Optional<OrderStatus> resolve(String status) {
        return Optional.ofNullable(
                switch (status) {
                    case "UNDERPAID", "OVERPAID", "PROCESS" -> OrderStatus.NEW;
                    case "PAID" -> OrderStatus.SUCCESS;
                    case "CANCEL", "ERROR" -> OrderStatus.CANCELED;
                    case "EXPIRED" -> OrderStatus.TIMEOUT;
                    default -> null;
                }
        );
    }
}
