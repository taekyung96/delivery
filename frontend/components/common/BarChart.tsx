"use client";

import { useEffect, useRef, useState } from "react";
import { formatCompactAmount } from "@/lib/utils/formatPrice";

export interface BarChartItem {
    key: string;
    /** 축 글자. subLabel이 있으면 두 줄 (예: "12.16", "수"). */
    label: string;
    subLabel?: string;
    value: number;
    /** 막대에 마우스를 올리면 보이는 설명. */
    title: string;
}

const HEIGHT = 260;
const TOP = 24;
const BOTTOM = 44;
const LEFT = 48;
const RIGHT = 8;
const TICKS = 4;
const MAX_BAR = 24;
const PLOT = HEIGHT - TOP - BOTTOM;
/** 눈금 간격을 1·2·4·5 × 10의 거듭제곱으로 올림한다. */
function niceStep(value: number): number {
    const unit = 10 ** Math.floor(Math.log10(value));
    return [1, 2, 4, 5, 10].map((n) => n * unit).find((n) => n >= value)!;
}

/** 세로 막대그래프(SVG). 값 글자는 최고값과 마지막 막대에, 막대가 10개를 넘으면 최고값에만 붙인다. */
export function BarChart({
    items,
    ariaLabel,
    showLabel,
}: {
    items: BarChartItem[];
    ariaLabel: string;
    /** 겹치지 않게 축 글자를 붙일 막대를 고른다. */
    showLabel: (index: number, width: number) => boolean;
}) {
    const ref = useRef<HTMLDivElement>(null);
    const [width, setWidth] = useState(0);

    useEffect(() => {
        const observer = new ResizeObserver(([entry]) =>
            setWidth(entry.contentRect.width),
        );
        observer.observe(ref.current!);
        return () => observer.disconnect();
    }, []);

    const max = Math.max(0, ...items.map((item) => item.value));
    const step = max > 0 ? niceStep(max / TICKS) : 10_000;
    const slot = Math.max(0, width - LEFT - RIGHT) / items.length;
    const bar = Math.min(MAX_BAR, slot * 0.7);
    const centerOf = (index: number) => LEFT + slot * (index + 0.5);
    const yOf = (value: number) => TOP + PLOT * (1 - value / (step * TICKS));

    const last = items.length - 1;
    const maxIndex = items.findIndex((item) => item.value === max);
    const valueText = (value: number) =>
        width < 500
            ? formatCompactAmount(value)
            : value.toLocaleString("ko-KR");
    // 글자 폭 어림값: 가장자리에서 잘리거나 두 값 글자가 겹치지 않게 한다
    const halfOf = (value: number) => valueText(value).length * 4;
    const labelX = (index: number) =>
        Math.min(centerOf(index), width - halfOf(items[index].value));
    const showLast =
        items.length <= 10 &&
        maxIndex !== last &&
        !(
            Math.abs(labelX(last) - labelX(maxIndex)) <
                halfOf(max) + halfOf(items[last].value) &&
            Math.abs(yOf(items[last].value) - yOf(max)) < 16
        );
    const valueIndexes = showLast ? [maxIndex, last] : [maxIndex];

    return (
        <div ref={ref} className="min-w-0">
            <svg
                width={width}
                height={HEIGHT}
                role="img"
                aria-label={ariaLabel}
                className="block"
            >
                {width > 0 && (
                    <>
                        {Array.from({ length: TICKS + 1 }, (_, tick) => (
                            <g key={tick}>
                                <line
                                    x1={LEFT}
                                    x2={width - RIGHT}
                                    y1={yOf(step * tick)}
                                    y2={yOf(step * tick)}
                                    className={
                                        tick === 0
                                            ? "stroke-border-strong"
                                            : "stroke-border-default"
                                    }
                                />
                                <text
                                    x={LEFT - 8}
                                    y={yOf(step * tick) + 4}
                                    textAnchor="end"
                                    className="fill-text-tertiary text-micro"
                                >
                                    {formatCompactAmount(step * tick)}
                                </text>
                            </g>
                        ))}
                        {items.map((item, index) => {
                            const x = centerOf(index) - bar / 2;
                            const y = yOf(item.value);
                            const r = Math.min(4, bar / 2, yOf(0) - y);
                            return (
                                <g key={item.key}>
                                    {item.value > 0 && (
                                        <path
                                            d={`M${x} ${yOf(0)}V${y + r}q0 ${-r} ${r} ${-r}H${x + bar - r}q${r} 0 ${r} ${r}V${yOf(0)}z`}
                                            className="fill-primary"
                                        >
                                            <title>{item.title}</title>
                                        </path>
                                    )}
                                    {showLabel(index, width) && (
                                        <text
                                            x={centerOf(index)}
                                            textAnchor="middle"
                                            className="fill-text-secondary text-caption"
                                        >
                                            <tspan y={HEIGHT - 24}>
                                                {item.label}
                                            </tspan>
                                            <tspan
                                                x={centerOf(index)}
                                                y={HEIGHT - 6}
                                                className="fill-text-tertiary text-micro"
                                            >
                                                {item.subLabel}
                                            </tspan>
                                        </text>
                                    )}
                                </g>
                            );
                        })}
                        {valueIndexes.map(
                            (index) =>
                                items[index]?.value > 0 && (
                                    <text
                                        key={items[index].key}
                                        x={labelX(index)}
                                        y={yOf(items[index].value) - 8}
                                        textAnchor="middle"
                                        className="fill-text-primary text-caption font-bold"
                                    >
                                        {valueText(items[index].value)}
                                    </text>
                                ),
                        )}
                    </>
                )}
            </svg>
        </div>
    );
}
