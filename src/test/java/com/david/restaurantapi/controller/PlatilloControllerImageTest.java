package com.david.restaurantapi.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.http.MediaType;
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

    @Test
    @DisplayName("eliminar la imagen borra el archivo cuando ya no esta referenciado")
    void deleteImageDeletesUnreferencedFile() throws Exception {
        Path archivo = tempDir.resolve("anterior.png");
        Files.write(archivo, pngBytes());

        Platillo platillo = platillo();
        platillo.setImageUrl("/images/platillos/anterior.png");
        when(platilloService.findById(1)).thenReturn(Optional.of(platillo));
        when(platilloService.save(any(Platillo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(platilloService.countByImageUrl("/images/platillos/anterior.png")).thenReturn(0L);

        mockMvc.perform(delete("/api/platillos/1/imagen"))
                .andExpect(status().isNoContent());

        assertThat(Files.exists(archivo)).isFalse();
    }

    @Test
    @DisplayName("eliminar la imagen conserva el archivo si otro platillo lo referencia")
    void deleteImageKeepsSharedFile() throws Exception {
        Path archivo = tempDir.resolve("compartida.png");
        Files.write(archivo, pngBytes());

        Platillo platillo = platillo();
        platillo.setImageUrl("/images/platillos/compartida.png");
        when(platilloService.findById(1)).thenReturn(Optional.of(platillo));
        when(platilloService.save(any(Platillo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(platilloService.countByImageUrl("/images/platillos/compartida.png")).thenReturn(1L);

        mockMvc.perform(delete("/api/platillos/1/imagen"))
                .andExpect(status().isNoContent());

        assertThat(Files.exists(archivo)).isTrue();
    }

    @Test
    @DisplayName("eliminar el platillo borra el archivo cuando ya no esta referenciado")
    void deletePlatilloDeletesUnreferencedFile() throws Exception {
        Path archivo = tempDir.resolve("platillo.png");
        Files.write(archivo, pngBytes());

        Platillo platillo = platillo();
        platillo.setImageUrl("/images/platillos/platillo.png");
        when(platilloService.findById(1)).thenReturn(Optional.of(platillo));
        when(platilloService.countByImageUrl("/images/platillos/platillo.png")).thenReturn(0L);

        mockMvc.perform(delete("/api/platillos/1"))
                .andExpect(status().isNoContent());

        verify(platilloService).deleteById(1);
        assertThat(Files.exists(archivo)).isFalse();
    }

    @Test
    @DisplayName("reemplazar la imagen borra el archivo anterior si deja de estar referenciado")
    void replacingImageDeletesPreviousFile() throws Exception {
        Path anterior = tempDir.resolve("anterior.png");
        Files.write(anterior, pngBytes());

        Platillo platillo = platillo();
        platillo.setImageUrl("/images/platillos/anterior.png");
        when(platilloService.findById(1)).thenReturn(Optional.of(platillo));
        when(platilloService.save(any(Platillo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(platilloService.countByImageUrl("/images/platillos/anterior.png")).thenReturn(0L);

        MockMultipartFile file = new MockMultipartFile(
                "file", "nueva.png", "image/png", pngBytes());

        mockMvc.perform(multipart("/api/platillos/1/imagen").file(file))
                .andExpect(status().isOk());

        assertThat(Files.exists(anterior)).isFalse();
    }

    @Test
    @DisplayName("actualizar un platillo inexistente responde 404 en lugar de 400")
    void updateMissingPlatilloReturnsNotFound() throws Exception {
        when(platilloService.findById(99)).thenReturn(Optional.empty());

        mockMvc.perform(put("/api/platillos/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"X\",\"precio\":10.00,\"disponible\":true}"))
                .andExpect(status().isNotFound());
    }

    private static String platilloJson(String imageUrl) {
        return """
                {"nombre":"Platillo de prueba","descripcion":"","precio":10.00,
                 "categoria":"Prueba","disponible":true,"imageUrl":"%s"}
                """.formatted(imageUrl);
    }

    @Test
    @DisplayName("PUT de personal a predeterminada elimina el archivo personal no referenciado")
    void updateToDefaultImageDeletesPreviousPersonalFile() throws Exception {
        Path anterior = tempDir.resolve("anterior.png");
        Files.write(anterior, pngBytes());

        Platillo platillo = platillo();
        platillo.setImageUrl("/images/platillos/anterior.png");
        when(platilloService.findById(1)).thenReturn(Optional.of(platillo));
        when(platilloService.save(any(Platillo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(platilloService.countByImageUrl("/images/platillos/anterior.png")).thenReturn(0L);

        mockMvc.perform(put("/api/platillos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(platilloJson(
                                "/images/default/hamburguesas/hamburguesa-clasica.jpg")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl")
                        .value("/images/default/hamburguesas/hamburguesa-clasica.jpg"));

        assertThat(Files.exists(anterior)).isFalse();
    }

    @Test
    @DisplayName("PUT de personal a personal elimina el archivo anterior no referenciado")
    void updateToAnotherPersonalImageDeletesPreviousFile() throws Exception {
        Path anterior = tempDir.resolve("anterior.png");
        Files.write(anterior, pngBytes());

        Platillo platillo = platillo();
        platillo.setImageUrl("/images/platillos/anterior.png");
        when(platilloService.findById(1)).thenReturn(Optional.of(platillo));
        when(platilloService.save(any(Platillo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(platilloService.countByImageUrl("/images/platillos/anterior.png")).thenReturn(0L);

        mockMvc.perform(put("/api/platillos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(platilloJson("/images/platillos/nueva.png")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").value("/images/platillos/nueva.png"));

        assertThat(Files.exists(anterior)).isFalse();
        assertThat(Files.exists(tempDir.resolve("nueva.png"))).isFalse();
    }

    @Test
    @DisplayName("PUT conserva el archivo personal anterior si otro platillo lo referencia")
    void updateKeepsSharedPreviousPersonalFile() throws Exception {
        Path compartida = tempDir.resolve("compartida.png");
        Files.write(compartida, pngBytes());

        Platillo platillo = platillo();
        platillo.setImageUrl("/images/platillos/compartida.png");
        when(platilloService.findById(1)).thenReturn(Optional.of(platillo));
        when(platilloService.save(any(Platillo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(platilloService.countByImageUrl("/images/platillos/compartida.png")).thenReturn(1L);

        mockMvc.perform(put("/api/platillos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(platilloJson("/images/default/postres/sundae.jpg")))
                .andExpect(status().isOk());

        assertThat(Files.exists(compartida)).isTrue();
        verify(platilloService).countByImageUrl("/images/platillos/compartida.png");
    }

    @Test
    @DisplayName("PUT no intenta eliminar una URL predeterminada ni una externa anterior")
    void updateNeverDeletesDefaultOrExternalPreviousUrl() throws Exception {
        PlatilloImageStorage spyStorage = spy(imageStorage);
        MockMvc localMvc = MockMvcBuilders
                .standaloneSetup(new PlatilloController(platilloService, spyStorage))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        Platillo platillo = platillo();
        platillo.setImageUrl("/images/default/hamburguesas/hamburguesa-clasica.jpg");
        when(platilloService.findById(1)).thenReturn(Optional.of(platillo));
        when(platilloService.save(any(Platillo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        localMvc.perform(put("/api/platillos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(platilloJson("https://ejemplo.com/otra.png")))
                .andExpect(status().isOk());

        verify(spyStorage, never()).deleteByPublicUrl(any());
        verify(platilloService, never()).countByImageUrl(any());
    }

    @Test
    @DisplayName("PUT con URL externa anterior no intenta eliminar archivos")
    void updateNeverDeletesExternalPreviousUrl() throws Exception {
        PlatilloImageStorage spyStorage = spy(imageStorage);
        MockMvc localMvc = MockMvcBuilders
                .standaloneSetup(new PlatilloController(platilloService, spyStorage))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        Platillo platillo = platillo();
        platillo.setImageUrl("https://ejemplo.com/foto.png");
        when(platilloService.findById(1)).thenReturn(Optional.of(platillo));
        when(platilloService.save(any(Platillo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        localMvc.perform(put("/api/platillos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(platilloJson("/images/default/postres/sundae.jpg")))
                .andExpect(status().isOk());

        verify(spyStorage, never()).deleteByPublicUrl(any());
        verify(platilloService, never()).countByImageUrl(any());
    }
}
