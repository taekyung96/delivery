/** 장바구니 저장·읽기. 브라우저(localStorage)에 가게·메뉴·옵션 ID와 수량만 둔다. */
import type { Cart, CartItem } from "@/types/order";

const STORAGE_KEY = "cart";
const CHANGE_EVENT = "cart-change";
export const QUANTITY_MAX = 99;
/** 서버 검증과 같은 줄 수 상한. */
export const LINE_MAX = 50;

const isId = (value: unknown): value is number =>
    Number.isSafeInteger(value) && (value as number) > 0;

function isItem(value: unknown): value is CartItem {
    const item = value as CartItem;
    return (
        !!item &&
        isId(item.menuId) &&
        Array.isArray(item.menuOptionIds) &&
        item.menuOptionIds.length <= 100 &&
        item.menuOptionIds.every(isId) &&
        isId(item.quantity) &&
        item.quantity <= QUANTITY_MAX
    );
}

/** 저장값을 검사해 읽는다. 모양이 다르면 null. */
export function parseCart(raw: string | null): Cart | null {
    try {
        const cart = JSON.parse(raw ?? "null") as Cart | null;
        return cart &&
            isId(cart.storeId) &&
            Array.isArray(cart.items) &&
            cart.items.length > 0 &&
            cart.items.length <= LINE_MAX &&
            cart.items.every(isItem)
            ? {
                  storeId: cart.storeId,
                  items: cart.items.map(
                      ({ menuId, menuOptionIds, quantity }) => ({
                          menuId,
                          menuOptionIds,
                          quantity,
                      }),
                  ),
              }
            : null;
    } catch {
        return null;
    }
}

export function readRawCart(): string | null {
    try {
        return window.localStorage.getItem(STORAGE_KEY);
    } catch {
        return null;
    }
}

export const readCart = (): Cart | null => parseCart(readRawCart());

/** 줄이 없으면 장바구니를 지운다. 저장소를 쓸 수 없으면 false. */
export function writeCart(cart: Cart | null): boolean {
    try {
        if (cart && cart.items.length > 0) {
            window.localStorage.setItem(STORAGE_KEY, JSON.stringify(cart));
        } else {
            window.localStorage.removeItem(STORAGE_KEY);
        }
    } catch {
        return false;
    }
    window.dispatchEvent(new Event(CHANGE_EVENT));
    return true;
}

/** 이 탭의 변경과 다른 탭의 변경을 함께 듣는다. */
export function subscribeCart(onChange: () => void): () => void {
    window.addEventListener(CHANGE_EVENT, onChange);
    window.addEventListener("storage", onChange);
    return () => {
        window.removeEventListener(CHANGE_EVENT, onChange);
        window.removeEventListener("storage", onChange);
    };
}

/** 메뉴와 옵션 구성이 같으면 같은 줄이다. */
export function lineKey(item: Pick<CartItem, "menuId" | "menuOptionIds">) {
    return `${item.menuId}:${[...item.menuOptionIds].sort((a, b) => a - b).join(",")}`;
}

/**
 * 메뉴를 담는다. 같은 줄이 있으면 수량을 더하고(최대 99), 다른 가게 장바구니는 비우고 담는다.
 * 줄 수 상한을 넘거나 저장할 수 없으면 false.
 */
export function addToCart(storeId: number, item: CartItem): boolean {
    const current = readCart();
    const items = current?.storeId === storeId ? current.items : [];
    const key = lineKey(item);
    const exists = items.some((line) => lineKey(line) === key);
    if (!exists && items.length >= LINE_MAX) {
        return false;
    }
    return writeCart({
        storeId,
        items: exists
            ? items.map((line) =>
                  lineKey(line) === key
                      ? {
                            ...line,
                            quantity: Math.min(
                                line.quantity + item.quantity,
                                QUANTITY_MAX,
                            ),
                        }
                      : line,
              )
            : [...items, item],
    });
}

/** 줄의 수량을 바꾼다. 0이면 줄을 지운다. */
export function setLineQuantity(key: string, quantity: number): void {
    const cart = readCart();
    if (!cart) {
        return;
    }
    writeCart({
        ...cart,
        items: cart.items
            .map((line) =>
                lineKey(line) === key ? { ...line, quantity } : line,
            )
            .filter((line) => line.quantity > 0),
    });
}
