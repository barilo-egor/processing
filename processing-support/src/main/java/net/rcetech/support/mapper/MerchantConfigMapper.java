package net.rcetech.support.mapper;

import com.google.protobuf.BoolValue;
import com.google.protobuf.Int32Value;
import lombok.extern.slf4j.Slf4j;
import net.rcetech.grpc.generated.ApiMerchantConfigItemGrpc;
import net.rcetech.grpc.generated.FindAllApiMerchantConfigsResponseGrpc;
import net.rcetech.grpc.generated.UpdateApiMerchantConfigItemGrpc;
import net.rcetech.meta.support.dto.MerchantConfigResponseDTO;
import net.rcetech.meta.support.dto.MerchantConfigUpdateDTO;
import org.springframework.stereotype.Component;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

import java.util.List;

/**
 * Маппер между DTO конфигурации мерчанта и gRPC-сообщениями.
 */
@Slf4j
@Component
public class MerchantConfigMapper {

    /**
     * Преобразует ответ FindAll в список DTO, пропуская конфигурации с неизвестным {@link ProviderAccount}.
     *
     * @param response gRPC-ответ со списком конфигураций
     * @return список DTO конфигураций
     */
    public List<MerchantConfigResponseDTO> merchantConfigsToList(FindAllApiMerchantConfigsResponseGrpc response) {
        return response.getConfigsList().stream()
                .filter(item -> item.getMerchant().isBlank() || parseMerchant(item.getMerchant()) != null)
                .map(this::grpcToDto)
                .toList();
    }

    /**
     * Преобразует gRPC-ответ в DTO.
     *
     * @param response gRPC-ответ конфигурации
     * @return DTO конфигурации
     */
    public MerchantConfigResponseDTO grpcToDto(ApiMerchantConfigItemGrpc response) {
        return new MerchantConfigResponseDTO(
                response.getId(),
                response.hasIsOn() ? response.getIsOn().getValue() : null,
                parseMerchant(response.getMerchant()),
                response.hasMaxAmount() ? response.getMaxAmount().getValue() : null,
                response.hasMinAmount() ? response.getMinAmount().getValue() : null,
                response.hasMerchantOrder() ? response.getMerchantOrder().getValue() : null,
                response.hasCurrency() ? response.getCurrency() : null,
                response.hasFamily() ? response.getFamily() : null
        );
    }

    private ProviderAccount parseMerchant(String merchantName) {
        if (merchantName == null || merchantName.isBlank()) {
            return null;
        }
        try {
            return ProviderAccount.valueOf(merchantName);
        } catch (IllegalArgumentException e) {
            log.warn("Пропущен неизвестный мерчант из gRPC ответа merchant-details: {}", merchantName);
            return null;
        }
    }

    /**
     * Собирает gRPC-запрос обновления из идентификатора и DTO с частичным обновлением.
     *
     * @param id        идентификатор конфигурации
     * @param updateDTO поля для обновления (только non-null попадают в запрос)
     * @return gRPC-запрос обновления
     */
    public UpdateApiMerchantConfigItemGrpc updateDtoToGrpc(Long id, MerchantConfigUpdateDTO updateDTO,
                                                           String ownerId, String ownerFiatCurrency) {
        UpdateApiMerchantConfigItemGrpc.Builder builder = UpdateApiMerchantConfigItemGrpc.newBuilder()
                .setId(id);
        if (ownerId != null && !ownerId.isBlank()) {
            builder.setOwnerId(ownerId);
        }
        if (ownerFiatCurrency != null && !ownerFiatCurrency.isBlank()) {
            builder.setOwnerFiatCurrency(ownerFiatCurrency);
        }

        if (updateDTO.isOn() != null) {
            builder.setIsOn(BoolValue.of(updateDTO.isOn()));
        }
        if (updateDTO.maxAmount() != null) {
            builder.setMaxAmount(Int32Value.of(updateDTO.maxAmount()));
        }
        if (updateDTO.minAmount() != null) {
            builder.setMinAmount(Int32Value.of(updateDTO.minAmount()));
        }
        if (updateDTO.merchantOrder() != null) {
            builder.setNewOrder(Int32Value.of(updateDTO.merchantOrder()));
        }
        if (updateDTO.swap() != null) {
            builder.setSwap(BoolValue.of(updateDTO.swap()));
        }

        return builder.build();
    }

}
