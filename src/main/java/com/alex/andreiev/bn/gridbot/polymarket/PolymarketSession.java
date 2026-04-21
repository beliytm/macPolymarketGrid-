package com.alex.andreiev.bn.gridbot.polymarket;

import lombok.Data;

/** Live trading session (Polygon mainnet CLOB). */
@Data
public class PolymarketSession {
    private String privateKey;
    private String funderAddress;
    /** 0=EOA, 1=POLY_PROXY, 2=GNOSIS_SAFE (default for Polymarket.com users). */
    private int signatureType = 2;
    private PolymarketCreds creds;
    private String clobHost = "https://clob.polymarket.com";
    private int chainId = 137;

    public boolean isReady() {
        return privateKey != null && !privateKey.isBlank()
            && funderAddress != null && !funderAddress.isBlank()
            && creds != null && creds.getKey() != null;
    }
}
