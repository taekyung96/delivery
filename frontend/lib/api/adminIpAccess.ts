import { apiFetch } from "@/lib/api/client";
import type { IpAccess } from "@/types/adminIpAccess";

const BASE = "/api/admin/ip-access";

export function fetchIpAccess(): Promise<IpAccess> {
    return apiFetch(BASE);
}

export function addAllowedIp(ip: string, memo: string): Promise<void> {
    return apiFetch(`${BASE}/ips`, {
        method: "POST",
        body: JSON.stringify({ ip, memo }),
    });
}

export function deleteAllowedIp(allowedIpId: number): Promise<void> {
    return apiFetch(`${BASE}/ips/${allowedIpId}`, { method: "DELETE" });
}

export function changeIpRestriction(enabled: boolean): Promise<void> {
    return apiFetch(`${BASE}/enabled`, {
        method: "PUT",
        body: JSON.stringify({ enabled }),
    });
}
