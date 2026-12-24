/** 결제 완료 컨페티. 한 번 떨어지고 사라진다. 움직임 줄이기 설정이면 보이지 않는다. */
const COLORS = [
    "bg-primary",
    "bg-success",
    "bg-warning-border",
    "bg-danger",
    "bg-primary-muted",
];

export function Confetti() {
    return (
        <div
            aria-hidden="true"
            className="pointer-events-none fixed inset-0 overflow-hidden motion-reduce:hidden"
        >
            {Array.from({ length: 36 }, (_, i) => (
                <span
                    key={i}
                    className={`absolute rounded-sm opacity-0 ${i % 2 ? "h-3 w-2" : "h-2 w-3"} ${COLORS[i % COLORS.length]}`}
                    // 조각마다 위치·각도·시작 시각을 흩는다
                    style={{
                        left: `${(i * 37) % 97}%`,
                        top: `${(i * 23) % 40}%`,
                        rotate: `${(i * 67) % 360}deg`,
                        animation: `confetti-fall 2.4s ease-in ${(i % 7) / 10}s forwards`,
                    }}
                />
            ))}
        </div>
    );
}
