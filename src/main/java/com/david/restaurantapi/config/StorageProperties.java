package com.david.restaurantapi.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.image-storage")
public class StorageProperties {

    private String provider = "local";

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    private String supabaseUrl;

    public String getSupabaseUrl() {
        return supabaseUrl;
    }

    public void setSupabaseUrl(String supabaseUrl) {
        this.supabaseUrl = supabaseUrl;
    }

    private String supabaseServiceRoleKey;

    public String getSupabaseServiceRoleKey() {
        return supabaseServiceRoleKey;
    }

    public void setSupabaseServiceRoleKey(String supabaseServiceRoleKey) {
        this.supabaseServiceRoleKey = supabaseServiceRoleKey;
    }

    private String supabaseStorageBucket = "productos";

    public String getSupabaseStorageBucket() {
        return supabaseStorageBucket;
    }

    public void setSupabaseStorageBucket(String supabaseStorageBucket) {
        this.supabaseStorageBucket = supabaseStorageBucket;
    }
}