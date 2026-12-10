package com.checkgia.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Cai dat luu trong DB: ty gia da luu gan nhat (de fallback khi mat mang). */
@Entity
@Table(name = "app_settings")
public class AppSetting {

    // "key" la tu khoa du tru trong H2/Postgres -> dat ten cot la setting_key.
    @Id
    @Column(name = "setting_key", length = 100)
    private String key;

    // "value" cung la tu khoa du tru trong H2 -> dat ten cot la setting_value.
    @Column(name = "setting_value", length = 2000)
    private String value;

    public AppSetting() {
    }

    public AppSetting(String key, String value) {
        this.key = key;
        this.value = value;
    }

    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }
    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
}
