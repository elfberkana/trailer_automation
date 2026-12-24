package com.trailer.core.policy;

public interface PlatformSpecPolicy {
    PolicyResult validate(TrailerVersion version, PlatformSpec spec);
}