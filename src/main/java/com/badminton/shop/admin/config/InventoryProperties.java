package com.badminton.shop.admin.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Bind từ application.yml: app.inventory.* */
@Component
@ConfigurationProperties(prefix = "app.inventory")
@Getter
@Setter
public class InventoryProperties {

    /** Tồn kho <= ngưỡng này thì đánh dấu lowStock để admin biết cần nhập thêm. */
    private int lowStockThreshold = 5;
}
