import { Node as TiptapNode } from "@tiptap/react";
import { Plugin } from "@tiptap/pm/state";
import type { Node as ProseMirrorNode } from "@tiptap/pm/model";
import type { MailVariable } from "@/types/adminMail";

const NAME = "mailButton";

function findButtons(doc: ProseMirrorNode): ProseMirrorNode[] {
    const found: ProseMirrorNode[] = [];
    doc.descendants((node) => {
        if (node.type.name === NAME) {
            found.push(node);
        }
    });
    return found;
}

/**
 * 메일 본문의 링크 버튼(`<p><a data-mail-button href="{setupUrl}">`). 글자만 고칠 수 있고 지울 수 없다.
 */
export function createMailButton(variables: MailVariable[]) {
    return TiptapNode.create({
        name: NAME,
        group: "block",
        content: "text*",
        marks: "",
        // 앞뒤 문단과 합쳐지거나 나뉘지 않게 한다
        isolating: true,
        defining: true,
        addAttributes() {
            return { href: { default: "", rendered: false } };
        },
        parseHTML() {
            return [
                {
                    tag: "p",
                    // 문단보다 먼저 읽는다
                    priority: 60,
                    contentElement: "a[data-mail-button]",
                    getAttrs: (element) => {
                        const link = element.querySelector(
                            "a[data-mail-button]",
                        );
                        return link
                            ? { href: link.getAttribute("href") }
                            : false;
                    },
                },
            ];
        },
        renderHTML({ node }) {
            return [
                "p",
                { style: "text-align: center" },
                ["a", { "data-mail-button": "", href: node.attrs.href }, 0],
            ];
        },
        addNodeView() {
            return ({ node }) => {
                const dom = document.createElement("div");
                dom.className = "my-6 flex flex-col items-center gap-2";
                const contentDOM = document.createElement("span");
                contentDOM.className =
                    "inline-block min-w-30 rounded-sm bg-primary px-6 py-3 text-center font-bold text-text-on-primary";
                const caption = document.createElement("span");
                caption.contentEditable = "false";
                caption.className = "text-caption text-text-tertiary";
                const target =
                    variables.find((v) => `{${v.key}}` === node.attrs.href)
                        ?.label ?? node.attrs.href;
                caption.textContent = `${target}로 연결 · 지울 수 없어요`;
                dom.append(contentDOM, caption);
                return { dom, contentDOM };
            };
        },
        addKeyboardShortcuts() {
            return {
                Enter: () => this.editor.isActive(NAME),
            };
        },
        addProseMirrorPlugins() {
            return [
                new Plugin({
                    // 붙여넣기·전체 선택 삭제 등으로 버튼이 모두 사라지면 끝에 다시 붙인다
                    appendTransaction(transactions, oldState, newState) {
                        if (!transactions.some((tr) => tr.docChanged)) {
                            return null;
                        }
                        const before = findButtons(oldState.doc);
                        if (
                            before.length === 0 ||
                            findButtons(newState.doc).length > 0
                        ) {
                            return null;
                        }
                        return newState.tr.insert(
                            newState.doc.content.size,
                            before,
                        );
                    },
                }),
            ];
        },
    });
}
