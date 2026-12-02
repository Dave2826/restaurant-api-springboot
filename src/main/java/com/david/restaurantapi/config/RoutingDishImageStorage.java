package com.david.restaurantapi.config;

import com.david.restaurantapi.storage.PlatilloImageStorage;
import org.springframework.context.annotation.Primary;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.david.restaurantapi.exception.InvalidImageException;
import com.david.restaurantapi.exception.ImageStorageException;

/** Selecciona el proveedor de almacenamiento según la configuración. */
@Primary
 @Component
public class RoutingDishImageStorage implements DishImageStorage {

    private final DishImageStorage localStorage;
    private final DishImageStorage supabaseStorage;
    private final StorageProperties properties;

    @Autowired
    public RoutingDishImageStorage(
            PlatilloImageStorage localStorage,
            SupabaseDishImageStorage supabaseStorage,
            StorageProperties properties) {
        this.localStorage = localStorage;
        this.supabaseStorage = supabaseStorage;
        this.properties = properties;
    }

    @Override
    public String store(MultipartFile file) throws InvalidImageException, ImageStorageException {
        if ("supabase".equals(properties.getProvider())) {
            return supabaseStorage.store(file);
        }
        return localStorage.store(file);
    }

    @Override
    public String publicUrl(String filename) {
        if ("supabase".equals(properties.getProvider())) {
            return supabaseStorage.publicUrl(filename);
        }
        return localStorage.publicUrl(filename);
    }

    @Override
    public boolean deleteByPublicUrl(String publicUrl) {
        if ("supabase".equals(properties.getProvider())) {
            return supabaseStorage.deleteByPublicUrl(publicUrl);
        }
        return localStorage.deleteByPublicUrl(publicUrl);
    }

    @Override
    public void deleteQuietly(String publicUrl) {
        if ("supabase".equals(properties.getProvider())) {
            supabaseStorage.deleteQuietly(publicUrl);
        } else {
            localStorage.deleteQuietly(publicUrl);
        }
    }
}