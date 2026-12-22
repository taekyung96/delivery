"use client";

import {
    EditorContent,
    Extension,
    useEditor,
    useEditorState,
    type Editor,
} from "@tiptap/react";
import StarterKit from "@tiptap/starter-kit";
import TextAlign from "@tiptap/extension-text-align";
import { useState, type ReactNode } from "react";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { createMailButton } from "@/components/common/mailButton";
import {
    toEditorHtml,
    toStoredHtml,
    useVariableMenu,
    VariableMenu,
} from "@/components/common/mailVariable";
import { TextField } from "@/components/common/TextField";
import type { MailVariable } from "@/types/adminMail";

/** 문단의 작은 글씨 표시(`data-size="small"`). */
const ParagraphSize = Extension.create({
    name: "paragraphSize",
    addGlobalAttributes() {
        return [
            {
                types: ["paragraph"],
                attributes: {
                    size: {
                        default: null,
                        parseHTML: (element) => element.dataset.size ?? null,
                        renderHTML: ({ size }) =>
                            size ? { "data-size": size } : {},
                    },
                },
            },
        ];
    },
});

/** 편집 영역 글 모양. 실제 메일 모양은 서버가 만들고 미리보기에서 확인한다. */
const CONTENT_CLASS =
    "mx-auto min-h-100 max-w-120 px-6 py-7 text-body focus:outline-none [&_a]:text-primary [&_a]:underline [&_h2]:mb-3 [&_h2]:text-title-3 [&_h2]:font-bold [&_ol]:list-decimal [&_ol]:pl-6 [&_p]:min-h-6 [&_p]:mb-2 [&_p[data-size=small]]:text-label [&_p[data-size=small]]:text-text-secondary [&_ul]:list-disc [&_ul]:pl-6";

const ICON = {
    alignLeft: "M4 6h16M4 12h10M4 18h13",
    alignCenter: "M4 6h16M7 12h10M5 18h14",
    list: "M9 6h11M9 12h11M9 18h11M4 6h.01M4 12h.01M4 18h.01",
    link: "M10 14a4 4 0 0 0 6 0l3-3a4 4 0 0 0-6-6l-1 1M14 10a4 4 0 0 0-6 0l-3 3a4 4 0 0 0 6 6l1-1",
    undo: "M9 7L4 12l5 5M4 12h11a5 5 0 0 1 0 10",
    redo: "M15 7l5 5-5 5M20 12H9a5 5 0 0 0 0 10",
};

function Icon({ d }: { d: string }) {
    return (
        <svg
            viewBox="0 0 24 24"
            aria-hidden="true"
            className="size-5"
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
            strokeLinejoin="round"
        >
            <path d={d} />
        </svg>
    );
}

function ToolButton({
    label,
    active,
    disabled,
    onClick,
    children,
}: {
    label: string;
    active?: boolean;
    disabled?: boolean;
    onClick: () => void;
    children: ReactNode;
}) {
    return (
        <button
            type="button"
            aria-label={label}
            title={label}
            aria-pressed={active}
            disabled={disabled}
            onClick={onClick}
            className={`flex size-9 shrink-0 items-center justify-center rounded-sm text-body-sm disabled:text-text-placeholder ${active ? "bg-primary-subtle text-primary" : "text-text-button-secondary hover:bg-bg-muted"}`}
        >
            {children}
        </button>
    );
}

const Divider = () => (
    <span
        aria-hidden="true"
        className="mx-1 h-5 w-px shrink-0 bg-border-default"
    />
);

