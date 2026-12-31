package com.julihyro.jke.api.generator;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Generic data-driven display descriptor returned by a registered generator so recipe viewers
 * (such as JEI) can automatically build categories without knowing any generator-specific fields.
 */
public interface IGeneratorDisplayDescriptor {
    record DisplayEntry(
            String inputId,
            boolean isTag,
            String remainderId,
            String primaryLabel,
            String secondaryLabel
    ) {}

    String getGeneratorId();
    String getDisplayName();
    List<String> getCatalystItemIds();
    List<DisplayEntry> getEntries();
}
