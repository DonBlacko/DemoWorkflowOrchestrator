package com.demoworkflow.orchestrator.domain;

import java.util.regex.Pattern;

public final class Identity {

    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._\\-]{0,63}");

    private Identity() {
    }

    public static String require(String value, String field) {
        if (value == null || !ID.matcher(value).matches()) {
            throw new RequestException(
                    RequestException.Kind.INVALID_REQUEST,
                    field + " must be an identifier of 1 to 64 characters: letters, digits, dot, hyphen, or underscore."
            );
        }
        return value;
    }
}
