package com.eestore.service;

import com.eestore.dto.Dtos.PaymentRequest;
import com.eestore.dto.Dtos.PaymentResponse;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Mock payment web service. Denies every 3rd payment request.
 */
@Service
public class PaymentService {

    private final AtomicInteger counter = new AtomicInteger();

    public PaymentResponse process(PaymentRequest request) {
        if (request.cardNumber() == null || request.cardNumber().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Card number is required");
        }
        if (request.amount() == null || request.amount().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must be positive");
        }

        int attempt = counter.incrementAndGet();
        if (attempt % 3 == 0) {
            return new PaymentResponse(false, "Credit Card Authorization Failed.", null);
        }
        return new PaymentResponse(true, "Payment approved", "PAY-" + UUID.randomUUID());
    }
}
