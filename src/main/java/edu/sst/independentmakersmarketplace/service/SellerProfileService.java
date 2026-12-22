package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class SellerProfileService {

    private final SellerProfileRepository sellerProfileRepository;

    public SellerProfileService(SellerProfileRepository sellerProfileRepository) {
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public SellerProfileResponse create(SellerProfileCreateRequest request) {
        String email = request.email().trim();
        ensureEmailAvailable(email, null);

        SellerProfile profile = new SellerProfile(
                request.shopName().trim(),
                email,
                trimToNullIfProvided(request.description()),
                normalizeTags(request.categories())
        );

        SellerProfile saved = sellerProfileRepository.save(profile);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<SellerProfileResponse> findAll() {
        return sellerProfileRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SellerProfileResponse findById(Long id) {
        return toResponse(getProfileOrThrow(id));
    }

    @Transactional
    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        SellerProfile profile = getProfileOrThrow(id);
        String email = request.email().trim();
        ensureEmailAvailable(email, id);

        profile.setShopName(request.shopName().trim());
        profile.setEmail(email);
        profile.setDescription(trimToNullIfProvided(request.description()));
        profile.setCategories(normalizeTags(request.categories()));

        SellerProfile saved = sellerProfileRepository.save(profile);
        return toResponse(saved);
    }

    @Transactional
    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        SellerProfile profile = getProfileOrThrow(id);

        if (request.shopName() != null) {
            String trimmedName = request.shopName().trim();
            if (trimmedName.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Shop name must not be blank");
            }
            profile.setShopName(trimmedName);
        }

        if (request.email() != null) {
            String trimmedEmail = request.email().trim();
            if (trimmedEmail.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contact email must not be blank");
            }
            ensureEmailAvailable(trimmedEmail, id);
            profile.setEmail(trimmedEmail);
        }

        if (request.description() != null) {
            profile.setDescription(request.description().trim());
        }

        if (request.categories() != null) {
            profile.setCategories(normalizeTags(request.categories()));
        }

        SellerProfile saved = sellerProfileRepository.save(profile);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<SellerProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search tag query parameter is required");
        }
        return sellerProfileRepository.findDistinctByTag(tag.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    private SellerProfile getProfileOrThrow(Long id) {
        return sellerProfileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Seller profile not found: " + id
                ));
    }

    private void ensureEmailAvailable(String email, Long currentProfileId) {
        sellerProfileRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (currentProfileId == null || !existing.getId().equals(currentProfileId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Contact email is already in use: " + email
                );
            }
        });
    }

    private List<String> normalizeTags(List<String> rawTags) {
        if (rawTags == null) {
            return List.of();
        }
        Map<String, String> unique = new LinkedHashMap<>();
        for (String tag : rawTags) {
            if (tag == null || tag.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category tags must not be null or blank");
            }
            String trimmed = tag.trim();
            unique.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
        }
        return new ArrayList<>(unique.values());
    }

    private String trimToNullIfProvided(String value) {
        return value == null ? null : value.trim();
    }

    private SellerProfileResponse toResponse(SellerProfile profile) {
        return new SellerProfileResponse(
                profile.getId(),
                profile.getShopName(),
                profile.getEmail(),
                profile.getDescription(),
                new ArrayList<>(profile.getCategories())
        );
    }
}
