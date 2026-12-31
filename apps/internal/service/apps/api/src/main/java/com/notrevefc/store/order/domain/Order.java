package com.notrevefc.store.order.domain;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.member.AddressDetails;
import com.notrevefc.store.order.OrderInfo;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 주문한 때의 상품, 금액, 배송지를 그대로 간직하고, 만든 뒤에는 상태만 바뀐다. */
@Entity
@Table(name = "orders")
public class Order {

    private static final Duration PAYMENT_TIME = Duration.ofMinutes(10);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String orderNumber;

    private Long memberId;

    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private OrderStatus status;

    private int itemsAmount;

    private int shippingFee;

    private int totalAmount;

    @Embedded
    private AddressDetails address;

    private Instant customisationAgreedAt;

    private Instant expiresAt;

    private Instant createdAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST)
    @OrderBy("id")
    private List<OrderItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST)
    @OrderBy("id")
    private List<OrderStatusChange> statusChanges = new ArrayList<>();

    protected Order() {
    }

    /** @param customisationAgreed 마킹이나 배지가 있으면 결제 후 취소할 수 없다는 데 동의했는지 */
    public Order(long memberId, String idempotencyKey, AddressDetails address, List<OrderItem> items,
            boolean customisationAgreed) {
        boolean customised = isCustomised(items);
        if (customised && !customisationAgreed) {
            throw new BusinessException(OrderErrorCode.CUSTOMISATION_AGREEMENT_REQUIRED);
        }
        // DB에 저장되는 단위로 맞춰, 만든 직후와 다시 조회했을 때의 시각이 같게 한다.
        this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        this.expiresAt = createdAt.plus(PAYMENT_TIME);
        this.customisationAgreedAt = customised ? createdAt : null;
        this.orderNumber = OrderNumber.generate(createdAt);
        this.memberId = memberId;
        this.idempotencyKey = idempotencyKey;
        this.address = address;
        items.forEach(item -> item.belongTo(this));
        this.items.addAll(items);
        this.itemsAmount = items.stream().mapToInt(OrderItem::getAmount).sum();
        this.shippingFee = ShippingRegion.of(address.countryCode()).fee();
        this.totalAmount = itemsAmount + shippingFee;
        this.status = OrderStatus.PENDING_PAYMENT;
        this.statusChanges.add(new OrderStatusChange(this, null, status, null, memberId));
    }

    /** 마킹이나 배지가 있으면 반드시 마킹 제작을 거쳐 발송하고, 없으면 거치지 않는다. */
    public boolean canChangeTo(OrderStatus next) {
        if (status == OrderStatus.PREPARING
                && next == (isCustomised() ? OrderStatus.SHIPPED : OrderStatus.MARKING)) {
            return false;
        }
        return status.canChangeTo(next);
    }

    /** 마킹이나 배지가 있는 항목이 하나라도 있는지. */
    public boolean isCustomised() {
        return isCustomised(items);
    }

    private static boolean isCustomised(List<OrderItem> items) {
        return items.stream().anyMatch(OrderItem::isCustomised);
    }

    /** @param memberId 시스템이 바꾸면 {@code null} */
    public void changeStatus(OrderStatus next, String reason, Long memberId) {
        if (!canChangeTo(next)) {
            throw new IllegalStateException("%s 주문을 %s로 바꿀 수 없습니다: %d".formatted(status, next, id));
        }
        statusChanges.add(new OrderStatusChange(this, status, next, reason, memberId));
        status = next;
    }

    /** 옵션 ID별 수량. 마킹이나 배지만 다른 항목은 합친다. */
    public Map<Long, Integer> quantities() {
        return quantities(items);
    }

    /**
     * 지금 취소하면 다시 팔 수 있는 옵션 ID별 수량. 마킹 제작 중이면 이미 마킹했을 수 있으므로
     * 마킹이나 배지가 있는 항목을 뺀다.
     */
    public Map<Long, Integer> restockableQuantities() {
        if (status != OrderStatus.MARKING) {
            return quantities();
        }
        return quantities(items.stream().filter(item -> !item.isCustomised()).toList());
    }

    private static Map<Long, Integer> quantities(List<OrderItem> items) {
        return items.stream()
                .collect(Collectors.groupingBy(OrderItem::getVariantId, Collectors.summingInt(OrderItem::getQuantity)));
    }

    /** 주문한 장바구니 항목 ID별 수량. 항목 ID를 저장하기 전에 만든 주문은 비어 있다. */
    public Map<Long, Integer> cartItemQuantities() {
        return items.stream()
                .filter(item -> item.getCartItemId() != null)
                .collect(Collectors.toMap(OrderItem::getCartItemId, OrderItem::getQuantity));
    }

    /** 다른 모듈에 알릴 내용. */
    public OrderInfo info() {
        return new OrderInfo(id, orderNumber, memberId, items.stream()
                .map(item -> new OrderInfo.Line(item.getProductName(), item.getSize(), item.getMarkingName(),
                        item.getMarkingNumber(), item.getBadgeName(), item.getQuantity(), item.getAmount()))
                .toList(), shippingFee, totalAmount);
    }

    public Long getId() {
        return id;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public Long getMemberId() {
        return memberId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public int getItemsAmount() {
        return itemsAmount;
    }

    public int getShippingFee() {
        return shippingFee;
    }

    public int getTotalAmount() {
        return totalAmount;
    }

    public AddressDetails getAddress() {
        return address;
    }

    /** 마킹이나 배지가 없으면 {@code null}. */
    public Instant getCustomisationAgreedAt() {
        return customisationAgreedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    /** 장바구니에 담은 순서로 반환한다. */
    public List<OrderItem> getItems() {
        return List.copyOf(items);
    }

    /** 오래된 순서로 반환한다. */
    public List<OrderStatusChange> getStatusChanges() {
        return List.copyOf(statusChanges);
    }
}
