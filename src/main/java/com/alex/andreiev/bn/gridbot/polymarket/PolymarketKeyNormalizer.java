package com.alex.andreiev.bn.gridbot.polymarket;

/** Prepares an Ethereum-style hex private key for the Node CLOB bridge (@ethersproject/wallet). */
public final class PolymarketKeyNormalizer {
    private PolymarketKeyNormalizer() {}

    /**
     * Strips whitespace and optional {@code 0x}, keeps only hex; if длина от 1 до 63 — дополняет ведущими нулями
     * до 64 (частый случай экспорта без ведущих нулей). Итог: {@code 0x} + 64 hex в lower case.
     */
    public static String normalizeEvmPrivateKey(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Приватный ключ пустой.");
        }
        String hex = raw.replace("\uFEFF", "").replaceAll("\\s+", "");
        if (hex.length() >= 2 && hex.regionMatches(true, 0, "0x", 0, 2)) {
            hex = hex.substring(2);
        }
        if (hex.isEmpty()) {
            throw new IllegalArgumentException("После очистки приватный ключ пустой.");
        }
        if (!hex.matches("[0-9a-fA-F]+")) {
            throw new IllegalArgumentException(
                "Приватный ключ должен быть только hex-цифрами (0–9, a–f), без букв и слов. "
                    + "Seed-фразу сюда вводить нельзя — только приватный ключ из кошелька.");
        }
        if (hex.length() > 64) {
            throw new IllegalArgumentException(
                "Слишком длинная hex-строка (" + hex.length() + " символов). Нужно не больше 64 hex после префикса 0x.");
        }
        if (hex.length() < 32) {
            throw new IllegalArgumentException(
                "Слишком короткая hex-строка (" + hex.length() + " символов). "
                    + "Обычно полный ключ — 64 hex-символа (иногда без ведущих нулей, тогда от 32 до 63). "
                    + "Проверьте, что скопирован весь ключ, без пробелов внутри.");
        }
        if (hex.length() < 64) {
            hex = "0".repeat(64 - hex.length()) + hex;
        }
        if (!hex.matches("[0-9a-fA-F]{64}")) {
            throw new IllegalArgumentException("Внутренняя ошибка нормализации ключа.");
        }
        return "0x" + hex.toLowerCase();
    }
}
