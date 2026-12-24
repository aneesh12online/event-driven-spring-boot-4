package com.tripdesk.ch18;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Encrypts personal fields with one key per person. Deleting the key makes
 * every copy of the data unreadable, without editing the event log.
 * In production, keep the keys in a key management service.
 */
public class CryptoShredder {

    private final JdbcClient jdbc;
    private final SecureRandom random = new SecureRandom();

    public CryptoShredder(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public String encrypt(String subjectId, String plain) {
        byte[] fresh = new byte[32];
        random.nextBytes(fresh);
        jdbc.sql("insert into subject_key values (?, ?) on conflict do nothing")
                .params(subjectId, fresh).update();
        byte[] key = key(subjectId).orElseThrow();

        byte[] iv = new byte[12];
        random.nextBytes(iv);
        byte[] sealed = run(Cipher.ENCRYPT_MODE, key, iv,
                plain.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(
                ByteBuffer.allocate(iv.length + sealed.length).put(iv).put(sealed).array());
    }

    /** Empty once the person has been forgotten. */
    public Optional<String> decrypt(String subjectId, String encrypted) {
        return key(subjectId).map(key -> {
            byte[] all = Base64.getDecoder().decode(encrypted);
            byte[] iv = java.util.Arrays.copyOfRange(all, 0, 12);
            byte[] sealed = java.util.Arrays.copyOfRange(all, 12, all.length);
            return new String(run(Cipher.DECRYPT_MODE, key, iv, sealed),
                    StandardCharsets.UTF_8);
        });
    }

    public void forget(String subjectId) {
        jdbc.sql("delete from subject_key where subject_id = ?").param(subjectId).update();
    }

    private Optional<byte[]> key(String subjectId) {
        return jdbc.sql("select secret from subject_key where subject_id = ?")
                .param(subjectId)
                .query((rs, n) -> rs.getBytes(1)).optional();
    }

    private static byte[] run(int mode, byte[] key, byte[] iv, byte[] input) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
            return cipher.doFinal(input);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
