"use client";

import { useState } from "react";
import { FIELD_CLASS } from "@/components/common/TextField";

/** 목록 검색창. Enter를 누르면 앞뒤 공백을 뺀 검색어를 알린다. */
export function SearchField({
    label,
    placeholder,
    onSearch,
    defaultValue = "",
}: {
    label: string;
    placeholder: string;
    onSearch: (keyword: string) => void;
    /** 처음에 채워 둘 검색어 */
    defaultValue?: string;
}) {
    const [value, setValue] = useState(defaultValue);
    return (
        <input
            aria-label={label}
            placeholder={placeholder}
            value={value}
            onChange={(event) => setValue(event.target.value)}
            onKeyDown={(event) => {
                // 한글 조합 중의 Enter는 글자 확정이라 검색하지 않는다
                if (event.key === "Enter" && !event.nativeEvent.isComposing) {
                    onSearch(value.trim());
                }
            }}
            className={`${FIELD_CLASS} border-border-default w-full md:w-70`}
        />
    );
}
