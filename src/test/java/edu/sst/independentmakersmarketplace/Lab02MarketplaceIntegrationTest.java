package edu.sst.independentmakersmarketplace;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Lab02MarketplaceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SellerProfileRepository sellerProfileRepository;

    @BeforeEach
    void cleanDatabase() {
        productRepository.deleteAll();
        sellerProfileRepository.deleteAll();
    }

    @Test
    void sampleWalkthrough_createClayStudioAndGlazedTeaMug_searchMixedCase_andLookupByOwner() throws Exception {
        // 1. Create Clay Studio
        MvcResult profileRes = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SellerProfileCreateRequest(
                                "Clay Studio",
                                "clay@example.test",
                                "Makes ceramic kitchenware",
                                List.of("ceramics")
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.shopName").value("Clay Studio"))
                .andExpect(jsonPath("$.email").value("clay@example.test"))
                .andExpect(jsonPath("$.description").value("Makes ceramic kitchenware"))
                .andExpect(jsonPath("$.categories[0]").value("ceramics"))
                .andReturn();

        long profileId = objectMapper.readTree(profileRes.getResponse().getContentAsString()).get("id").asLong();

        // 2. Create Glazed tea mug under Clay Studio
        MvcResult productRes = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ProductCreateRequest(
                                "Glazed tea mug",
                                "Handmade blue stoneware mug",
                                List.of("drinkware"),
                                profileId
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Glazed tea mug"))
                .andExpect(jsonPath("$.description").value("Handmade blue stoneware mug"))
                .andExpect(jsonPath("$.tags[0]").value("drinkware"))
                .andExpect(jsonPath("$.sellerId").value(profileId))
                .andReturn();

        long productId = objectMapper.readTree(productRes.getResponse().getContentAsString()).get("id").asLong();

        // 3. Retrieve by ID and list all
        mockMvc.perform(get("/api/profiles/{id}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Clay Studio"));

        mockMvc.perform(get("/api/listings/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Glazed tea mug"))
                .andExpect(jsonPath("$.sellerId").value(profileId));

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // 4. Mixed-case complete-tag search (exact tag match, not substring)
        mockMvc.perform(get("/api/profiles/search").param("tag", "CeRaMiCs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(profileId));

        mockMvc.perform(get("/api/profiles/search").param("tag", "ceramic"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/listings/search").param("tag", "DRINKWARE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(productId));

        mockMvc.perform(get("/api/listings/search").param("tag", "drink"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // 5. Retrieve listings through owner
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(productId))
                .andExpect(jsonPath("$[0].name").value("Glazed tea mug"));
    }

    @Test
    void putReplacesFullStateAndPatchPreservesOmittedAndExplicitNullFields() throws Exception {
        long profileId = createProfile("Clay Studio", "clay@example.test", "Original shop desc", List.of("ceramics"));
        long productId = createProduct("Glazed tea mug", "Original mug desc", List.of("drinkware"), profileId);

        // PUT on profile replaces full editable state (keeping same ID and same email)
        mockMvc.perform(put("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SellerProfileReplaceRequest(
                                "Clay & Kiln Studio",
                                "clay@example.test",
                                "Wheel-thrown stoneware",
                                List.of("ceramics", "pottery")
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.shopName").value("Clay & Kiln Studio"))
                .andExpect(jsonPath("$.description").value("Wheel-thrown stoneware"))
                .andExpect(jsonPath("$.categories.length()").value(2));

        // PATCH one field on profile with explicit nulls for other fields -> preserves all other fields
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Clay Studio Collective",
                                  "email": null,
                                  "description": null,
                                  "categories": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.shopName").value("Clay Studio Collective"))
                .andExpect(jsonPath("$.email").value("clay@example.test"))
                .andExpect(jsonPath("$.description").value("Wheel-thrown stoneware"))
                .andExpect(jsonPath("$.categories.length()").value(2));

        // PUT on listing replaces full editable state
        mockMvc.perform(put("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ProductReplaceRequest(
                                "Speckled Stoneware Mug",
                                "Matte blue glaze",
                                List.of("drinkware", "kitchen"),
                                profileId
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.name").value("Speckled Stoneware Mug"))
                .andExpect(jsonPath("$.tags.length()").value(2));

        // PATCH only description on listing -> preserves name, tags, and sellerId
        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ProductPatchRequest(
                                null, "Updated matte glaze finish", null, null
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.name").value("Speckled Stoneware Mug"))
                .andExpect(jsonPath("$.description").value("Updated matte glaze finish"))
                .andExpect(jsonPath("$.tags.length()").value(2))
                .andExpect(jsonPath("$.sellerId").value(profileId));
    }

    @Test
    void errorCases_return400ForInvalidInput_404ForMissingRecordOrOwner_409ForDuplicateEmail_andEmptyArrays() throws Exception {
        // Empty lists return 200 with []
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        long ownerA = createProfile("Clay Studio", "clay@example.test", "Ceramics", List.of("ceramics"));
        long ownerB = createProfile("Wood Works", "wood@example.test", "Woodcraft", List.of("woodwork"));

        // Existing owner with zero listings returns 200 []
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Unknown owner lookup returns 404
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 99999L))
                .andExpect(status().isNotFound());

        // Creating listing for unknown owner returns 404
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ProductCreateRequest(
                                "Orphan Mug", "Desc", List.of("drinkware"), 99999L
                        ))))
                .andExpect(status().isNotFound());

        // Missing profile and missing listing return 404
        mockMvc.perform(get("/api/profiles/{id}", 99999L))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/listings/{id}", 99999L))
                .andExpect(status().isNotFound());

        // Duplicate contact email (case-insensitive) on create and update returns 409
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SellerProfileCreateRequest(
                                "Duplicate Clay", "CLAY@EXAMPLE.TEST", "Dup", List.of("ceramics")
                        ))))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/profiles/{id}", ownerB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SellerProfilePatchRequest(
                                null, "CLAY@example.test", null, null
                        ))))
                .andExpect(status().isConflict());

        // Invalid inputs return 400
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SellerProfileCreateRequest(
                                "", "not-an-email", "Desc", List.of("ceramics")
                        ))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/listings/search"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", ownerA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SellerProfilePatchRequest(
                                "   ", null, null, null
                        ))))
                .andExpect(status().isBadRequest());
    }

    private long createProfile(String shopName, String email, String description, List<String> categories) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SellerProfileCreateRequest(
                                shopName, email, description, categories
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createProduct(String name, String description, List<String> tags, long sellerId) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ProductCreateRequest(
                                name, description, tags, sellerId
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }
}
