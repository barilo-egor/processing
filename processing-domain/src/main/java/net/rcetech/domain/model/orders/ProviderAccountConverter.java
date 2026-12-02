package net.rcetech.domain.model.orders;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.extern.slf4j.Slf4j;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

/**
 * JPA-конвертер {@link ProviderAccount} для безопасного чтения исторических ордеров
 * с удалёнными или переименованными константами мерчантов.
 */
@Slf4j
@Converter(autoApply = true)
public class ProviderAccountConverter implements AttributeConverter<ProviderAccount, String> {

    @Override
    public String convertToDatabaseColumn(ProviderAccount attribute) {
        return attribute == null ? null : attribute.name();
    }

    @Override
    public ProviderAccount convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return null;
        }
        try {
            return ProviderAccount.valueOf(dbData);
        } catch (IllegalArgumentException e) {
            log.warn("Неизвестная константа ProviderAccount в БД: {}", dbData);
            return null;
        }
    }
}
