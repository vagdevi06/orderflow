package com.orderflow.order;

import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

// Returns errors as standard "problem detail" JSON (RFC 9457).
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
}
