package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ProductReplaceRequest(
        @NotBlank(message = "Product name is required")
        @Size(max = 150, message = "Product name must be at most 150 characters")
        String name,

        @Size(max = 1000, message = "Description must be at most 1000 characters")
        String description,

        @NotNull(message = "Tags list is required for PUT replace")
        List<@NotBlank(message = "Category tag must not be blank")
             @Size(max = 60, message = "Category tag must be at most 60 characters") String> tags,

        @NotNull(message = "Seller ID is required")
        @Positive(message = "Seller ID must be positive")
        Long sellerId
) {
}
