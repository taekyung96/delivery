/**
 * 아이콘만 있는 버튼·링크 오른쪽에 뜨는 이름표. 부모에 `group relative`를 준다.
 * 마우스를 올리거나 키보드 포커스가 갈 때만 보인다(터치에서는 뜨지 않는다).
 * 화면 낭독기용 이름은 부모가 따로 가진다.
 */
export function RailTooltip({ label }: { label: string }) {
    return (
        <span
            aria-hidden="true"
            className="pointer-events-none invisible absolute top-1/2 left-full z-10 ml-2 -translate-y-1/2 rounded-sm bg-text-primary px-2.5 py-1.5 text-caption font-medium whitespace-nowrap text-white group-hover:visible group-focus-visible:visible"
        >
            {label}
        </span>
    );
}
