package com.delivery.global.util;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Optional;
import java.util.regex.Pattern;

/** IP 주소와 대역(CIDR — 주소 뒤에 /24처럼 같은 앞부분의 길이를 적는 표기) 계산. */
public final class IpUtils {

    private static final String OCTET = "(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)";
    private static final Pattern IPV4 = Pattern.compile(OCTET + "(\\." + OCTET + "){3}");
    private static final Pattern IPV6 = Pattern.compile("[0-9a-fA-F:.]*:[0-9a-fA-F:.]*");
    /** 이보다 넓은 대역은 실수로 대부분을 여는 것과 같아 받지 않는다. */
    private static final int MIN_PREFIX_IPV4 = 16;
    private static final int MIN_PREFIX_IPV6 = 32;

    private IpUtils() {
    }

    /**
     * IP 하나 또는 대역을 저장할 표기로 바꾼다. 대역은 시작 주소로 고친다 (198.51.100.9/24 → 198.51.100.0/24).
     *
     * @return 형식이 틀리거나 IPv4 /16, IPv6 /32보다 넓으면 empty
     */
    public static Optional<String> normalizeRange(String raw) {
        String[] parts = raw.strip().split("/", -1);
        InetAddress address = parse(parts[0]);
        if (address == null || address.isAnyLocalAddress() || parts.length > 2) {
            return Optional.empty();
        }
        int bits = address.getAddress().length * 8;
        if (parts.length == 1) {
            return Optional.of(address.getHostAddress());
        }
        if (!parts[1].matches("\\d{1,3}")) {
            return Optional.empty();
        }
        int prefix = Integer.parseInt(parts[1]);
        if (prefix > bits || prefix < (bits == 32 ? MIN_PREFIX_IPV4 : MIN_PREFIX_IPV6)) {
            return Optional.empty();
        }
        return Optional.of(network(address, prefix));
    }

    /** @param range {@link #normalizeRange}가 돌려준 표기 */
    public static boolean contains(String range, String ip) {
        InetAddress address = parse(ip);
        if (address == null) {
            return false;
        }
        int slash = range.indexOf('/');
        return range.equals(slash < 0 ? address.getHostAddress()
                : network(address, Integer.parseInt(range.substring(slash + 1))));
    }

    private static String network(InetAddress address, int prefix) {
        byte[] bytes = address.getAddress();
        for (int i = 0; i < bytes.length; i++) {
            int kept = Math.clamp(prefix - i * 8, 0, 8);
            bytes[i] &= (byte) (0xFF << (8 - kept));
        }
        try {
            String start = InetAddress.getByAddress(bytes).getHostAddress();
            return prefix >= bytes.length * 8 ? start : start + "/" + prefix;
        } catch (UnknownHostException e) {
            throw new IllegalStateException(e);
        }
    }

    /** IP 형식이 아니면 null. 형식을 먼저 확인해 도메인 이름 조회(DNS)로 넘어가지 않게 한다. */
    private static InetAddress parse(String ip) {
        if (!IPV4.matcher(ip).matches() && !IPV6.matcher(ip).matches()) {
            return null;
        }
        try {
            return InetAddress.getByName(ip);
        } catch (UnknownHostException e) {
            return null;
        }
    }
}
