package com.example.capitalcall.call;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class CapitalCallController {

    private final CapitalCallService service;

    CapitalCallController(CapitalCallService service) {
        this.service = service;
    }

    @PostMapping("/funds/{fundId}/capital-calls")
    @ResponseStatus(HttpStatus.CREATED)
    CapitalCallResponse create(@PathVariable long fundId, @RequestBody CapitalCallRequest request) {
        return service.create(fundId, request);
    }

    @GetMapping("/capital-calls/{id}")
    CapitalCallResponse get(@PathVariable long id) {
        return service.get(id);
    }
}
