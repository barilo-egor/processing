package net.rcetech.support.service;

import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;
import net.rcetech.grpc.generated.*;
import net.rcetech.meta.exception.BaseException;
import net.rcetech.meta.support.dto.MerchantConfigResponseDTO;
import net.rcetech.meta.support.dto.MerchantConfigUpdateDTO;
import net.rcetech.support.mapper.MerchantConfigMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Реализация сервиса конфигураций мерчантов через gRPC.
 */
@Slf4j
@Service
@Profile("!merchant-details-stub")
public class MerchantConfigServiceImpl implements MerchantConfigService {

    /** Бизнес-статусы, текст которых предназначен сотруднику (валидация в merchant-details). */
    private static final Set<io.grpc.Status.Code> EXPECTED_STATUSES = Set.of(
            io.grpc.Status.Code.FAILED_PRECONDITION,
            io.grpc.Status.Code.INVALID_ARGUMENT,
            io.grpc.Status.Code.NOT_FOUND);

    private final ApiMerchantConfigServiceGrpc.ApiMerchantConfigServiceBlockingStub configBlockingStub;

    private final MerchantConfigMapper merchantConfigMapper;

    public MerchantConfigServiceImpl(ApiMerchantConfigServiceGrpc.ApiMerchantConfigServiceBlockingStub configBlockingStub,
                                     MerchantConfigMapper merchantConfigMapper) {
        this.configBlockingStub = configBlockingStub;
        this.merchantConfigMapper = merchantConfigMapper;
    }

    @Override
    public List<MerchantConfigResponseDTO> findAll(UUID ownerId) {
        FindAllApiMerchantConfigsRequestGrpc request = FindAllApiMerchantConfigsRequestGrpc.newBuilder()
                .setOwnerId(ownerId.toString())
                .build();
        try {
            FindAllApiMerchantConfigsResponseGrpc response = configBlockingStub.findAll(request);
            return merchantConfigMapper.merchantConfigsToList(response);
        } catch (Exception ex) {
            throw mapGrpcException(ex, "findAll");
        }
    }

    @Override
    public MerchantConfigResponseDTO update(Long id, MerchantConfigUpdateDTO updateDTO, String ownerId, String ownerFiatCurrency) {
        UpdateApiMerchantConfigItemGrpc request = merchantConfigMapper.updateDtoToGrpc(id, updateDTO, ownerId, ownerFiatCurrency);
        try {
            ApiMerchantConfigItemGrpc response = configBlockingStub.update(request);
            return merchantConfigMapper.grpcToDto(response);
        } catch (Exception ex) {
            throw mapGrpcException(ex, "update");
        }
    }

    /**
     * Преобразует исключение gRPC-вызова в прикладное runtime-исключение.
     *
     * @param ex        перехваченное исключение
     * @param operation имя операции для логирования
     * @return runtime-исключение для проброса вызывающему коду
     */
    private RuntimeException mapGrpcException(Exception ex, String operation) {
        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
        if (cause instanceof StatusRuntimeException statusEx) {
            String description = statusEx.getStatus().getDescription();
            log.error("Системная gRPC ошибка от api-merchant-details при {}: код={}, описание={}",
                    operation, statusEx.getStatus().getCode(), description);
            // Сотруднику показываем текст только бизнес-ошибок валидации; детали
            // внутренних/сетевых сбоев остаются в логе.
            if (description != null && !description.isBlank()
                    && EXPECTED_STATUSES.contains(statusEx.getStatus().getCode())) {
                return new BaseException(description, statusEx);
            }
            return new BaseException("gRPC service error", statusEx);
        }
        log.error("Непредвиденная ошибка сети при вызове gRPC ({})", operation, ex);
        return new BaseException("System connection error", ex);
    }

}
