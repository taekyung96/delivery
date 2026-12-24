package com.delivery.ipaccess.vo;

import java.time.OffsetDateTime;

/** 허용 IP 목록 조회 결과. */
public record IpAccessRowVo(Long allowedIpId, String ip, String memo, String addedByName, OffsetDateTime addedAt) {
}
