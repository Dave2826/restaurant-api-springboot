package com.david.restaurantapi.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.env.MockEnvironment;

class UploadDirectoryConfigurationTest {

    private static final String PROPERTY = "app.uploads.dir";

    private MockEnvironment environmentWithUploadVars(String adaDir, String legacyDir)
            throws IOException {
        MockEnvironment environment = new MockEnvironment();

        if (adaDir != null) {
            environment.withProperty("ADA_UPLOAD_DIR", adaDir);
        }
        if (legacyDir != null) {
            environment.withProperty("APP_UPLOADS_DIR", legacyDir);
        }

        YamlPropertySourceLoader loader = new YamlPropertySourceLoader();
        PropertySource<?> yaml = loader
                .load("application", new ClassPathResource("application.yml"))
                .get(0);
        environment.getPropertySources().addLast(yaml);

        return environment;
    }

    @Test
    @DisplayName("ADA_UPLOAD_DIR tiene prioridad sobre APP_UPLOADS_DIR")
    void adaUploadDirHasPriority() throws IOException {
        MockEnvironment environment = environmentWithUploadVars(
                "C:/Dev/ADA_DATA/uploads/platillos",
                "C:/legacy/uploads/platillos");

        assertThat(environment.getProperty(PROPERTY))
                .isEqualTo("C:/Dev/ADA_DATA/uploads/platillos");
    }

    @Test
    @DisplayName("APP_UPLOADS_DIR se usa cuando ADA_UPLOAD_DIR no esta definida")
    void legacyVariableIsUsedAsFallback() throws IOException {
        MockEnvironment environment = environmentWithUploadVars(
                null, "C:/legacy/uploads/platillos");

        assertThat(environment.getProperty(PROPERTY))
                .isEqualTo("C:/legacy/uploads/platillos");
    }

    @Test
    @DisplayName("sin variables se usa el directorio relativo por defecto")
    void defaultDirectoryIsUsedWhenNoVariableIsDefined() throws IOException {
        MockEnvironment environment = environmentWithUploadVars(null, null);

        assertThat(environment.getProperty(PROPERTY)).isEqualTo("uploads/platillos");
    }
}
