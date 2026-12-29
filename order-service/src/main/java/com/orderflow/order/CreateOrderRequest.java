package com.orderflow.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record CreateOrderRequest(
        @NotBlank @Email @Size(max = 255) String customerEmail,
        @NotEmpty @Size(max = 20) List<@NotNull @Valid Item> items) {

    public record Item(@NotNull Long productId, @Min(1) @Max(100) int quantity) {
    }
}
