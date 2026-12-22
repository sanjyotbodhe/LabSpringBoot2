package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SellerProfileReplaceRequest(
        @NotBlank(message = "Shop name is required")
        @Size(max = 120, message = "Shop name must be at most 120 characters")
        String shopName,

        @NotBlank(message = "Contact email is required")
        @Email(message = "Contact email must be valid")
        @Size(max = 150, message = "Contact email must be at most 150 characters")
        String email,

        @Size(max = 1000, message = "Description must be at most 1000 characters")
        String description,

        @NotNull(message = "Categories list is required for PUT replace")
        List<@NotBlank(message = "Category tag must not be blank")
             @Size(max = 60, message = "Category tag must be at most 60 characters") String> categories
) {
}
