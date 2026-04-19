package com.drinkindev.moviedataanalysis.module.task.security;

import com.drinkindev.moviedataanalysis.common.constant.HttpHeaderConstants;
import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.config.properties.PythonEtlProperties;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

@Component
public class TaskCallbackSignatureVerifier {

    private static final String EXPECTED_INTERNAL_APP = "python-etl";
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final HexFormat HEX = HexFormat.of();

    private final PythonEtlProperties properties;

    public TaskCallbackSignatureVerifier(PythonEtlProperties properties) {
        this.properties = properties;
    }

    public void verify(HttpServletRequest request, String rawBody) {
        String secret = properties.getCallbackSecret();
        if (secret == null || secret.isBlank()) {
            return;
        }

        String internalApp = request.getHeader(HttpHeaderConstants.INTERNAL_APP);
        String timestamp = request.getHeader(HttpHeaderConstants.TIMESTAMP);
        String signature = request.getHeader(HttpHeaderConstants.SIGNATURE);
        if (!EXPECTED_INTERNAL_APP.equals(internalApp)
                || timestamp == null
                || timestamp.isBlank()
                || signature == null
                || signature.isBlank()) {
            throw new BusinessException(ErrorCode.TASK_005);
        }

        String payloadHash = sha256(rawBody == null ? "" : rawBody);
        String signaturePayload = timestamp + "\n" + request.getMethod() + "\n" + request.getRequestURI()
                + "\n" + payloadHash;
        String expectedSignature = hmacSha256(secret, signaturePayload);
        if (!MessageDigest.isEqual(expectedSignature.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8))) {
            throw new BusinessException(ErrorCode.TASK_005);
        }
    }

    private String sha256(String body) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HEX.formatHex(digest.digest(body.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private String hmacSha256(String secret, String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            return HEX.formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("HMAC-SHA256 calculation failed", exception);
        }
    }
}
