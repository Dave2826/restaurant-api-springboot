package com.david.restaurantapi.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.david.restaurantapi.service.DefaultImageCatalog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class DefaultImageControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new DefaultImageController(new DefaultImageCatalog()))
                .build();
    }

    @Test
    @DisplayName("devuelve el catalogo completo con codigo 200")
    void returnsCompleteCatalog() throws Exception {
        mockMvc.perform(get("/api/imagenes-predeterminadas")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(19)))
                .andExpect(jsonPath("$[0].id").value("hamburguesa-clasica"))
                .andExpect(jsonPath("$[0].nombre").value("Hamburguesa clasica"))
                .andExpect(jsonPath("$[0].categoria").value("Hamburguesas"))
                .andExpect(jsonPath("$[0].url")
                        .value("/images/default/hamburguesas/hamburguesa-clasica.jpg"))
                .andExpect(jsonPath("$[0].disponible").isBoolean());
    }

    @Test
    @DisplayName("expone todas las categorias iniciales en la respuesta")
    void exposesAllInitialCategories() throws Exception {
        mockMvc.perform(get("/api/imagenes-predeterminadas")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].categoria", hasItems(
                        "Hamburguesas",
                        "Pizzas",
                        "Tacos",
                        "Ensaladas",
                        "Bebidas",
                        "Postres",
                        "Pasta",
                        "Otros")));
    }

    @Test
    @DisplayName("cada entrada incluye identificador, nombre, categoria y URL")
    void everyEntryExposesRequiredFields() throws Exception {
        mockMvc.perform(get("/api/imagenes-predeterminadas")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasSize(19)))
                .andExpect(jsonPath("$[*].nombre", hasSize(19)))
                .andExpect(jsonPath("$[*].categoria", hasSize(19)))
                .andExpect(jsonPath("$[*].url", hasSize(19)));
    }

    @Test
    @DisplayName("solo platillo-generico queda pendiente en la respuesta")
    void onlyGenericImageIsPending() throws Exception {
        mockMvc.perform(get("/api/imagenes-predeterminadas")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.disponible == true)]", hasSize(18)))
                .andExpect(jsonPath("$[?(@.disponible == false)]", hasSize(1)))
                .andExpect(jsonPath("$[?(@.disponible == false)].id",
                        hasItem("platillo-generico")));
    }
}
