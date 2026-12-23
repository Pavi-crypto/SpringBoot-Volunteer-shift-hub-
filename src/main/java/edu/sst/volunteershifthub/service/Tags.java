package edu.sst.volunteershifthub.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** Tags are stored in lower case, so "Cleanup" and "cleanup" are the same tag. */
final class Tags {

    private Tags() {
    }

    static Set<String> normalize(Set<String> tags) {
        Set<String> result = new TreeSet<>();
        for (String tag : tags) {
            result.add(tag.strip().toLowerCase(Locale.ROOT));
        }
        return result;
    }

    static String searchTerm(String tag) {
        if (tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The tag to search for is blank");
        }
        return tag.strip();
    }
}
