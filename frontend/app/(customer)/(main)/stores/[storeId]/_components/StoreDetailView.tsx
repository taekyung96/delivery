"use client";

import Link from "next/link";
import { useCallback, useState } from "react";
import { LoadError } from "@/components/common/LoadError";
import { PageLoading } from "@/components/common/PageLoading";
import { PictureFrame } from "@/components/common/PictureFrame";
import { StoreRating } from "@/components/common/StoreRating";
import { StoreOpenStatus } from "@/components/common/StoreOpenStatus";
import { useToast } from "@/components/common/Toast";
import { BottomBar } from "@/components/layout/BottomBar";
import {
    BackIcon,
    CartIcon,
    NextIcon,
} from "@/components/layout/CustomerIcons";
import { PageSlide } from "@/components/layout/PageSlide";
import { useCart } from "@/hooks/useCart";
import { useCartQuote } from "@/hooks/useCartQuote";
import { useLoad } from "@/hooks/useLoad";
import { fetchStore, fetchStoreMenus } from "@/lib/api/customerStore";
import { addToCart } from "@/lib/utils/cart";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { MenuItem } from "@/types/menu";
import type { CartItem } from "@/types/order";
import { CartPanel } from "./CartPanel";
import { MenuAddDialog } from "./MenuAddDialog";
import { MenuBoardView } from "./MenuBoardView";
import { ReplaceCartDialog } from "./ReplaceCartDialog";

const BACK = { href: "/", transitionTypes: ["nav-back"] };

/** 가게 정보 + 메뉴판 + 장바구니. */
export function StoreDetailView({ storeId }: { storeId: number }) {
    const { data, error, notFound, reload } = useLoad(
        `store:${storeId}`,
        () => Promise.all([fetchStore(storeId), fetchStoreMenus(storeId)]),
        "가게를 불러오지 못했어요",
    );
    const { cart, count } = useCart();
    const quoteState = useCartQuote(cart);
    const { showToast } = useToast();
    const [selected, setSelected] = useState<MenuItem | null>(null);
    const [replacing, setReplacing] = useState<CartItem | null>(null);
    const [stuck, setStuck] = useState(false);

    // 가게 정보가 화면 위로 지나가면 고정 머리 줄을 보여 준다
    const watchInfo = useCallback((node: HTMLElement | null) => {
        if (!node) {
            return;
        }
        const observer = new IntersectionObserver(([entry]) =>
            setStuck(!entry.isIntersecting && entry.boundingClientRect.top < 0),
        );
        observer.observe(node);
        return () => observer.disconnect();
    }, []);

    function add(item: CartItem) {
        if (!addToCart(storeId, item)) {
            showToast({ variant: "error", message: "더 담지 못했어요" });
        }
    }

    function handleAdd(item: CartItem) {
        setSelected(null);
        if (cart && cart.storeId !== storeId) {
            setReplacing(item);
        } else {
            add(item);
        }
    }

    if (error) {
        return (
            <LoadError
                onRetry={reload}
                notFound={
                    notFound && {
                        title: "가게를 찾을 수 없어요",
                        description: "주소가 잘못됐거나 없어진 가게예요",
                        href: "/",
                        linkLabel: "다른 가게 둘러보기",
                    }
                }
            />
        );
    }
    if (!data) {
        return <PageLoading message="가게를 불러오는 중이에요" />;
    }
    const [store, board] = data;

    return (
        <PageSlide>
            {stuck && (
                <header className="fixed inset-x-0 top-0 z-20 flex h-14 items-center gap-1 border-b border-border-default bg-white px-2 lg:hidden">
                    <Link
                        {...BACK}
                        aria-label="뒤로"
                        className="flex size-11 items-center justify-center"
                    >
                        <BackIcon />
                    </Link>
                    <div className="flex min-w-0 flex-1 flex-col">
                        <span className="truncate text-subheading font-bold">
                            {store.storeName}
                        </span>
                        <span
                            className={`text-micro font-medium ${store.open ? "text-primary" : "text-text-secondary"}`}
                        >
                            {store.open ? "영업 중" : "준비 중"} · 최소주문{" "}
                            {formatPrice(store.minOrderAmount)}
                        </span>
                    </div>
                    <Link
                        href="/cart"
                        aria-label="장바구니"
                        className="flex size-11 items-center justify-center"
                    >
                        <CartIcon />
                    </Link>
                </header>
            )}
            <main className="mx-auto flex w-full max-w-300 flex-1 flex-col lg:gap-8 lg:px-6 lg:pt-8 lg:pb-16">
                <div className="relative">
                    <PictureFrame
                        src={store.imageUrl}
                        alt={`${store.storeName} 대표 사진`}
                        placeholderLabel="가게 대표 사진"
                        className="h-45 rounded-none! lg:h-60 lg:rounded-2xl!"
                    />
                    <Link
                        {...BACK}
                        aria-label="뒤로"
                        className="absolute top-2 left-2 flex size-11 items-center justify-center rounded-full bg-white lg:hidden"
                    >
                        <BackIcon />
                    </Link>
                </div>
                <div className="flex flex-col lg:flex-row lg:gap-8">
                    <div className="min-w-0 flex-1 lg:flex lg:flex-col lg:gap-6">
                        <div
                            ref={watchInfo}
                            className="flex flex-col gap-1 border-b-8 border-bg-muted px-6 py-5 lg:border-0 lg:p-0"
                        >
                            <h1 className="text-title-2 font-bold lg:text-title-1">
                                {store.storeName}
                            </h1>
                            {store.reviewCount > 0 && (
                                <Link
                                    href={`/stores/${storeId}/reviews`}
                                    className="flex min-h-11 items-center gap-1 self-start text-text-placeholder"
                                >
                                    <StoreRating store={store} />
                                    <NextIcon />
                                </Link>
                            )}
                            <span className="text-label text-text-secondary">
                                최소주문 {formatPrice(store.minOrderAmount)} ·
                                배달팁 {formatPrice(store.deliveryFee)}
                            </span>
                            <span className="text-caption">
                                <StoreOpenStatus open={store.open} />
                            </span>
                        </div>
                        <MenuBoardView
                            board={board}
                            stuck={stuck}
                            onSelect={setSelected}
                        />
                    </div>
                    <CartPanel cart={cart} quoteState={quoteState} />
                </div>
            </main>
            {cart && (
                <BottomBar className="lg:hidden">
                    <Link
                        href="/cart"
                        className="flex h-14 items-center gap-3 rounded-lg bg-primary px-5 text-subheading font-bold text-text-on-primary"
                    >
                        <span className="flex h-6 min-w-6 items-center justify-center rounded-full bg-white text-label text-primary">
                            {count}
                        </span>
                        <span className="flex-1">장바구니 보기</span>
                        <span>
                            {quoteState.lastQuote &&
                                formatPrice(quoteState.lastQuote.menuAmount)}
                        </span>
                    </Link>
                </BottomBar>
            )}
            {selected && (
                <MenuAddDialog
                    key={selected.menuId}
                    storeId={storeId}
                    menu={selected}
                    onClose={() => setSelected(null)}
                    onAdd={handleAdd}
                />
            )}
            {replacing && cart && (
                <ReplaceCartDialog
                    storeId={cart.storeId}
                    count={count}
                    onClose={() => setReplacing(null)}
                    onConfirm={() => {
                        add(replacing);
                        setReplacing(null);
                    }}
                />
            )}
        </PageSlide>
    );
}
