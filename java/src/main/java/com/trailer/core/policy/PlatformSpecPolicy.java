package com.trailer.core.policy;

import com.trailer.core.domain.PlatformSpec;
import com.trailer.core.domain.TrailerVersion;

public interface PlatformSpecPolicy {
    PolicyResult validate(TrailerVersion version, PlatformSpec spec);
}