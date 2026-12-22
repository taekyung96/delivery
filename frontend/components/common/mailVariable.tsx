"use client";

import { Extension, Node as TiptapNode, type Editor } from "@tiptap/react";
import Suggestion from "@tiptap/suggestion";
import { useEffect, useRef, useState } from "react";
import type { MailVariable } from "@/types/adminMail";

/** 편집 영역 안 치환문자 조각 모양. */
const CHIP_CLASS =
    "inline-block rounded-sm bg-primary-subtle px-2 font-bold text-primary";

/**
 * 저장 형식의 `{key}` 글자를 에디터가 조각으로 읽는 `<span data-mail-var>`로 바꾼다. 버튼 글자 안은 그대로 둔다.
 */
export function toEditorHtml(html: string, variables: MailVariable[]): string {
    const keys = new Set(variables.map((variable) => variable.key));
    const root = new DOMParser().parseFromString(html, "text/html").body;
    const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
    const texts: Text[] = [];
    while (walker.nextNode()) {
        texts.push(walker.currentNode as Text);
    }
    for (const text of texts) {
        if (text.parentElement?.closest("a[data-mail-button]")) {
            continue;
        }
        const parts = text.data.split(/\{([A-Za-z][A-Za-z0-9]*)\}/);
        if (parts.length === 1) {
            continue;
        }
        // split 결과의 홀수 칸이 치환문자 이름이다
        text.replaceWith(
            ...parts.map((part, index) => {
                if (index % 2 === 0) {
                    return part;
                }
                if (!keys.has(part)) {
                    return `{${part}}`;
                }
                const span = document.createElement("span");
                span.dataset.mailVar = part;
                return span;
            }),
        );
    }
    return root.innerHTML;
}

/** 에디터가 낸 HTML의 치환문자 조각을 저장 형식의 `{key}` 글자로 되돌린다. */
export function toStoredHtml(html: string): string {
    return html.replace(
        /<span data-mail-var="([A-Za-z][A-Za-z0-9]*)"><\/span>/g,
        "{$1}",
    );
}

interface MenuState {
    items: MailVariable[];
    index: number;
    pick: (variable: MailVariable) => void;
    /** 버튼으로 열면 목록이 포커스를 갖고, `{` 입력으로 열면 포커스는 편집 영역에 남는다. */
    fromButton: boolean;
}

/** 에디터(React 밖)와 목록이 함께 쓰는 열림 상태. */
function createMenuStore() {
    let state: MenuState | null = null;
    let listener: (next: MenuState | null) => void = () => {};
    const set = (next: MenuState | null) => {
        state = next;
        listener(next);
    };
    return {
        set,
        get: () => state,
        subscribe(next: (value: MenuState | null) => void) {
            listener = next;
        },
        /** 화살표·Enter·Esc를 처리했으면 true. */
        handleKey(key: string): boolean {
            if (!state || state.items.length === 0) {
                return false;
            }
            const count = state.items.length;
            if (key === "ArrowDown" || key === "ArrowUp") {
                const step = key === "ArrowDown" ? 1 : count - 1;
                set({ ...state, index: (state.index + step) % count });
            } else if (key === "Enter") {
                state.pick(state.items[state.index]);
            } else if (key === "Escape") {
                set(null);
            } else {
                return false;
            }
            return true;
        },
    };
}

type MenuStore = ReturnType<typeof createMenuStore>;

/** 통째로 지워지는 치환문자 조각. */
function createVariableNode(variables: MailVariable[], store: MenuStore) {
    return TiptapNode.create({
        name: "mailVariable",
        group: "inline",
        inline: true,
        atom: true,
        // Enter·화살표를 다른 확장보다 먼저 목록이 받는다
        priority: 200,
        addAttributes() {
            return {
                key: {
                    default: "",
                    parseHTML: (element) => element.dataset.mailVar,
                },
            };
        },
        parseHTML() {
            return [{ tag: "span[data-mail-var]" }];
        },
        renderHTML({ node }) {
            return ["span", { "data-mail-var": node.attrs.key }];
        },
        renderText({ node }) {
            return `{${node.attrs.key}}`;
        },
        addNodeView() {
            return ({ node }) => {
                const dom = document.createElement("span");
                dom.className = CHIP_CLASS;
                dom.textContent =
                    variables.find((v) => v.key === node.attrs.key)?.label ??
                    node.attrs.key;
                return { dom };
            };
        },
        addProseMirrorPlugins() {
            return [
                Suggestion<MailVariable, MailVariable>({
                    editor: this.editor,
                    char: "{",
                    allowedPrefixes: null,
                    items: ({ query }) =>
                        variables.filter(
                            (v) =>
                                v.key
                                    .toLowerCase()
                                    .includes(query.toLowerCase()) ||
                                v.label.includes(query),
                        ),
                    command: ({ editor, range, props }) => {
                        editor
                            .chain()
                            .focus()
                            .insertContentAt(range, {
                                type: "mailVariable",
                                attrs: { key: props.key },
                            })
                            .run();
                    },
                    render: () => {
                        const open = (
                            items: MailVariable[],
                            pick: (v: MailVariable) => void,
                        ) =>
                            store.set({
                                items,
                                index: 0,
                                pick,
                                fromButton: false,
                            });
                        return {
                            onStart: (props) =>
                                open(props.items, props.command),
                            onUpdate: (props) =>
                                open(props.items, props.command),
                            onKeyDown: ({ event }) =>
                                store.handleKey(event.key),
                            onExit: () => store.set(null),
                        };
                    },
                }),
            ];
        },
    });
}

