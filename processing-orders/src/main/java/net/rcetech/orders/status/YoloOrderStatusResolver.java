package net.rcetech.orders.status;

import net.rcetech.meta.orders.OrderStatus;
import org.springframework.stereotype.Component;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

import java.util.Optional;
import java.util.Set;

@Component
public class YoloOrderStatusResolver implements OrderStatusResolver {
    @Override
    public Set<ProviderAccount> getMerchants() {
        return Set.of(
                ProviderAccount.YOLO, ProviderAccount.YOLO_SIM
        );
    }

    @Override
    public Optional<OrderStatus> resolve(String status) {
        return Optional.ofNullable(
                switch (status) {
                    case "CREATED", "PENDING" -> OrderStatus.NEW;
                    case "COMPLETED" -> OrderStatus.SUCCESS;
                    case "FAILED", "CANCELED" -> OrderStatus.CANCELED;
                    case "EXPIRED" -> OrderStatus.TIMEOUT;
                    case "DISPUTE" -> OrderStatus.DISPUTE;
                    default -> null;
                }
        );
    }
}
