import { Badge } from "@/components/common/Badge";
import { PictureFrame } from "@/components/common/PictureFrame";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { MenuItem } from "@/types/menu";

/** 메뉴 1개. 누르면 담기 창을 연다. 품절은 누를 수 없다. */
export function MenuRow({
    menu,
    showSignature,
    onSelect,
}: {
    menu: MenuItem;
    /** 카테고리 안의 대표 메뉴에 "대표" 배지를 붙인다. */
    showSignature: boolean;
    onSelect: () => void;
}) {
    const muted = menu.soldOut ? "text-text-tertiary" : "";
    return (
        <button
            type="button"
            disabled={menu.soldOut}
            onClick={onSelect}
            className="flex w-full items-center gap-4 py-3 text-left lg:rounded-xl lg:border lg:border-border-default lg:p-4"
        >
            <span className="flex min-w-0 flex-1 flex-col gap-1">
                <span className="flex items-center gap-2">
                    <span className={`text-body font-bold ${muted}`}>
                        {menu.menuName}
                    </span>
                    {menu.soldOut ? (
                        <Badge variant="danger" size="small">
                            품절
                        </Badge>
                    ) : (
                        showSignature &&
                        menu.signature && (
                            <Badge variant="primary" size="small">
                                대표
                            </Badge>
                        )
                    )}
                </span>
                {menu.menuDescription && (
                    <span className="text-caption text-text-tertiary">
                        {menu.menuDescription}
                    </span>
                )}
                <span className={`text-body-sm font-bold ${muted}`}>
                    {formatPrice(menu.menuPrice)}
                </span>
            </span>
            <PictureFrame
                src={menu.imageUrl}
                alt=""
                placeholderLabel="메뉴 사진"
                shape="square"
                className="size-20 shrink-0 lg:size-24"
            />
        </button>
    );
}