/**
 * 에디터 하나의 치환문자 확장과 목록. extension을 useEditor에 넣고, 목록은 `<VariableMenu>`로 그린다.
 * variables는 에디터를 만들 때의 값을 계속 쓴다.
 */
export function useVariableMenu(variables: MailVariable[]) {
    const [{ store, extension }] = useState(() => {
        const created = createMenuStore();
        return {
            store: created,
            extension: createVariableNode(variables, created),
        };
    });
    const [menu, setMenu] = useState<MenuState | null>(null);
    useEffect(() => {
        store.subscribe(setMenu);
        return () => store.subscribe(() => {});
    }, [store]);

    /** "치환문자 넣기" 버튼. 다시 누르면 닫는다. */
    function toggle(editor: Editor) {
        if (store.get()) {
            store.set(null);
            return;
        }
        store.set({
            items: variables,
            index: 0,
            fromButton: true,
            pick: (variable) => {
                store.set(null);
                editor
                    .chain()
                    .focus()
                    .insertContent({
                        type: "mailVariable",
                        attrs: { key: variable.key },
                    })
                    .run();
            },
        });
    }

    return {
        extension,
        menu,
        toggle,
        handleKey: store.handleKey,
        close: () => store.set(null),
    };
}

export type VariableMenuControl = ReturnType<typeof useVariableMenu>;

/** 치환문자 목록. 위치를 잡는 relative 부모 안에 둔다. */
export function VariableMenu({
    control,
    className = "",
}: {
    control: VariableMenuControl;
    className?: string;
}) {
    const { menu, handleKey, close } = control;
    const listRef = useRef<HTMLDivElement>(null);
    const fromButton = menu?.fromButton ?? false;
    useEffect(() => {
        if (fromButton) {
            listRef.current?.focus();
        }
    }, [fromButton]);

    if (!menu || menu.items.length === 0) {
        return null;
    }
    return (
        <div
            ref={listRef}
            role="listbox"
            aria-label="치환문자 넣기"
            aria-activedescendant={`mail-var-${menu.items[menu.index].key}`}
            tabIndex={-1}
            onKeyDown={(event) => {
                if (handleKey(event.key)) {
                    event.preventDefault();
                }
            }}
            onBlur={() => {
                if (menu.fromButton) {
                    close();
                }
            }}
            className={`absolute right-4 z-30 flex w-75 max-w-[calc(100%-32px)] flex-col gap-1 rounded-xl border border-border-default bg-white p-2 shadow-lg ${className}`}
        >
            {menu.items.map((variable, index) => (
                <button
                    key={variable.key}
                    id={`mail-var-${variable.key}`}
                    type="button"
                    role="option"
                    aria-selected={index === menu.index}
                    tabIndex={-1}
                    // 누르는 순간 편집 영역·목록이 포커스를 잃지 않게 한다
                    onMouseDown={(event) => event.preventDefault()}
                    onClick={() => menu.pick(variable)}
                    className={`flex min-h-12 flex-col rounded-sm px-2 py-1 text-left ${index === menu.index ? "bg-bg-muted" : ""}`}
                >
                    <span className="flex items-center gap-2">
                        <strong className="text-label">{variable.label}</strong>
                        <span className="text-caption text-text-tertiary">
                            {`{${variable.key}}`}
                        </span>
                    </span>
                    <span className="text-caption text-text-tertiary">
                        예: {variable.sample}
                    </span>
                </button>
            ))}
        </div>
    );
}

/** 한 줄 입력에서 Enter를 막는다. */
export const BlockEnter = Extension.create({
    name: "blockEnter",
    addKeyboardShortcuts() {
        return { Enter: () => true, "Shift-Enter": () => true };
    },
});
