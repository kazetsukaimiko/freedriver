package io.freedriver.sample.service;

import io.freedriver.stereotypes.Marker;

/** Service code that uses a utility type. The compiled case puts that type in a jar. */
public class UsesMarker {
    private final Marker marker;

    public UsesMarker(Marker marker) {
        this.marker = marker;
    }

    public String name() {
        return marker.name();
    }
}
