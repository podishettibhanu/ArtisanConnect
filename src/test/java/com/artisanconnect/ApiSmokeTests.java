package com.artisanconnect;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Smoke tests against the H2 "local" profile. These verify Spring wiring,
 * security rules and the main REST flows. They are NOT a substitute for MySQL validation.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ApiSmokeTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    @Test @Order(1)
    void publicCatalogueIsServedFromDatabase() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk()).andReturn();
        JsonNode products = mapper.readTree(result.getResponse().getContentAsString());
        assertEquals(12, products.size());
        assertEquals("Jaipur Hand-Painted Blue Pottery Vase", products.get(0).get("name").asText());
        assertTrue(products.get(0).get("image").asText().contains("unsplash.com"));
    }

    @Test @Order(2)
    void protectedCartRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/cart")).andExpect(status().isUnauthorized());
    }

    @Test @Order(3)
    void customerCanRegisterLoginAndUseCartWishlist() throws Exception {
        String email = "new.customer@example.com";
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"CUSTOMER\",\"name\":\"Test Buyer\",\"email\":\"" + email
                                + "\",\"password\":\"Test@123\"}"))
                .andExpect(status().isOk());

        String token = login(email, "Test@123");

        mockMvc.perform(post("/api/v1/cart/items").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":1,\"quantity\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemCount").value(2));

        mockMvc.perform(post("/api/v1/wishlist").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productIds[0]").value(2));

        MvcResult order = mockMvc.perform(post("/api/v1/orders").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerName\":\"Test Buyer\",\"phone\":\"9999999999\",\"address\":\"Test Address\"}"))
                .andExpect(status().isCreated()).andReturn();
        JsonNode orderJson = mapper.readTree(order.getResponse().getContentAsString());
        assertTrue(orderJson.get("orderNumber").asText().startsWith("ORD-"));
        assertEquals(2, orderJson.get("items").get(0).get("quantity").asInt());
    }

    @Test @Order(4)
    void artisanCanManageOwnProductsAndCannotAccessAdmin() throws Exception {
        String token = login("rameshwar@artisanconnect.in", "Artisan@123");

        MvcResult created = mockMvc.perform(post("/api/v1/products").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test Documented Craft\",\"category\":\"Pottery\",\"price\":999,"
                                + "\"image\":\"https://placehold.co/600x450\",\"description\":\"Smoke test\","
                                + "\"stock\":5,\"featured\":false}"))
                .andExpect(status().isCreated()).andReturn();
        long productId = mapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/v1/products/" + productId).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Updated Craft\",\"category\":\"Pottery\",\"price\":1099,"
                                + "\"image\":\"https://placehold.co/600x450\",\"description\":\"Updated\","
                                + "\"stock\":4,\"featured\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(1099));

        mockMvc.perform(delete("/api/v1/products/" + productId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/admin/dashboard").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test @Order(5)
    void adminCanViewDashboardAndUsers() throws Exception {
        String token = login("admin@artisanconnect.in", "Admin@123");
        mockMvc.perform(get("/api/v1/admin/dashboard").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProducts").exists())
                .andExpect(jsonPath("$.activity").isArray());
        mockMvc.perform(get("/api/v1/admin/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").exists());
        mockMvc.perform(get("/api/v1/categories")).andExpect(status().isOk());
    }

    @Test @Order(6)
    void customerCanPostProductReview() throws Exception {
        String email = "review.customer@example.com";
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"CUSTOMER\",\"name\":\"Review Buyer\",\"email\":\"" + email
                                + "\",\"password\":\"Test@123\"}"))
                .andExpect(status().isOk());
        String token = login(email, "Test@123");
        String review = "{\"rating\":5,\"comment\":\"Smoke test review\"}";

        mockMvc.perform(post("/api/v1/products/12/reviews").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(review))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5));

        MvcResult reviews = mockMvc.perform(get("/api/v1/products/12/reviews"))
                .andExpect(status().isOk()).andReturn();
        assertTrue(reviews.getResponse().getContentAsString().contains("Smoke test review"));

        mockMvc.perform(post("/api/v1/products/12/reviews")
                        .contentType(MediaType.APPLICATION_JSON).content(review))
                .andExpect(status().isUnauthorized());
    }
}
