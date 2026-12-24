import { apiFetch } from "@/lib/api/client";
import { queryString } from "@/lib/api/queryString";
import type { SalesHome, SalesReport, Settlements } from "@/types/sales";

export function fetchSalesHome(): Promise<SalesHome> {
    return apiFetch<SalesHome>("/api/owner/sales/home");
}

/** from~to(양 끝 포함, 31일까지) 매출. 둘 다 생략하면 최근 7일. */
export function fetchSalesReport(
    from?: string,
    to?: string,
): Promise<SalesReport> {
    return apiFetch<SalesReport>(
        `/api/owner/sales?${queryString({ from, to })}`,
    );
}

/** fetchSalesReport와 같은 조건의 엑셀 경로. */
export const salesFilePath = (from: string, to: string) =>
    `/api/owner/sales/file?${queryString({ from, to })}`;

export const SETTLEMENTS_FILE_PATH = "/api/owner/settlements/file";

export function fetchSettlements(): Promise<Settlements> {
    return apiFetch<Settlements>("/api/owner/settlements");
}
