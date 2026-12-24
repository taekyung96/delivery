import Link from "next/link";
import { HistoryBackButton } from "@/components/layout/HistoryBackButton";
import { OPERATOR } from "@/lib/constants/service";

/** 약관 한 항목. 목록 → 표 → 덧붙이는 글 순서로 보인다. */
export interface LegalSection {
    title: string;
    /** 이 항목으로 바로 가는 링크에 쓰는 id */
    id?: string;
    items?: string[];
    table?: [name: string, value: string][];
    note?: string;
}

const DOCUMENTS = [
    { href: "/terms", title: "이용약관" },
    { href: "/privacy", title: "개인정보 처리방침" },
] as const;

const TEXT_CLASS = "text-body-sm text-text-secondary";

/** 이용약관·개인정보 처리방침 본문. 로그인 없이 본다. */
export function LegalDocument({
    href,
    sections,
}: {
    href: (typeof DOCUMENTS)[number]["href"];
    sections: LegalSection[];
}) {
    return (
        <main className="mx-auto flex w-full max-w-192 flex-1 flex-col pb-10">
            <div className="flex h-14 shrink-0 items-center gap-1 px-2 lg:h-auto lg:px-6 lg:pt-10">
                <span className="lg:hidden">
                    <HistoryBackButton />
                </span>
                <h1 className="text-subheading font-bold lg:text-title-1">
                    {
                        DOCUMENTS.find((document) => document.href === href)
                            ?.title
                    }
                </h1>
            </div>
            <div className="flex flex-col gap-8 px-6 pt-2 lg:pt-4">
                <div className="flex flex-col gap-4">
                    <nav
                        aria-label="약관 종류"
                        className="hidden gap-2 lg:flex"
                    >
                        {DOCUMENTS.map((document) => (
                            <Link
                                key={document.href}
                                href={document.href}
                                aria-current={
                                    document.href === href ? "page" : undefined
                                }
                                className={`flex h-11 items-center rounded-full border px-4 text-body-sm ${document.href === href ? "border-text-primary bg-text-primary font-bold text-white" : "border-border-default font-medium text-text-button-secondary"}`}
                            >
                                {document.title}
                            </Link>
                        ))}
                    </nav>
                    <p className="text-caption text-text-tertiary">
                        시행일 {OPERATOR.legalEffectiveDate}
                    </p>
                </div>
                {sections.map(({ title, id, items, table, note }) => (
                    <section
                        key={title}
                        id={id}
                        className="flex flex-col gap-2"
                    >
                        <h2 className="text-subheading font-bold">{title}</h2>
                        {items && <LegalItems items={items} />}
                        {table && (
                            <dl className="divide-y divide-bg-muted rounded-md border border-border-default text-label">
                                {table.map(([name, value]) => (
                                    <div key={name} className="flex gap-3 p-3">
                                        <dt className="w-32 shrink-0 font-bold">
                                            {name}
                                        </dt>
                                        <dd className="min-w-0 text-text-secondary">
                                            {value}
                                        </dd>
                                    </div>
                                ))}
                            </dl>
                        )}
                        {note && <p className={TEXT_CLASS}>{note}</p>}
                    </section>
                ))}
            </div>
        </main>
    );
}

/** 항목이 하나면 문단, 여러 개면 점 목록. */
export function LegalItems({ items }: { items: string[] }) {
    return items.length === 1 ? (
        <p className={TEXT_CLASS}>{items[0]}</p>
    ) : (
        <ul className={`flex list-disc flex-col gap-1 pl-5 ${TEXT_CLASS}`}>
            {items.map((item) => (
                <li key={item}>{item}</li>
            ))}
        </ul>
    );
}
