package com.airtribe.meditrack.interfaces;

import com.airtribe.meditrack.util.Validator;
import java.util.List;
import java.util.Locale;

public interface Searchable<T> {
    List<T> searchByName(String name);

    default boolean matchesName(String candidate, String query) {
        return candidate.toLowerCase(Locale.ROOT)
                .contains(Validator.required(query, "Search term").toLowerCase(Locale.ROOT));
    }
}
