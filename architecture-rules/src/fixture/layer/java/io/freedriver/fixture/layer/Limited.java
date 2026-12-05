package io.freedriver.fixture.layer;

import io.smallrye.faulttolerance.api.RateLimit;

@RateLimit
public class Limited {
    public String name() {
        return "limited";
    }
}
