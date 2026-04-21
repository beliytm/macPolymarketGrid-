package com.alex.andreiev.bn.gridbot.polymarket;

/** Normalizes Polygon / Ethereum hex addresses for the CLOB bridge (funder / proxy wallet). */
public final class PolymarketEvmAddressNormalizer {
    private PolymarketEvmAddressNormalizer() {}

    /**
     * Trims BOM/whitespace, optional {@code 0x}, requires exactly 40 hex digits (20-byte address).
     * Returns {@code 0x} + lower-case hex (valid for ethers / clob-client).
     */
    public static String normalizeEvmAddress(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Адрес funder (proxy wallet) пустой.");
        }
        String hex = raw.replace("\uFEFF", "").replaceAll("\\s+", "");
        if (hex.length() >= 2 && hex.regionMatches(true, 0, "0x", 0, 2)) {
            hex = hex.substring(2);
        }
        if (!hex.matches("[0-9a-fA-F]{40}")) {
            throw new IllegalArgumentException(
                "Адрес funder должен быть Ethereum-адресом: 0x и ровно 40 шестнадцатеричных символов "
                    + "(кошелёк Polymarket на Polygon / proxy). "
                    + "Значения вроде UUID или API-ключа сюда не подходят — в настройках укажите именно 0x-адрес.");
        }
        return "0x" + hex.toLowerCase();
    }
}
