package net.rcetech.domain.model.orders;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

import static org.assertj.core.api.Assertions.assertThat;

class ProviderAccountConverterTest {

    private final ProviderAccountConverter converter = new ProviderAccountConverter();

    @Test
    @DisplayName("Конвертер должен преобразовывать известное имя ProviderAccount в enum и обратно.")
    void shouldConvertKnownAccount() {
        assertThat(converter.convertToDatabaseColumn(ProviderAccount.EXTASY_PAY)).isEqualTo("EXTASY_PAY");
        assertThat(converter.convertToEntityAttribute("EXTASY_PAY")).isEqualTo(ProviderAccount.EXTASY_PAY);
    }

    @Test
    @DisplayName("Конвертер должен возвращать null для удалённого или неизвестного значения в БД.")
    void shouldReturnNullForUnknownAccount() {
        assertThat(converter.convertToEntityAttribute("EXTASY_PAY_QR")).isNull();
        assertThat(converter.convertToEntityAttribute("")).isNull();
        assertThat(converter.convertToEntityAttribute(null)).isNull();
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
    }
}
