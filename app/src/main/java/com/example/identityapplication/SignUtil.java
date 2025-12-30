package com.example.identityapplication;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.*;

public class SignUtil {

    private static final String SECRET_ID = BuildConfig.TENCENT_SECRET_ID;
    private static final String SECRET_KEY = BuildConfig.TENCENT_SECRET_KEY;

    private static final String SERVICE = "ocr";
    private static final String HOST = "ocr.tencentcloudapi.com";


    public static String getAuthorization(String payload, long timestamp) throws Exception {

        String date = new SimpleDateFormat("yyyy-MM-dd")
                .format(new Date(timestamp * 1000));

        // ===== CanonicalRequest =====
        String canonicalRequest =
                "POST\n" +
                        "/\n" +
                        "\n" +
                        "content-type:application/json; charset=utf-8\n" +
                        "host:" + HOST + "\n" +
                        "\n" +
                        "content-type;host\n" +
                        sha256(payload);

        // ===== StringToSign =====
        String stringToSign =
                "TC3-HMAC-SHA256\n" +
                        timestamp + "\n" +
                        date + "/" + SERVICE + "/tc3_request\n" +
                        sha256(canonicalRequest);

        // ===== Signature =====
        byte[] secretDate = hmac(("TC3" + SECRET_KEY).getBytes(), date);
        byte[] secretService = hmac(secretDate, SERVICE);
        byte[] secretSigning = hmac(secretService, "tc3_request");

        String signature = bytesToHex(
                hmac(secretSigning, stringToSign)
        );

        // ===== Authorization =====
        return "TC3-HMAC-SHA256 " +
                "Credential=" + SECRET_ID + "/" + date + "/" + SERVICE + "/tc3_request, " +
                "SignedHeaders=content-type;host, " +
                "Signature=" + signature;
    }

    // ================= 工具方法 =================

    private static byte[] hmac(byte[] key, String msg) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(msg.getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256(String s) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        return bytesToHex(md.digest(s.getBytes(StandardCharsets.UTF_8)));
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
