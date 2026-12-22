"use client";

import { EditorContent, Node as TiptapNode, useEditor } from "@tiptap/react";
import StarterKit from "@tiptap/starter-kit";
import { useState } from "react";
import {
    BlockEnter,
    toEditorHtml,
    useVariableMenu,
    VariableMenu,
} from "@/components/common/mailVariable";
import type { MailVariable } from "@/types/adminMail";

/** 문단 하나만 허용하는 문서. */
const SingleLineDocument = TiptapNode.create({
    name: "doc",
    topNode: true,
    content: "paragraph",
});

interface VariableLineEditorProps {
    label: string;
    initialText: string;
    variables: MailVariable[];
    /** 만들어진 직후와 고칠 때마다 `{key}` 글자가 든 한 줄을 알린다. */
    onChange: (text: string) => void;
}

/** 치환문자 조각을 넣을 수 있는 한 줄 입력(메일 제목). */
export function VariableLineEditor({
    label,
    initialText,
    variables,
    onChange,
}: VariableLineEditorProps) {
    const control = useVariableMenu(variables);
    const [content] = useState(() => {
        const paragraph = document.createElement("p");
        paragraph.textContent = initialText;
        return toEditorHtml(paragraph.outerHTML, variables);
    });
    const editor = useEditor({
        immediatelyRender: false,
        extensions: [
            SingleLineDocument,
            StarterKit.configure({
                document: false,
                blockquote: false,
                bold: false,
                bulletList: false,
                code: false,
                codeBlock: false,
                dropcursor: false,
                gapcursor: false,
                hardBreak: false,
                heading: false,
                horizontalRule: false,
                italic: false,
                link: false,
                listItem: false,
                listKeymap: false,
                orderedList: false,
                strike: false,
                trailingNode: false,
                underline: false,
            }),
            control.extension,
            BlockEnter,
        ],
        content,
        editorProps: {
            attributes: {
                role: "textbox",
                "aria-label": label,
                class: "min-h-12 rounded-md border border-border-default px-4 py-3 text-body-sm focus:border-primary focus:outline-none",
            },
            // 여러 줄을 붙여넣으면 한 줄로 합친다
            handlePaste(view, event) {
                const text = event.clipboardData?.getData("text/plain") ?? "";
                view.dispatch(
                    view.state.tr.insertText(
                        text.replace(/\s*[\r\n]+\s*/g, " "),
                    ),
                );
                return true;
            },
        },
        onCreate: ({ editor }) => onChange(editor.getText()),
        onUpdate: ({ editor }) => onChange(editor.getText()),
    });

    return (
        <div className="flex flex-col gap-2">
            <div className="flex items-center justify-between gap-2">
                <span className="text-label font-medium text-text-secondary">
                    {label}
                </span>
                <button
                    type="button"
                    disabled={!editor}
                    onClick={() => editor && control.toggle(editor)}
                    className="h-9 shrink-0 rounded-sm px-2 text-label font-medium text-text-button-secondary hover:bg-bg-muted"
                >
                    치환문자 넣기
                </button>
            </div>
            <div className="relative">
                <EditorContent editor={editor} />
                <VariableMenu control={control} className="top-full mt-1" />
            </div>
        </div>
    );
}
