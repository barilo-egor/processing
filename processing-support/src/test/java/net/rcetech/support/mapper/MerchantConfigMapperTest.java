package net.rcetech.support.mapper;

import net.rcetech.grpc.generated.ApiMerchantConfigItemGrpc;
import net.rcetech.grpc.generated.FindAllApiMerchantConfigsResponseGrpc;
import net.rcetech.grpc.generated.UpdateApiMerchantConfigItemGrpc;
import net.rcetech.meta.support.dto.MerchantConfigResponseDTO;
import net.rcetech.meta.support.dto.MerchantConfigUpdateDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MerchantConfigMapperTest {

    private final MerchantConfigMapper mapper = new MerchantConfigMapper();

    @ParameterizedTest(name = "id={0}, merchantOrder={1}, swap={2}")
    @CsvSource({
            "1, 3, true",
            "7, 1, false",
            "12, 5, true"
    })
    @DisplayName("Должен передать в gRPC-запрос новую очерёдность и признак обмена местами.")
    void updateDtoToGrpc_shouldMapOrderAndSwap(long id, int merchantOrder, boolean swap) {
        UpdateApiMerchantConfigItemGrpc grpc = mapper.updateDtoToGrpc(
                id, new MerchantConfigUpdateDTO(null, null, null, merchantOrder, swap), null, null);

        assertThat(grpc.getId()).isEqualTo(id);
        assertThat(grpc.getNewOrder().getValue()).isEqualTo(merchantOrder);
        assertThat(grpc.hasSwap()).isTrue();
        assertThat(grpc.getSwap().getValue()).isEqualTo(swap);
    }

    @ParameterizedTest(name = "id={0}, merchantOrder={1}")
    @CsvSource({
            "2, 4",
            "9, 1"
    })
    @DisplayName("Не должен заполнять признак обмена местами, если он не передан.")
    void updateDtoToGrpc_shouldNotSetSwapIfNull(long id, int merchantOrder) {
        UpdateApiMerchantConfigItemGrpc grpc = mapper.updateDtoToGrpc(
                id, new MerchantConfigUpdateDTO(null, null, null, merchantOrder, null), null, null);

        assertThat(grpc.getNewOrder().getValue()).isEqualTo(merchantOrder);
        assertThat(grpc.hasSwap()).isFalse();
    }

    @Test
    @DisplayName("Метод должен пропускать конфигурации с неизвестным ProviderAccount в списке.")
    void merchantConfigsToList_shouldSkipUnknownAccounts() {
        FindAllApiMerchantConfigsResponseGrpc response = FindAllApiMerchantConfigsResponseGrpc.newBuilder()
                .addConfigs(ApiMerchantConfigItemGrpc.newBuilder().setId(1L).setMerchant(ProviderAccount.ALFA_TEAM.name()).build())
                .addConfigs(ApiMerchantConfigItemGrpc.newBuilder().setId(2L).setMerchant("EXTASY_PAY_QR").build())
                .addConfigs(ApiMerchantConfigItemGrpc.newBuilder().setId(3L).setMerchant("FUTURE_PROVIDER").build())
                .build();

        List<MerchantConfigResponseDTO> result = mapper.merchantConfigsToList(response);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().merchant()).isEqualTo(ProviderAccount.ALFA_TEAM);
    }

    @Test
    @DisplayName("Метод должен возвращать null для поля merchant при неизвестном ProviderAccount.")
    void grpcToDto_shouldReturnNullMerchantWhenUnknown() {
        ApiMerchantConfigItemGrpc item = ApiMerchantConfigItemGrpc.newBuilder()
                .setId(5L)
                .setMerchant("REMOVED_ACCOUNT")
                .build();

        MerchantConfigResponseDTO dto = mapper.grpcToDto(item);

        assertThat(dto.id()).isEqualTo(5L);
        assertThat(dto.merchant()).isNull();
    }
}
