package net.rcetech.meta.orders;

import net.rcetech.meta.DictionaryField;
import org.springframework.stereotype.Component;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Component
public class MerchantDictionaryField implements DictionaryField {

    @Override
    public String getField() {
        return "ProviderAccount";
    }

    @Override
    public List<Map<String, Object>> getContent() {
        return Arrays.stream(ProviderAccount.values())
                .map(merchant -> Map.<String, Object>of(
                        "name", merchant.name(),
                        "displayName", merchant.getDisplayName())
                ).toList();
    }
}
