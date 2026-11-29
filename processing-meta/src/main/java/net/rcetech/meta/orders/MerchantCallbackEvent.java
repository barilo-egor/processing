package net.rcetech.meta.orders;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import tgb.cryptoexchange.commons.enums.ProviderAccount;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.annotation.JsonDeserialize;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MerchantCallbackEvent {

    private String merchantOrderId;

    private String status;

    private String statusDescription;

    @JsonDeserialize(using = MerchantDeserializer.class)
    private ProviderAccount merchant;

    public static class MerchantDeserializer extends ValueDeserializer<ProviderAccount> {

        @Override
        public ProviderAccount deserialize(JsonParser p, DeserializationContext ctxt) {
            try {
                return ProviderAccount.valueOf(p.getValueAsString());
            } catch (IllegalArgumentException e) {
                return null;
            }
        }

    }

}
