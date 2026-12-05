package io.freedriver.sample.service;

import com.tngtech.archunit.lang.ArchRule;

public class UsesLibrary {
    private final ArchRule rule;

    public UsesLibrary(ArchRule rule) {
        this.rule = rule;
    }

    public String description() {
        return rule.getDescription();
    }
}
