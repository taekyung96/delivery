package com.delivery.ipaccess.vo;

import java.time.OffsetDateTime;
import java.util.List;

/** 접속 IP 관리 화면. 제한을 바꾼 적이 없으면 updatedAt·updatedByName이 null이다. */
public record IpAccessResponseVo(boolean enabled, OffsetDateTime updatedAt, String updatedByName, String myIp,
        boolean myIpListed, List<Item> items) {

    /** @param mine 요청한 운영자의 IP가 이 항목에 들어 있는지 */
    public record Item(Long allowedIpId, String ip, String memo, String addedByName, OffsetDateTime addedAt,
            boolean mine) {
    }
}
