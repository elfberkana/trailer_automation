// Общий контракт правил

package com.trailer.core.policy;

public interface Policy<T> {
    PolicyResult apply(T input);
}