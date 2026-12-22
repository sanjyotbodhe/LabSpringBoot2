package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Partial update DTO for Product.
 * Omitted fields or explicit null values leave the existing persisted field unchanged.
 */
public record ProductPatchRequest(
        @Size(max = 150, message = "Product name must be at most 150 characters")
        String name,

        @Size(max = 1000, message = "Description must be at most 1000 characters")
        String description,

        List<@NotBlank(message = "Category tag must not be blank")
             @Size(max = 60, message = "Category tag must be at most 60 characters") String> tags,

        @Positive(message = "Seller ID must be positive")
        Long sellerId
) {
}
