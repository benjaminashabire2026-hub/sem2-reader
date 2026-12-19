package com.benjvmin243.sem2;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import android.util.Base64;

public final class SupabaseAuthBridge {
    private static final String PROJECT_URL = "https://hwslyepdwhtgqdbvkzbo.supabase.co";
    private static final String PUBLISHABLE_KEY = "sb_publishable_cYWtdW9Fpvwxar7xqD3QPA_5t7kLksy";
    private static final String REDIRECT_URI = "sem2reader://auth/callback";
    private final Activity activity;
    private final WebView webView;
    private volatile String accessToken;
    private volatile String email = "Not signed in";

    public SupabaseAuthBridge(Activity activity, WebView webView) {
        this.activity = activity;
        this.webView = webView;
    }

    private JSONObject request(String path, JSONObject body, String bearer) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(PROJECT_URL + "/auth/v1/" + path).openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setDoOutput(true);
        c.setRequestProperty("apikey", PUBLISHABLE_KEY);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("Accept", "application/json");
        if (bearer != null) c.setRequestProperty("Authorization", "Bearer " + bearer);
        try (OutputStream out = c.getOutputStream()) {
            out.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }
        int status = c.getResponseCode();
        InputStream stream = status >= 200 && status < 300 ? c.getInputStream() : c.getErrorStream();
        StringBuilder raw = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) raw.append(line);
        }
        c.disconnect();
        JSONObject result = new JSONObject(raw.toString().isEmpty() ? "{}" : raw.toString());
        if (status < 200 || status >= 300) {
            String message = result.optString("msg", result.optString("message",
                result.optString("error_description", result.optString("error", "Authentication failed (" + status + ")"))));
            throw new IllegalStateException(message);
        }
        return result;
    }

    private void session(JSONObject result) {
        accessToken = result.optString("access_token", null);
        JSONObject user = result.optJSONObject("user");
        if (user != null) email = user.optString("email", "Signed in");
    }

    private void notifyPage(String message, boolean success) {
        try {
            JSONObject payload = new JSONObject().put("message", message)
                .put("success", success).put("email", email);
            activity.runOnUiThread(() -> webView.evaluateJavascript(
                "window.onNativeAuth && window.onNativeAuth(" + JSONObject.quote(payload.toString()) + ")", null));
        } catch (Exception ignored) { }
    }

    @JavascriptInterface public void signUp(String fullName, String userEmail, String password) {
        new Thread(() -> {
            try {
                JSONObject data = new JSONObject().put("full_name", fullName.trim());
                JSONObject body = new JSONObject().put("email", userEmail.trim())
                    .put("password", password).put("data", data);
                JSONObject result = request("signup?redirect_to=" + URLEncoder.encode(REDIRECT_URI, "UTF-8"), body, null);
                if (result.has("access_token")) session(result);
                notifyPage(result.has("access_token") ? "Account created and signed in." :
                    "Registration submitted. Check your email to verify your account.", true);
            } catch (Exception e) { notifyPage(e.getMessage(), false); }
        }).start();
    }

    @JavascriptInterface public void signIn(String userEmail, String password) {
        new Thread(() -> {
            try {
                JSONObject body = new JSONObject().put("email", userEmail.trim()).put("password", password);
                session(request("token?grant_type=password", body, null));
                notifyPage("Signed in successfully.", true);
            } catch (Exception e) { notifyPage(e.getMessage(), false); }
        }).start();
    }

    @JavascriptInterface public void launchGoogle() {
        try {
            byte[] random = new byte[32];
            new SecureRandom().nextBytes(random);
            String verifier = Base64.encodeToString(random, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII));
            String challenge = Base64.encodeToString(digest, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            activity.getSharedPreferences("shared_supabase_auth", 0).edit().putString("pkce_verifier", verifier).apply();
            String url = PROJECT_URL + "/auth/v1/authorize?provider=google&redirect_to=" +
                URLEncoder.encode(REDIRECT_URI, "UTF-8") + "&code_challenge=" +
                URLEncoder.encode(challenge, "UTF-8") + "&code_challenge_method=s256";
            activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            notifyPage("Opening Google sign-in…", true);
        } catch (Exception e) { notifyPage(e.getMessage(), false); }
    }

    public void handleCallback(Uri uri) {
        if (uri == null || !"sem2reader".equals(uri.getScheme()) || !"auth".equals(uri.getHost())) return;
        new Thread(() -> {
            try {
                String error = uri.getQueryParameter("error_description");
                if (error != null) throw new IllegalStateException(error);
                String tokenHash = uri.getQueryParameter("token_hash");
                if (tokenHash != null) {
                    String type = uri.getQueryParameter("type");
                    JSONObject verifyBody = new JSONObject().put("token_hash", tokenHash).put("type", type == null ? "signup" : type);
                    session(request("verify", verifyBody, null));
                    notifyPage("Email verified and signed in.", true);
                    return;
                }
                String code = uri.getQueryParameter("code");
                if (code == null) throw new IllegalStateException("No email verification token or Google authorization code was returned.");
                String verifier = activity.getSharedPreferences("shared_supabase_auth", 0)
                    .getString("pkce_verifier", null);
                if (verifier == null) throw new IllegalStateException("Sign-in expired. Please try again.");
                JSONObject body = new JSONObject().put("auth_code", code).put("code_verifier", verifier);
                session(request("token?grant_type=pkce", body, null));
                activity.getSharedPreferences("shared_supabase_auth", 0).edit().remove("pkce_verifier").apply();
                notifyPage("Google sign-in successful.", true);
            } catch (Exception e) { notifyPage(e.getMessage(), false); }
        }).start();
    }

    @JavascriptInterface public void signOut() {
        new Thread(() -> {
            try {
                if (accessToken != null) request("logout", new JSONObject(), accessToken);
                accessToken = null;
                email = "Not signed in";
                notifyPage("Signed out.", true);
            } catch (Exception e) { notifyPage(e.getMessage(), false); }
        }).start();
    }

    @JavascriptInterface public String getStatus() {
        try { return new JSONObject().put("email", email).put("signedIn", accessToken != null).toString(); }
        catch (Exception e) { return "{\"email\":\"Not signed in\",\"signedIn\":false}"; }
    }
}
