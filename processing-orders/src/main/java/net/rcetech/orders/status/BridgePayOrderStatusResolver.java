package net.rcetech.orders.status;

import net.rcetech.meta.orders.OrderStatus;
import org.springframework.stereotype.Component;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

import java.util.Optional;
import java.util.Set;

@Component
public class BridgePayOrderStatusResolver implements OrderStatusResolver {
    @Override
    public Set<ProviderAccount> getMerchants() {
        return Set.of(
                ProviderAccount.ALFA_TEAM, ProviderAccount.ALFA_TEAM_QR, ProviderAccount.ALFA_TEAM_WT,
                ProviderAccount.DEORA, ProviderAccount.DEORA_LOW_CHECK, ProviderAccount.DEORA_PDF, ProviderAccount.DEORA_SIM,
                ProviderAccount.EXTASY_PAY, ProviderAccount.EXTASY_PAY_PDF, ProviderAccount.EXTASY_PAY_QR_NSPK, ProviderAccount.EXTASY_PAY_QR_VIET,
                ProviderAccount.GEO_TRANSFER,
                ProviderAccount.ONYX_PAY,
                ProviderAccount.ROSTRAST,
                ProviderAccount.SOUZ, ProviderAccount.SOUZ_PDF, ProviderAccount.SOUZ_SBP_QR, ProviderAccount.SOUZ_SIM,
                ProviderAccount.STORM_TRADE, ProviderAccount.STORM_TRADE_13
        );
    }

    @Override
    public Optional<OrderStatus> resolve(String status) {
        return Optional.ofNullable(
                switch (status) {
                    case "NEW" -> OrderStatus.NEW;
                    case "PAID" -> OrderStatus.SUCCESS;
                    case "CANCELED" -> OrderStatus.CANCELED;
                    case "EXPIRED" -> OrderStatus.TIMEOUT;
                    case "DISPUTE" -> OrderStatus.DISPUTE;
                    default -> null;
                }
        );
    }
}
