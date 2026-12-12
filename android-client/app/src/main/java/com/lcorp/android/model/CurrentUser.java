package com.lcorp.android.model;

import com.google.gson.annotations.SerializedName;

import java.util.Set;

public final class CurrentUser {
    @SerializedName("id")
    private String id;
    @SerializedName("email")
    private String email;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("roles")
    private Set<Role> roles;
    @SerializedName("passwordChangeRequired")
    private boolean passwordChangeRequired;

    public String getEmail() {
        return email;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean hasRole(Role role) {
        return roles != null && roles.contains(role);
    }

    public boolean isPasswordChangeRequired() {
        return passwordChangeRequired;
    }
}
