package com.notrevefc.store.notification.application;

import com.notrevefc.store.member.Members;
import com.notrevefc.store.notification.domain.EmailType;
import com.notrevefc.store.order.OrderCancelled;
import com.notrevefc.store.order.OrderInfo;
import com.notrevefc.store.order.OrderPaid;
import com.notrevefc.store.order.OrderShipped;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 주문이 바뀐 트랜잭션에서 고객에게 보낼 메일을 저장한다. 실제로 보내는 일은 {@link EmailJob}이 한다. */
@Component
class OrderEmailListener {

    private final EmailService emailService;
    private final Members members;

    OrderEmailListener(EmailService emailService, Members members) {
        this.emailService = emailService;
        this.members = members;
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(OrderPaid event) {
        register(event.order(), EmailType.ORDER_PAID, OrderEmailContent.of(event));
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(OrderShipped event) {
        register(event.order(), EmailType.ORDER_SHIPPED, OrderEmailContent.of(event));
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(OrderCancelled event) {
        register(event.order(), EmailType.ORDER_CANCELLED, OrderEmailContent.of(event));
    }

    private void register(OrderInfo order, EmailType type, OrderEmailContent content) {
        emailService.register(order.orderId(), type, members.email(order.memberId()), content.subject(),
                content.body());
    }
}
