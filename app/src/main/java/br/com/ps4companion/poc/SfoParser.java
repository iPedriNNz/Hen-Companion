package br.com.ps4companion.poc;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Parser mínimo do formato param.sfo do PS4 (PSF).
 * Extrai pares chave→texto (ex.: TITLE, TITLE_ID, CATEGORY).
 *
 * Formato: header de 20 bytes (magic \0PSF, versão, offset da tabela
 * de chaves, offset da tabela de dados, nº de entradas), seguido de
 * entradas de 16 bytes: keyOffset(u16), dataType(u16), dataLen(u32),
 * dataMaxLen(u32), dataOffset(u32). Tudo little-endian.
 * Tipos: 0x0204 = texto UTF-8, 0x0404 = inteiro u32.
 */
public final class SfoParser {

    private SfoParser() {}

    public static Map<String, String> parse(byte[] data) {
        Map<String, String> out = new HashMap<>();
        if (data == null || data.length < 20) return out;
        // magic: 00 50 53 46 ("\0PSF")
        if (data[0] != 0 || data[1] != 'P' || data[2] != 'S' || data[3] != 'F') {
            return out;
        }
        ByteBuffer buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        int keyTableOffset = buf.getInt(8);
        int dataTableOffset = buf.getInt(12);
        int count = buf.getInt(16);
        if (count < 0 || count > 512) return out;

        for (int i = 0; i < count; i++) {
            int entryOffset = 20 + i * 16;
            if (entryOffset + 16 > data.length) break;
            int keyOffset = buf.getShort(entryOffset) & 0xFFFF;
            int dataType = buf.getShort(entryOffset + 2) & 0xFFFF;
            int dataLen = buf.getInt(entryOffset + 4);
            int dataOffset = buf.getInt(entryOffset + 12);

            String key = readCString(data, keyTableOffset + keyOffset);
            if (key == null || key.isEmpty()) continue;

            int valuePos = dataTableOffset + dataOffset;
            if (valuePos < 0 || valuePos >= data.length) continue;
            int len = Math.min(dataLen, data.length - valuePos);
            if (len < 0) continue;

            if (dataType == 0x0204) { // texto
                String value = new String(data, valuePos, len, StandardCharsets.UTF_8);
                int nul = value.indexOf('\0');
                if (nul >= 0) value = value.substring(0, nul);
                out.put(key, value.trim());
            } else if (dataType == 0x0404 && len >= 4) { // inteiro
                out.put(key, String.valueOf(buf.getInt(valuePos)));
            }
        }
        return out;
    }

    private static String readCString(byte[] data, int pos) {
        if (pos < 0 || pos >= data.length) return null;
        int end = pos;
        while (end < data.length && data[end] != 0) end++;
        return new String(data, pos, end - pos, StandardCharsets.UTF_8);
    }
}