/** 링크 주소 입력. 주소를 비우고 저장하면 링크를 없앤다. */
function LinkDialog({
    editor,
    onClose,
}: {
    editor: Editor;
    onClose: () => void;
}) {
    const [url, setUrl] = useState<string>(
        () => editor.getAttributes("link").href ?? "",
    );
    const [error, setError] = useState<string>();

    function apply() {
        const href = url.trim();
        if (href && !/^https?:\/\/.+/i.test(href)) {
            setError("http:// 또는 https://로 시작하는 주소를 넣어 주세요");
            return;
        }
        const chain = editor.chain().focus().extendMarkRange("link");
        if (!href) {
            chain.unsetLink().run();
        } else if (editor.state.selection.empty && !editor.isActive("link")) {
            chain
                .insertContent({
                    type: "text",
                    text: href,
                    marks: [{ type: "link", attrs: { href } }],
                })
                .run();
        } else {
            chain.setLink({ href }).run();
        }
        onClose();
    }

    return (
        <Dialog open onClose={onClose} title="링크">
            <TextField
                label="주소"
                placeholder="https://"
                value={url}
                error={error}
                onChange={(event) => setUrl(event.target.value)}
                onKeyDown={(event) => event.key === "Enter" && apply()}
            />
            <div className="flex justify-end gap-2">
                <Button variant="outline" size="medium" onClick={onClose}>
                    취소
                </Button>
                <Button size="medium" onClick={apply}>
                    적용
                </Button>
            </div>
        </Dialog>
    );
}

interface RichTextEditorProps {
    label: string;
    /** 저장 형식 HTML. 처음 한 번만 읽는다. */
    initialHtml: string;
    variables: MailVariable[];
    /** 만들어진 직후와 고칠 때마다 저장 형식 HTML을 알린다. */
    onChange: (html: string) => void;
}

