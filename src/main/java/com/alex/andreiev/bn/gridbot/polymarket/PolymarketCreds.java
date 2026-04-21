package com.alex.andreiev.bn.gridbot.polymarket;

import com.fasterxml.jackson.databind.JsonNode;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PolymarketCreds {
    private String key;
    private String secret;
    private String passphrase;

    /** Разбор JSON моста без {@code ObjectMapper#treeToValue} (JPMS + Jackson reflection). */
    public static PolymarketCreds fromBridgeJson(JsonNode credsNode) {
        if (credsNode == null || credsNode.isNull() || credsNode.isMissingNode()) {
            return null;
        }
        return PolymarketCreds.builder()
            .key(textOrNull(credsNode.get("key")))
            .secret(textOrNull(credsNode.get("secret")))
            .passphrase(textOrNull(credsNode.get("passphrase")))
            .build();
    }

    private static String textOrNull(JsonNode n) {
        if (n == null || n.isNull() || n.isMissingNode()) {
            return null;
        }
        String t = n.asText();
        return t.isBlank() ? null : t;
    }
}
