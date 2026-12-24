// Пакет доставки, доменный объект

package com.trailer.core.domain;

public class DeliveryPackage extends Entity {
    private final String projectId;
    private final String versionId;
    private final String platform;
    private final boolean specValid;
    private final java.util.List<String> files;
    private final java.util.List<String> errors;

    public DeliveryPackage(String id, String projectId, String versionId,
                           String platform, boolean specValid,
                           java.util.List<String> files, java.util.List<String> errors) {
        super(id);
        this.projectId = projectId;
        this.versionId = versionId;
        this.platform = platform;
        this.specValid = specValid;
        this.files = files;
        this.errors = errors;
    }
    // геттеры
}