package com.lcorp.android.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Set;

public final class AdminModels {
    private AdminModels() {
    }

    public static final class Page<T> {
        @SerializedName("items") public List<T> items;
        @SerializedName("page") public int page;
        @SerializedName("totalPages") public int totalPages;
        @SerializedName("totalElements") public long totalElements;
    }

    public static final class User {
        @SerializedName("id") public String id;
        @SerializedName("email") public String email;
        @SerializedName("displayName") public String displayName;
        @SerializedName("enabled") public boolean enabled;
        @SerializedName("passwordChangeRequired") public boolean passwordChangeRequired;
        @SerializedName("roles") public Set<Role> roles;
        @SerializedName("version") public long version;

        public boolean hasRole(Role role) {
            return roles != null && roles.contains(role);
        }
    }

    public static final class UserPayload {
        @SerializedName("email") private final String email;
        @SerializedName("displayName") private final String displayName;
        @SerializedName("enabled") private final Boolean enabled;
        @SerializedName("roles") private final Set<Role> roles;
        @SerializedName("version") private final Long version;

        public UserPayload(String email, String displayName, Boolean enabled, Set<Role> roles, Long version) {
            this.email = email;
            this.displayName = displayName;
            this.enabled = enabled;
            this.roles = roles;
            this.version = version;
        }
    }

    public static final class ResetPassword {
        @SerializedName("version") private final long version;

        public ResetPassword(long version) {
            this.version = version;
        }
    }

    public static final class TemporaryPassword {
        @SerializedName("temporaryPassword") public String value;
    }

    public static final class AuditEvent {
        @SerializedName("userEmail") public String userEmail;
        @SerializedName("eventType") public String eventType;
        @SerializedName("entityType") public String entityType;
        @SerializedName("entityId") public String entityId;
        @SerializedName("occurredAt") public String occurredAt;
        @SerializedName("description") public String description;
        @SerializedName("correlationId") public String correlationId;
    }
}
