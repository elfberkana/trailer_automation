package com.trailer.core.policy;

import java.util.List;

public record PolicyResult(boolean allowed, List<String> reasons) {

    public static PolicyResult ok() {
        return new PolicyResult(true, List.of());
    }

    public static PolicyResult blocked(String reason) {
        return new PolicyResult(false, List.of(reason));
    }

    public static PolicyResult blocked(List<String> reasons) {
        return new PolicyResult(false, reasons == null ? List.of() : reasons);
    }
}