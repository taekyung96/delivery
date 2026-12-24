package com.delivery.ipaccess.service;

import com.delivery.ipaccess.vo.IpAccessCreateRequestVo;
import com.delivery.ipaccess.vo.IpAccessResponseVo;

/** 운영자 접속 IP 제한 (ADR 0045). 설정과 목록은 매번 DB에서 읽는다. */
public interface IpAccessService {

    /** 제한이 켜져 있고 목록에 없는 IP면 IP_NOT_ALLOWED. */
    void requireAllowed(String clientIp);

    IpAccessResponseVo get(String clientIp);

    void add(Long adminUserId, IpAccessCreateRequestVo request);

    /** 켜져 있는 동안 clientIp가 든 항목이면 IP_IN_USE. */
    void delete(Long adminUserId, Long allowedIpId, String clientIp);

    /** 켤 때 clientIp가 목록에 없으면 IP_NOT_LISTED. */
    void changeEnabled(Long adminUserId, boolean enabled, String clientIp);
}
