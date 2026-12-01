package com.david.restaurantapi.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.david.restaurantapi.entity.Platillo;
import com.david.restaurantapi.exception.GlobalExceptionHandler;
import com.david.restaurantapi.service.PlatilloService;
import com.david.restaurantapi.storage.PlatilloImageStorage;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class PlatilloControllerImageTest {

    @TempDir
    Path tempDir;

    private PlatilloService platilloService;
    private PlatilloImageStorage imageStorage;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        platilloService = mock(PlatilloService.class);
        imageStorage = new PlatilloImageStorage(tempDir.toString());
        mockMvc = MockMvcBuilders
                .standaloneSetup(new PlatilloController(platilloService, imageStorage))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private Platillo platillo() {
        Platillo platillo = new Platillo();
        platillo.setId(1);
        platillo.setNombre("Platillo de prueba");
        platillo.setPrecio(new BigDecimal("10.00"));
        platillo.setDisponible(true);
        return platillo;
    }

    private static byte[] pngBytes() {
        return new byte[]{
                (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x0D
        };
    }

    @Test
    @DisplayName("sube la imagen, la guarda en disco y devuelve la URL publica")
    void uploadsImageAndReturnsPublicUrl() throws Exception {
        when(platilloService.findById(1)).thenReturn(Optional.of(platillo()));
        when(platilloService.save(any(Platillo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MockMultipartFile file = new MockMultipartFile(
                "file", "foto.png", "image/png", pngBytes());

        mockMvc.perform(multipart("/api/platillos/1/imagen").file(file)
                        .accept(org.springframework.http.MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl", startsWith("/images/platillos/")));

        ArgumentCaptor<Platillo> captor = ArgumentCaptor.forClass(Platillo.class);
        verify(platilloService).save(captor.capture());

        String imageUrl = captor.getValue().getImageUrl();
        assertThat(imageUrl).startsWith("/images/platillos/");
        String filename = imageUrl.substring("/images/platillos/".length());
        assertThat(Files.exists(tempDir.resolve(filename))).isTrue();
    }

    @Test
    @DisplayName("acepta el application/octet-stream que envia el cliente Flutter")
    void acceptsOctetStreamFromFlutterClient() throws Exception {
        when(platilloService.findById(1)).thenReturn(Optional.of(platillo()));
        when(platilloService.save(any(Platillo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MockMultipartFile file = new MockMultipartFile(
                "file", "foto.png", "application/octet-stream", pngBytes());

        mockMvc.perform(multipart("/api/platillos/1/imagen").file(file)
                        .accept(org.springframework.http.MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl", startsWith("/images/platillos/")));
    }

    @Test
    @DisplayName("una solicitud sin multipart responde 400")
    void nonMultipartUploadReturnsBadRequest() throws Exception {
        when(platilloService.findById(1)).thenReturn(Optional.of(platillo()));

        mockMvc.perform(post("/api/platillos/1/imagen"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("rechaza un archivo que no es imagen con 400")
    void rejectsNonImageWithBadRequest() throws Exception {
        when(platilloService.findById(1)).thenReturn(Optional.of(platillo()));

        MockMultipartFile file = new MockMultipartFile(
                "file", "nota.txt", "text/plain", new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/platillos/1/imagen").file(file))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("devuelve 404 cuando el platillo no existe")
    void returnsNotFoundForMissingPlatillo() throws Exception {
        when(platilloService.findById(99)).thenReturn(Optional.empty());

        MockMultipartFile file = new MockMultipartFile(
                "file", "foto.png", "image/png", pngBytes());

        mockMvc.perform(multipart("/api/platillos/99/imagen").file(file))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("eliminar la imagen limpia la URL y responde 204")
    void deleteImageClearsUrlAndReturnsNoContent() throws Exception {
        Platillo platillo = platillo();
        platillo.setImageUrl("/images/platillos/anterior.png");
        when(platilloService.findById(1)).thenReturn(Optional.of(platillo));
        when(platilloService.save(any(Platillo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(delete("/api/platillos/1/imagen"))
                .andExpect(status().isNoContent());

        ArgumentCaptor<Platillo> captor = ArgumentCaptor.forClass(Platillo.class);
        verify(platilloService).save(captor.capture());
        assertThat(captor.getValue().getImageUrl()).isNull();
    }
}
