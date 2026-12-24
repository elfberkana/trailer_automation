package com.trailer.core.api;

import java.util.List;

public record DeliveryBuildResponse(
        String deliveryId,
        String platform,
        boolean specValid,
        List<String> errors
) {}