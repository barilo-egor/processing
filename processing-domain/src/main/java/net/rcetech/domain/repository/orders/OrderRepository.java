package net.rcetech.domain.repository.orders;

import jakarta.persistence.LockModeType;
import net.rcetech.domain.model.orders.Order;
import net.rcetech.meta.orders.OrderStatus;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Transactional
public interface OrderRepository extends JpaRepository<Order, UUID>, JpaSpecificationExecutor<Order> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Order> findForUpdateById(UUID id);

    Optional<Order> findByMerchantInAndMerchantOrderId(Collection<ProviderAccount> merchants, String merchantOrderId);

    List<Order> findAllByStatusAndExpiresAtBefore(OrderStatus status, Instant now);

    List<Order> findAllByStatusAndCreatedAtBefore(OrderStatus status, Instant createdAt);

    boolean existsByInternalId(String internalId);

    boolean existsByIdAndClientId(UUID id, UUID clientId);

    <T> Optional<T> findByIdAndClientId(UUID id, UUID clientId, Class<T> projectionType);

    @Modifying
    @Query("delete from Order o where o.client.id = :clientId")
    int deleteAllByClientId(UUID clientId);
}
