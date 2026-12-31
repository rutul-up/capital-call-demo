package com.example.capitalcall.payment;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PaymentController {

    private final PaymentService service;

    PaymentController(PaymentService service) {
        this.service = service;
    }

    /** Returns 201 for a new payment, or 200 with the original when the reference is repeated. */
    @PostMapping("/capital-calls/{id}/payments")
    ResponseEntity<PaymentResponse> pay(@PathVariable long id, @RequestBody PaymentRequest request) {
        PaymentService.Result result = service.record(id, request);
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK).body(result.payment());
    }

    @GetMapping("/capital-calls/{id}/outstanding")
    OutstandingResponse outstanding(@PathVariable long id) {
        return service.outstanding(id);
    }
}
