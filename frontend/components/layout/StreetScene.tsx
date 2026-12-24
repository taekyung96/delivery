import type { ReactNode } from "react";

/** 그림의 바닥 높이. */
const GROUND = 112;
const LIGHT = "fill-primary-subtle";
const DARK = "fill-primary-muted";

/** 창문이 있는 건물. */
function Building({
    x,
    width,
    height,
    dark = false,
}: {
    x: number;
    width: number;
    height: number;
    dark?: boolean;
}) {
    const top = GROUND - height;
    const columns = Math.floor((width - 12) / 18);
    const rows = Math.floor((height - 20) / 20);
    return (
        <>
            <rect
                x={x}
                y={top}
                width={width}
                height={height}
                rx="4"
                className={dark ? DARK : LIGHT}
            />
            {Array.from({ length: columns * rows }, (_, i) => (
                <rect
                    key={i}
                    x={x + 12 + (i % columns) * 18}
                    y={top + 12 + Math.floor(i / columns) * 20}
                    width="9"
                    height="10"
                    rx="2"
                    className={dark ? LIGHT : DARK}
                />
            ))}
        </>
    );
}

/** 줄무늬 차양이 있는 가게. */
function Shop({ x, width }: { x: number; width: number }) {
    const stripe = (width + 8) / 6;
    return (
        <>
            <rect
                x={x}
                y="58"
                width={width}
                height="54"
                rx="3"
                strokeWidth="2"
                className="fill-white stroke-primary-muted"
            />
            {[0, 1, 2, 3, 4, 5].map((i) => (
                <path
                    key={i}
                    d={`M${x - 4 + i * stripe} 56h${stripe}v11a${stripe / 2} ${stripe / 2} 0 0 1-${stripe} 0z`}
                    className={i % 2 ? DARK : "fill-primary"}
                />
            ))}
            <rect
                x={x + 10}
                y="84"
                width={width * 0.42}
                height="20"
                rx="2"
                className={LIGHT}
            />
            <rect
                x={x + width - 30}
                y="82"
                width="20"
                height="30"
                rx="2"
                className={DARK}
            />
        </>
    );
}

function Tree({ x, height }: { x: number; height: number }) {
    return (
        <>
            <rect
                x={x - 1.5}
                y={GROUND - height * 0.6}
                width="3"
                height={height * 0.6}
                className="fill-primary-line"
            />
            <circle
                cx={x}
                cy={GROUND - height}
                r={height * 0.42}
                className={DARK}
            />
        </>
    );
}

/** 배달 상자를 실은 오토바이. */
function Scooter({ x }: { x: number }) {
    return (
        <g
            transform={`translate(${x} 58)`}
            fill="none"
            strokeLinecap="round"
            strokeLinejoin="round"
        >
            <path
                d="M-34 18h20M-44 30h28M-30 42h16"
                strokeWidth="3"
                className="stroke-primary-line"
            />
            <rect
                x="-4"
                y="4"
                width="28"
                height="24"
                rx="4"
                className="fill-primary"
            />
            <path
                d="M-4 12h28M10 4v8"
                strokeWidth="2"
                strokeLinecap="butt"
                className="stroke-white"
            />
            <path
                d="M0 30h30l8 10h12l-6-24h8"
                strokeWidth="5"
                className="stroke-text-primary"
            />
            <path
                d="M30 28l2-16c.5-4 7-4 7.5 0l1 8 8 2"
                strokeWidth="6"
                className="stroke-text-secondary"
            />
            <circle cx="36" cy="0" r="8" className="fill-primary" />
            <path d="M37 0h8" strokeWidth="3" className="stroke-white" />
            {[6, 52].map((cx) => (
                <circle
                    key={cx}
                    cx={cx}
                    cy="46"
                    r="8"
                    strokeWidth="4"
                    className="fill-white stroke-text-primary"
                />
            ))}
        </g>
    );
}

function Scene({
    width,
    className,
    children,
}: {
    width: number;
    className: string;
    children: ReactNode;
}) {
    return (
        <svg
            viewBox={`0 0 ${width} 114`}
            aria-hidden="true"
            className={`w-full ${className}`}
        >
            {children}
            <path
                d={`M0 113h${width}`}
                strokeWidth="2"
                className="stroke-primary-muted"
            />
        </svg>
    );
}

/** 푸터 위의 동네 거리 그림. 768px 미만은 폭에 맞춘 짧은 그림을 쓴다. */
export function StreetScene() {
    return (
        <>
            <Scene width={342} className="md:hidden">
                <Building x={0} width={48} height={72} />
                <Shop x={58} width={84} />
                <Tree x={158} height={30} />
                <Scooter x={222} />
                <Building x={294} width={48} height={88} dark />
            </Scene>
            <Scene width={1200} className="hidden md:block">
                <Building x={20} width={66} height={78} />
                <Building x={92} width={48} height={56} dark />
                <Tree x={158} height={34} />
                <Shop x={182} width={110} />
                <Tree x={312} height={28} />
                <Building x={336} width={84} height={94} />
                <Building x={426} width={54} height={64} dark />
                <Tree x={500} height={38} />
                <Scooter x={600} />
                <Tree x={712} height={30} />
                <Shop x={740} width={120} />
                <Building x={878} width={60} height={72} dark />
                <Building x={944} width={78} height={100} />
                <Tree x={1042} height={36} />
                <Shop x={1068} width={104} />
            </Scene>
        </>
    );
}
