package net.rcetech.api.merchantdetails;

import net.rcetech.meta.orders.RequestMethod;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

/**
 * Ответ от merchant-details на получение реквизитов
 *
 * @param merchant мерчант, выдавший реквизиты
 * @param orderId идентификатор ордера в системе мерчанта
 * @param orderStatus статус ордера в системе мерчанта
 * @param amount сумма ордера(если мерчант обновил эту сумму)
 * @param details реквизиты для оплаты
 */
public record ApiDetailsResponse(
        ProviderAccount merchant,
        String orderId,
        String orderStatus,
        Integer amount,
        Details details
) {
    /**
     * Реквизиты для оплаты
     * @param requestMethod метод оплаты
     * @param details реквизиты
     * @param bank банк/оператор реквизита
     */
    public record Details(
            RequestMethod requestMethod,
            String details,
            String bank
    ) {}
}