/** 메일 본문 에디터. 치환문자는 조각으로, 링크 버튼은 지울 수 없는 블록으로 다룬다. */
export function RichTextEditor({
    label,
    initialHtml,
    variables,
    onChange,
}: RichTextEditorProps) {
    const control = useVariableMenu(variables);
    const [linkOpen, setLinkOpen] = useState(false);
    const [{ content, mailButton }] = useState(() => ({
        content: toEditorHtml(initialHtml, variables),
        mailButton: createMailButton(variables),
    }));
    const editor = useEditor({
        immediatelyRender: false,
        extensions: [
            StarterKit.configure({
                blockquote: false,
                code: false,
                codeBlock: false,
                heading: { levels: [2] },
                horizontalRule: false,
                strike: false,
                trailingNode: false,
                link: { openOnClick: false, autolink: false },
            }),
            TextAlign.configure({
                types: ["heading", "paragraph"],
                alignments: ["left", "center"],
            }),
            ParagraphSize,
            mailButton,
            control.extension,
        ],
        content,
        editorProps: {
            attributes: {
                role: "textbox",
                "aria-multiline": "true",
                "aria-label": label,
                class: CONTENT_CLASS,
            },
            transformPastedHTML: (html) => toEditorHtml(html, variables),
        },
        onCreate: ({ editor }) => onChange(toStoredHtml(editor.getHTML())),
        onUpdate: ({ editor }) => onChange(toStoredHtml(editor.getHTML())),
    });
    // 커서 위치에 따라 도구의 눌림 표시를 다시 그린다
    const state = useEditorState({
        editor,
        selector: ({ editor }) =>
            editor && {
                block: editor.isActive("heading")
                    ? "heading"
                    : editor.isActive("paragraph", { size: "small" })
                      ? "small"
                      : "body",
                bold: editor.isActive("bold"),
                italic: editor.isActive("italic"),
                underline: editor.isActive("underline"),
                center: editor.isActive({ textAlign: "center" }),
                list: editor.isActive("bulletList"),
                link: editor.isActive("link"),
                inButton: editor.isActive("mailButton"),
                canUndo: editor.can().undo(),
                canRedo: editor.can().redo(),
            },
    });

    function setBlock(block: string) {
        const chain = editor!.chain().focus();
        if (block === "heading") {
            chain.setHeading({ level: 2 }).run();
        } else {
            chain
                .setParagraph()
                .updateAttributes("paragraph", {
                    size: block === "small" ? "small" : null,
                })
                .run();
        }
    }

    return (
        <div className="flex flex-col gap-2">
            <span className="text-label font-medium text-text-secondary">
                {label}
            </span>
            <div className="relative rounded-md border border-border-default">
                {editor && state && (
                    <div
                        role="toolbar"
                        aria-label="글 꾸미기"
                        className="scrollbar-none flex items-center gap-1 overflow-x-auto border-b border-border-default px-2 py-2"
                    >
                        <select
                            aria-label="문단 종류"
                            value={state.block}
                            disabled={state.inButton}
                            onChange={(event) => setBlock(event.target.value)}
                            className="h-9 shrink-0 rounded-sm bg-white px-2 text-label text-text-button-secondary"
                        >
                            <option value="body">본문</option>
                            <option value="heading">제목</option>
                            <option value="small">작은 글씨</option>
                        </select>
                        <Divider />
                        <ToolButton
                            label="굵게"
                            active={state.bold}
                            onClick={() =>
                                editor.chain().focus().toggleBold().run()
                            }
                        >
                            <strong>B</strong>
                        </ToolButton>
                        <ToolButton
                            label="기울임"
                            active={state.italic}
                            onClick={() =>
                                editor.chain().focus().toggleItalic().run()
                            }
                        >
                            <em>I</em>
                        </ToolButton>
                        <ToolButton
                            label="밑줄"
                            active={state.underline}
                            onClick={() =>
                                editor.chain().focus().toggleUnderline().run()
                            }
                        >
                            <span className="underline">U</span>
                        </ToolButton>
                        <Divider />
                        <ToolButton
                            label="왼쪽 정렬"
                            active={!state.center}
                            onClick={() =>
                                editor.chain().focus().unsetTextAlign().run()
                            }
                        >
                            <Icon d={ICON.alignLeft} />
                        </ToolButton>
                        <ToolButton
                            label="가운데 정렬"
                            active={state.center}
                            onClick={() =>
                                editor
                                    .chain()
                                    .focus()
                                    .setTextAlign("center")
                                    .run()
                            }
                        >
                            <Icon d={ICON.alignCenter} />
                        </ToolButton>
                        <ToolButton
                            label="목록"
                            active={state.list}
                            onClick={() =>
                                editor.chain().focus().toggleBulletList().run()
                            }
                        >
                            <Icon d={ICON.list} />
                        </ToolButton>
                        <ToolButton
                            label="링크"
                            active={state.link}
                            disabled={state.inButton}
                            onClick={() => setLinkOpen(true)}
                        >
                            <Icon d={ICON.link} />
                        </ToolButton>
                        <Divider />
                        {/* 모바일은 가로 스크롤 없이 보이도록 맨 앞에 둔다 */}
                        <button
                            type="button"
                            disabled={state.inButton}
                            onClick={() => control.toggle(editor)}
                            className="order-first h-9 shrink-0 whitespace-nowrap rounded-sm bg-primary-subtle px-2 text-label font-medium text-primary md:order-none"
                        >
                            치환문자 넣기
                        </button>
                        <Divider />
                        <ToolButton
                            label="되돌리기"
                            disabled={!state.canUndo}
                            onClick={() => editor.chain().focus().undo().run()}
                        >
                            <Icon d={ICON.undo} />
                        </ToolButton>
                        <ToolButton
                            label="다시 하기"
                            disabled={!state.canRedo}
                            onClick={() => editor.chain().focus().redo().run()}
                        >
                            <Icon d={ICON.redo} />
                        </ToolButton>
                    </div>
                )}
                <VariableMenu control={control} className="top-13" />
                <EditorContent editor={editor} />
            </div>
            {linkOpen && editor && (
                <LinkDialog
                    editor={editor}
                    onClose={() => setLinkOpen(false)}
                />
            )}
        </div>
    );
}
