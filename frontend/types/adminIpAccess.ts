/** 허용 IP 1건. ip는 하나(203.0.113.7) 또는 대역(203.0.113.0/24)이다. mine은 내 IP가 들어 있는지 여부. */
export interface AllowedIp {
    allowedIpId: number;
    ip: string;
    memo: string;
    addedByName: string;
    addedAt: string;
    mine: boolean;
}

/** 접속 IP 관리 화면. 제한을 바꾼 적이 없으면 updatedAt·updatedByName이 null이다. */
export interface IpAccess {
    enabled: boolean;
    updatedAt: string | null;
    updatedByName: string | null;
    myIp: string;
    myIpListed: boolean;
    items: AllowedIp[];
}
