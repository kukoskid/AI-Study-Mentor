package com.aistudymentor.backend.service;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** A closed set of prompt languages. Existing API clients default to Macedonian. */
final class StudyLanguage {
    private StudyLanguage() {}

    static boolean english() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs
                && "en".equals(attrs.getRequest().getHeader("X-Study-Language"));
    }

    static String instruction() {
        return english() ? "English" : "Macedonian Cyrillic";
    }

    static boolean hasExpectedScript(String value) {
        var script = english() ? Character.UnicodeScript.LATIN : Character.UnicodeScript.CYRILLIC;
        return value.codePoints().anyMatch(ch -> Character.UnicodeScript.of(ch) == script);
    }
}
