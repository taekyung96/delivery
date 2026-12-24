"use client";

import { useEffect, useRef, useState } from "react";
import { Dialog } from "@/components/common/Dialog";
import { LoadError } from "@/components/common/LoadError";
import { embedPostcode } from "@/lib/utils/kakaoPostcode";

/** 카카오 우편번호 서비스로 주소를 고르는 창. 열 때마다 새로 마운트한다. */
export function AddressSearchDialog({
    onClose,
    onSelect,
}: {
    onClose: () => void;
    onSelect: (address: string) => void;
}) {
    const containerRef = useRef<HTMLDivElement>(null);
    const onSelectRef = useRef(onSelect);
    const [failed, setFailed] = useState(false);

    useEffect(() => {
        onSelectRef.current = onSelect;
    }, [onSelect]);

    useEffect(() => {
        let active = true;
        if (!failed && containerRef.current) {
            embedPostcode(
                containerRef.current,
                (address) => onSelectRef.current(address),
                () => active,
            ).catch(() => {
                if (active) {
                    setFailed(true);
                }
            });
        }
        return () => {
            active = false;
        };
    }, [failed]);

    return (
        <Dialog open onClose={onClose} title="주소 검색" mobileScreen={{}}>
            {failed ? (
                <LoadError onRetry={() => setFailed(false)} />
            ) : (
                <div
                    ref={containerRef}
                    className="min-h-0 flex-1 md:h-120 md:flex-none"
                />
            )}
        </Dialog>
    );
}
