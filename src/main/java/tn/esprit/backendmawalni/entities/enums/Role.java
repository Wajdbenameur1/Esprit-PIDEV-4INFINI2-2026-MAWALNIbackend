package tn.esprit.backendmawalni.entities.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum Role {
    Admin,
    Clients,
    Partner,
    Expert;
    @JsonCreator
    public static Role fromString(String value) {
        if (value == null) return null;
        for (Role role : Role.values()) {
            if (role.name().equalsIgnoreCase(value)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown role: " + value);
    }

    @JsonValue
    public String toValue() {
        return this.name();
    }

}
