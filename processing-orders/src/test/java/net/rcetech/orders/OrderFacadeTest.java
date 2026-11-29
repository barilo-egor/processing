package net.rcetech.orders;

import net.rcetech.domain.model.clients.Client;
import net.rcetech.domain.model.orders.Order;
import net.rcetech.domain.repository.clients.ClientRepository;
import net.rcetech.domain.repository.orders.OrderRepository;
import net.rcetech.domain.service.orders.OrderService;
import net.rcetech.domain.test.SharedMySQLContainer;
import net.rcetech.meta.config.MetaExecutorSpringConfig;
import net.rcetech.meta.exception.OrderStatusUpdateException;
import net.rcetech.meta.orders.OrderStatus;
import net.rcetech.meta.orders.OrderStatusChangeSource;
import net.rcetech.meta.orders.OrderStatusUpdatedEvent;
import net.rcetech.meta.orders.RequestMethod;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tgb.cryptoexchange.commons.enums.ProviderAccount;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({OrderFacade.class, OrderService.class, MetaExecutorSpringConfig.class, OrderFacadeTest.Configuration.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class OrderFacadeTest {

    @TestConfiguration
    static class Configuration {

        @Bean
        public OrderEventsRecorder orderEventsRecorder() {
            return new OrderEventsRecorder();
        }
    }

    static class OrderEventsRecorder {

        private final AtomicReference<Runnable> onFirstUpdate = new AtomicReference<>();

        private final List<OrderStatus> committedStatuses = new CopyOnWriteArrayList<>();

        @EventListener
        public void beforeCommit(OrderStatusUpdatedEvent event) {
            Runnable action = onFirstUpdate.getAndSet(null);
            if (action != null) {
                action.run();
            }
        }

        @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
        public void afterCommit(OrderStatusUpdatedEvent event) {
            committedStatuses.add(event.orderStatus());
        }

        void reset() {
            onFirstUpdate.set(null);
            committedStatuses.clear();
        }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        SharedMySQLContainer.register(registry);
    }

    @Autowired
    private OrderFacade orderFacade;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private OrderEventsRecorder orderEventsRecorder;

    @BeforeEach
    void setUp() {
        orderEventsRecorder.reset();
    }

    @AfterEach
    void tearDown() {
        orderRepository.deleteAll();
        clientRepository.deleteAll();
    }

    Order createNewOrder() {
        return createNewOrder(ProviderAccount.ALFA_TEAM, UUID.randomUUID().toString());
    }

    Order createNewOrder(ProviderAccount merchant, String merchantOrderId) {
        Client client = new Client();
        client.setId(UUID.randomUUID());
        client.setUsername("test" + client.getId());
        client.setRegisteredAt(Instant.now());
        clientRepository.save(client);
        Order order = new Order();
        order.setId(UUID.randomUUID());
        order.setCreatedAt(Instant.now());
        order.setExpiresAt(Instant.now().plusSeconds(900));
        order.setClient(client);
        order.setInternalId(UUID.randomUUID().toString());
        order.setStatus(OrderStatus.NEW);
        order.setAmount(5000);
        order.setMerchant(merchant);
        order.setMerchantOrderId(merchantOrderId);
        order.setMerchantOrderStatus("NEW");
        order.setMethod(RequestMethod.CARD);
        order.setDetails("1234 1234 1234 1234");
        order.setBank("ALFA");
        order.setCallbackUrl("https://google.com/callback");
        return orderRepository.save(order);
    }

    void runConcurrently(Order order, OrderStatus concurrentStatus, String concurrentMerchantStatus) {
        orderEventsRecorder.onFirstUpdate.set(() -> {
            AtomicReference<Throwable> error = new AtomicReference<>();
            Thread concurrent = Thread.ofPlatform().start(() -> {
                try {
                    orderFacade.routeOrder(concurrentStatus, order.getId(),
                            OrderStatusChangeSource.MERCHANT_CALLBACK, concurrentMerchantStatus);
                } catch (Throwable e) {
                    error.set(e);
                }
            });
            try {
                concurrent.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
            assertNull(error.get());
        });
    }

    List<OrderStatus> parseStatuses(String statuses) {
        return Arrays.stream(statuses.split("\\|")).map(OrderStatus::valueOf).toList();
    }

    @ParameterizedTest
    @CsvSource({
            "SUCCESS,PAID,SUCCESS,PAID_AGAIN,SUCCESS,SUCCESS,PAID",
            "CANCELED,CANCELED,CANCELED,DECLINED,CANCELED,CANCELED,CANCELED",
            "DISPUTE,DISPUTE,DISPUTE,ARBITRATION,DISPUTE,DISPUTE,DISPUTE",
            "TIMEOUT,EXPIRED,TIMEOUT,OUTDATED,TIMEOUT,TIMEOUT,EXPIRED",
            "CANCELED,CANCELED,SUCCESS,PAID,SUCCESS,CANCELED|SUCCESS,PAID",
            "TIMEOUT,EXPIRED,SUCCESS,PAID,SUCCESS,TIMEOUT|SUCCESS,PAID",
            "DISPUTE,DISPUTE,CANCELED,DECLINED,CANCELED,DISPUTE|CANCELED,DECLINED",
            "TIMEOUT,EXPIRED,CANCELED,DECLINED,TIMEOUT,TIMEOUT,EXPIRED"
    })
    @DisplayName("Метод должен повторить переход после OptimisticLock и применить таблицу переходов к статусу, установленному конкурентным КБ.")
    void routeOrder_shouldRetryAfterConcurrentUpdate(OrderStatus concurrentStatus, String concurrentMerchantStatus,
                                                     OrderStatus status, String merchantStatus,
                                                     OrderStatus expectedStatus, String expectedEvents,
                                                     String expectedMerchantStatus) {
        Order order = createNewOrder();
        runConcurrently(order, concurrentStatus, concurrentMerchantStatus);

        assertDoesNotThrow(() -> orderFacade.routeOrder(status, order.getId(),
                OrderStatusChangeSource.MERCHANT_CALLBACK, merchantStatus));

        Order actual = orderRepository.findById(order.getId()).orElseThrow();
        assertEquals(expectedStatus, actual.getStatus());
        assertEquals(expectedMerchantStatus, actual.getMerchantOrderStatus());
        assertEquals(parseStatuses(expectedEvents), orderEventsRecorder.committedStatuses);
    }

    @ParameterizedTest
    @CsvSource({
            "CANCELED,DECLINED",
            "DISPUTE,ARBITRATION"
    })
    @DisplayName("Метод должен выбросить OrderStatusUpdateException после повтора, если ордер был подтверждён конкурентным КБ.")
    void routeOrder_shouldRejectAfterConcurrentConfirmation(OrderStatus status, String merchantStatus) {
        Order order = createNewOrder();
        runConcurrently(order, OrderStatus.SUCCESS, "PAID");

        UUID orderId = order.getId();
        OrderStatusUpdateException exception = assertThrows(OrderStatusUpdateException.class,
                () -> orderFacade.routeOrder(status, orderId,
                        OrderStatusChangeSource.MERCHANT_CALLBACK, merchantStatus));

        assertEquals(OrderStatus.SUCCESS, exception.getStatusFrom());
        assertEquals(status, exception.getStatusTo());
        Order actual = orderRepository.findById(orderId).orElseThrow();
        assertEquals(OrderStatus.SUCCESS, actual.getStatus());
        assertEquals("PAID", actual.getMerchantOrderStatus());
        assertEquals(List.of(OrderStatus.SUCCESS), orderEventsRecorder.committedStatuses);
    }

    @ParameterizedTest
    @CsvSource({
            "PROCESSING",
            "WAITING_FOR_PAYMENT"
    })
    @DisplayName("Метод должен проигнорировать статус NEW без изменения ордера.")
    void routeOrder_shouldIgnoreNewStatus(String merchantOrderStatus) {
        Order order = createNewOrder();

        orderFacade.routeOrder(OrderStatus.NEW, order.getId(), OrderStatusChangeSource.MERCHANT_CALLBACK,
                merchantOrderStatus);

        Order actual = orderRepository.findById(order.getId()).orElseThrow();
        assertEquals(OrderStatus.NEW, actual.getStatus());
        assertEquals("NEW", actual.getMerchantOrderStatus());
        assertTrue(orderEventsRecorder.committedStatuses.isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
            "ALFA_TEAM,ASGARD,order-1",
            "FIAT_CUT,ONLY_PAYS,123456"
    })
    @DisplayName("Метод должен найти ордер своего мерчанта, если merchant order id совпадает у разных мерчантов.")
    void getOrderByIdOrMerchantOrderId_shouldFindOrderOfMerchant(ProviderAccount merchant, ProviderAccount otherMerchant,
                                                                  String merchantOrderId) {
        Order order = createNewOrder(merchant, merchantOrderId);
        Order otherOrder = createNewOrder(otherMerchant, merchantOrderId);

        assertEquals(order.getId(), orderFacade.getOrderByIdOrMerchantOrderId(merchant, merchantOrderId)
                .orElseThrow().getId());
        assertEquals(otherOrder.getId(), orderFacade.getOrderByIdOrMerchantOrderId(otherMerchant, merchantOrderId)
                .orElseThrow().getId());
    }

    @ParameterizedTest
    @CsvSource({
            "ALFA_TEAM,ASGARD",
            "FIAT_CUT,ONLY_PAYS"
    })
    @DisplayName("Метод не должен находить ордер по merchant order id другого мерчанта.")
    void getOrderByIdOrMerchantOrderId_shouldNotFindOrderOfOtherMerchant(ProviderAccount merchant, ProviderAccount otherMerchant) {
        Order order = createNewOrder(merchant, UUID.randomUUID().toString());

        assertTrue(orderFacade.getOrderByIdOrMerchantOrderId(otherMerchant, order.getMerchantOrderId()).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
            "ALFA_TEAM,ASGARD",
            "FIAT_CUT,ONLY_PAYS"
    })
    @DisplayName("Метод должен найти ордер по id только для его мерчанта.")
    void getOrderByIdOrMerchantOrderId_shouldFindOrderByIdOnlyForItsMerchant(ProviderAccount merchant,
                                                                               ProviderAccount otherMerchant) {
        Order order = createNewOrder(merchant, UUID.randomUUID().toString());

        assertEquals(order.getId(), orderFacade.getOrderByIdOrMerchantOrderId(merchant, order.getId().toString())
                .orElseThrow().getId());
        assertTrue(orderFacade.getOrderByIdOrMerchantOrderId(otherMerchant, order.getId().toString()).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
            "EXTASY_PAY_PDF,EXTASY_PAY",
            "EXTASY_PAY_QR_NSPK,EXTASY_PAY",
            "EXTASY_PAY,EXTASY_PAY_QR_VIET"
    })
    @DisplayName("Метод должен найти ордер мерчанта по КБ под именем другого мерчанта его семейства.")
    void getOrderByIdOrMerchantOrderId_shouldFindOrderOfMerchantFamily(ProviderAccount merchant, ProviderAccount callbackMerchant) {
        Order order = createNewOrder(merchant, UUID.randomUUID().toString());

        assertEquals(order.getId(), orderFacade.getOrderByIdOrMerchantOrderId(callbackMerchant,
                order.getMerchantOrderId()).orElseThrow().getId());
        assertEquals(order.getId(), orderFacade.getOrderByIdOrMerchantOrderId(callbackMerchant,
                order.getId().toString()).orElseThrow().getId());
    }
}
