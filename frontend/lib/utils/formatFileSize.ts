/** 파일 크기를 "340KB", "1.2MB"처럼 보여 준다. */
export function formatFileSize(bytes: number): string {
    const kilobytes = Math.max(1, Math.round(bytes / 1024));
    return kilobytes < 1024
        ? `${kilobytes}KB`
        : `${(bytes / 1024 / 1024).toFixed(1)}MB`;
}
