package com.lcorp.android.model;

import com.google.gson.annotations.SerializedName;

public final class AuthPayloads {
    private AuthPayloads() {
    }

    public static final class Login {
        @SerializedName("email")
        private final String email;
        @SerializedName("password")
        private final String password;
        @SerializedName("clientType")
        private final String clientType;

        public Login(String email, String password) {
            this.email = email;
            this.password = password;
            this.clientType = "NATIVE";
        }
    }

    public static final class Refresh {
        @SerializedName("refreshToken")
        private final String refreshToken;

        public Refresh(String refreshToken) {
            this.refreshToken = refreshToken;
        }
    }

    public static final class ChangePassword {
        @SerializedName("currentPassword")
        private final String currentPassword;
        @SerializedName("newPassword")
        private final String newPassword;

        public ChangePassword(String currentPassword, String newPassword) {
            this.currentPassword = currentPassword;
            this.newPassword = newPassword;
        }
    }

    public static final class LoginResult {
        @SerializedName("accessToken")
        private String accessToken;
        @SerializedName("refreshToken")
        private String refreshToken;
        @SerializedName("user")
        private CurrentUser user;

        public String getAccessToken() {
            return accessToken;
        }

        public String getRefreshToken() {
            return refreshToken;
        }

        public CurrentUser getUser() {
            return user;
        }
    }
}
