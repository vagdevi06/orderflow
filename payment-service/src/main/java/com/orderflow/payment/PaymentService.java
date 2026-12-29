package com.orderflow.payment;

import com.orderflow.payment.outbox.Outbox;
import java.math.BigDecimal;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository payments;
    private final Outbox outbox;
    private final BigDecimal limit;

    public PaymentService(PaymentRepository payments, Outbox outbox, @Value("${payment.limit}") BigDecimal limit) {
        this.payments = payments;
        this.outbox = outbox;
        this.limit = limit;
    }

    // Simulated payment: no real money moves. Orders above the limit are declined.
    @Transactional
    public void process(Events.StockReserved event) {
        UUID orderId = event.orderId();
        if (payments.existsById(orderId)) {
            log.info("Order {} was already charged, skipping", orderId);
            return;
        }
        if (event.totalAmount().compareTo(limit) > 0) {
            String reason = "Payment declined: amount is over the $" + limit + " limit";
            payments.save(new Payment(orderId, event.totalAmount(), Payment.Status.FAILED, reason));
            outbox.add(MessagingConfig.PAYMENT_FAILED, orderId.toString(), new Events.PaymentFailed(orderId, reason));
            log.info("Payment failed for order {}", orderId);
        } else {
            payments.save(new Payment(orderId, event.totalAmount(), Payment.Status.COMPLETED, null));
            outbox.add(MessagingConfig.PAYMENT_COMPLETED, orderId.toString(), new Events.PaymentCompleted(orderId));
            log.info("Payment completed for order {}", orderId);
        }
    }
}
