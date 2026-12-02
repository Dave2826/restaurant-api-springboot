package com.david.restaurantapi.config;

import com.david.restaurantapi.exception.ImageStorageException;
import com.david.restaurantapi.exception.InvalidImageException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import java.util.UUID;

import org.springframework.web.multipart.MultipartFile;

@Component
public class SupabaseDishImageStorage implements DishImageStorage {

    private static final Logger log = LoggerFactory.getLogger(SupabaseDishImageStorage.class);

    private final RestTemplate restTemplate;
    private final String supabaseUrl;
    private final String serviceRoleKey;
    private final String bucket;

    public SupabaseDishImageStorage(StorageProperties properties) {
        this.restTemplate = new RestTemplate();
        this.supabaseUrl = properties.getSupabaseUrl();
        this.serviceRoleKey = properties.getSupabaseServiceRoleKey();
        this.bucket = properties.getSupabaseStorageBucket();
    }

    @Override
    public String store(MultipartFile file) throws InvalidImageException, ImageStorageException {
        if (file == null || file.isEmpty()) {
            throw new InvalidImageException("El archivo de imagen está vacío");
        }

        // Leer contenido para detectar firma binaria
        byte[] content;
        try {
            content = file.getBytes();
        } catch (Exception e) {
            throw new ImageStorageException("No se pudo leer el archivo de imagen", e);
        }

        // Detectar extensión y tipo MIME
        String extension = detectExtension(content);
        String filename = UUID.randomUUID().toString().replace("-", "") + extension;
        String path = filename;

        // Headers requeridos por Supabase
        HttpHeaders headers = new HttpHeaders();
        headers.add("Authorization", "Bearer " + serviceRoleKey);
        headers.add("apikey", serviceRoleKey);
        headers.add("Content-Type", detectMimeType(extension));

        // No upsert: rechazamos si el objeto ya existe
        headers.add("x-upsert", "false");

        HttpEntity<byte[]> entity = new HttpEntity<>(content, headers);

        String supabaseBase = supabaseUrl.endsWith("/") ? supabaseUrl : supabaseUrl + "/";
        String url = supabaseBase + "storage/v1/object/" + bucket + "/" + path;

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    url,
                    HttpMethod.PUT,
                    entity,
                    String.class);

            if (response.getStatusCode().isError()) {
                throw new ImageStorageException(
                        "Error al subir imagen a Supabase: " + response.getBody());
            }

            log.info("Imagen subida a Supabase: {} (UUID: {})", path, UUID.randomUUID());

            // Retornar URL pública formateada
            return String.format(
                    "https://fgkcusacdeqdsgyjjoksk.supabase.co/storage/v1/object/public/productos/%s%s",
                    filename, extension);
        } catch (RestClientException e) {
            throw new ImageStorageException(
                    "Error de comunicación con Supabase: " + e.getMessage(), e);
        }
    }

    @Override
    public String publicUrl(String storedPath) {
        // Las URLs de Supabase tienen un patrón fijo
        String extension = detectExtensionFromPath(storedPath);
        return String.format(
                "https://fgkcusacdeqdsgyjjoksk.supabase.co/storage/v1/object/public/productos/%s%s",
                storedPath, extension);
    }

    @Override
    public boolean deleteByPublicUrl(String publicUrl) {
        if (publicUrl == null || !publicUrl.startsWith("https://fgkcusacdeqdsgyjjoksk.supabase.co/storage/v1/object/public/productos/")) {
            log.warn("Intentando borrar una imagen que no pertenece al bucket Supabase configurado");
            return false;
        }

        // Extraer el path relativo del objeto
        String objectPath = publicUrl.replace(
                "https://fgkcusacdeqdsgyjjoksk.supabase.co/storage/v1/object/public/productos/", "");

        String url = String.format(
                "https://fgkcusacdeqdsgyjjoksk.supabase.co/storage/v1/object/%s/%s",
                bucket, objectPath);

        HttpHeaders headers = new HttpHeaders();
        headers.add("Authorization", "Bearer " + serviceRoleKey);
        headers.add("apikey", serviceRoleKey);
        headers.add("Content-Type", "application/json");

        // Enviar solicitud DELETE con JSON que contiene el prefix
        HttpEntity<String> entity = new HttpEntity<>("{\"prefix\": \"" + objectPath + "\"}", headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    url,
                    HttpMethod.DELETE,
                    entity,
                    String.class);

            if (response.getStatusCode().isError()) {
                log.warn("Error al borrar imagen de Supabase: {}", response.getBody());
                return false;
            }

            log.info("Imagen borrada de Supabase: {}", publicUrl);
            return true;
        } catch (RestClientException e) {
            log.warn("Error de comunicación al borrar imagen de Supabase: {}", e.getMessage());
            return false;
        }
    }

    private String detectExtension(byte[] content) {
        if (content == null || content.length == 0) {
            return ".jpg";
        }

        // PNG signature
        if (content.length >= 8 && content[0] == (byte) 0x89 && content[1] == 'P' && content[2] == 'N' && content[3] == 'G'
                && content[4] == 0x0D && content[5] == 0x0A && content[6] == 0x1A && content[7] == 0x0A) {
            return ".png";
        }
        // JPEG signature
        if (content.length >= 3 && content[0] == (byte) 0xFF && content[1] == (byte) 0xD8 && content[2] == (byte) 0xFF) {
            return ".jpg";
        }
        // GIF signatures
        if (content.length >= 6 && content[0] == 'G' && content[1] == 'I' && content[2] == 'F'
                && (content[3] == '8' && content[4] == '7' || content[3] == '8' && content[4] == '9')) {
            return ".gif";
        }
        // WebP signature
        if (content.length >= 12 && content[0] == 'W' && content[1] == 'E' && content[2] == 'B'
                && content[3] == 'P' && content[4] == 0x0D && content[5] == 0x0A && content[6] == 0x1A && content[7] == 0x0A) {
            return ".webp";
        }

        return ".jpg"; // default
    }

    private String detectExtensionFromPath(String path) {
        int lastDot = path.lastIndexOf('.');
        if (lastDot > 0 && lastDot < path.length() - 1) {
            return path.substring(lastDot);
        }
        return ".jpg";
    }

    private String detectMimeType(String extension) {
        switch (extension) {
            case ".jpg":
            case ".jpeg":
                return "image/jpeg";
            case ".png":
                return "image/png";
            case ".webp":
                return "image/webp";
            case ".gif":
                return "image/gif";
            default:
                return "image/jpeg";
        }
    }
}