package fr.phonemcp;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class AgentSettings {
    private static final String KEY_ALIAS = "opensky-agent-api-key";
    private static final String OPENULTRON_ENDPOINT = "https://your-openultron-host.example/v1/chat/completions";
    private static final String LEGACY_DEEPSEEK_ENDPOINT = "https://api.deepseek.com/chat/completions";
    private final SharedPreferences prefs;

    AgentSettings(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(
            "opensky-agent", Context.MODE_PRIVATE
        );
        String savedEndpoint = prefs.getString("endpoint", "");
        if (savedEndpoint.isEmpty() || LEGACY_DEEPSEEK_ENDPOINT.equals(savedEndpoint)) {
            prefs.edit()
                .putString("endpoint", OPENULTRON_ENDPOINT)
                .remove("model")
                .remove("key.ciphertext")
                .remove("key.iv")
                .apply();
        }
    }

    String endpoint() {
        return prefs.getString("endpoint", OPENULTRON_ENDPOINT);
    }

    String model() {
        return prefs.getString("model", "");
    }

    boolean writesEnabled() {
        return prefs.getBoolean("workspace.writes", false);
    }

    boolean speakResponses() {
        return prefs.getBoolean("voice.responses", false);
    }

    void speakResponses(boolean enabled) {
        prefs.edit().putBoolean("voice.responses", enabled).apply();
    }

    void writesEnabled(boolean enabled) {
        prefs.edit().putBoolean("workspace.writes", enabled).apply();
    }

    String workspace() {
        return prefs.getString("workspace.tree", "");
    }

    void workspace(String uri) {
        prefs.edit().putString("workspace.tree", uri).apply();
    }

    void save(String endpoint, String model, String apiKey) throws Exception {
        URI uri = new URI(endpoint.trim());
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
            || uri.getUserInfo() != null || uri.getFragment() != null
            || uri.getQuery() != null || uri.getPath() == null
            || !uri.getPath().endsWith("/v1/chat/completions") || model == null
            || !model.matches("[A-Za-z0-9._:/-]{1,128}")
            || apiKey == null || !apiKey.matches("[!-~]{8,1024}")) {
            throw new IllegalArgumentException("Introduce el endpoint HTTPS de OpenUltron, el ID exacto del modelo y la clave API del servidor.");
        }
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key());
        byte[] encrypted = cipher.doFinal(apiKey.getBytes(StandardCharsets.UTF_8));
        prefs.edit()
            .putString("endpoint", endpoint.trim())
            .putString("model", model.trim())
            .putString("key.ciphertext", Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString("key.iv", Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP))
            .apply();
    }

    String apiKey() throws Exception {
        String ciphertext = prefs.getString("key.ciphertext", "");
        String iv = prefs.getString("key.iv", "");
        if (ciphertext.isEmpty() || iv.isEmpty()) return "";
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(
            Cipher.DECRYPT_MODE,
            key(),
            new GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP))
        );
        return new String(
            cipher.doFinal(Base64.decode(ciphertext, Base64.NO_WRAP)),
            StandardCharsets.UTF_8
        );
    }

    boolean configured() {
        try {
            return !apiKey().isEmpty();
        } catch (Exception error) {
            return false;
        }
    }

    void clearKey() {
        prefs.edit().remove("key.ciphertext").remove("key.iv").apply();
        try {
            KeyStore store = KeyStore.getInstance("AndroidKeyStore");
            store.load(null);
            if (store.containsAlias(KEY_ALIAS)) store.deleteEntry(KEY_ALIAS);
        } catch (Exception ignored) {
            // The encrypted value is removed even if a stale keystore entry remains.
        }
    }

    private SecretKey key() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (store.containsAlias(KEY_ALIAS))
            return (SecretKey) store.getKey(KEY_ALIAS, null);
        KeyGenerator generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore"
        );
        generator.init(new KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build());
        return generator.generateKey();
    }
}
