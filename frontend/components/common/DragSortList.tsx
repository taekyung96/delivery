"use client";

import {
    DndContext,
    DragOverlay,
    KeyboardSensor,
    PointerSensor,
    useDraggable,
    useDroppable,
    useSensor,
    useSensors,
    type ClientRect,
    type CollisionDetection,
    type KeyboardCoordinateGetter,
    type UniqueIdentifier,
} from "@dnd-kit/core";
import { useId, useRef, useState, type ReactNode } from "react";
import { objectParticle } from "@/lib/utils/koreanParticle";
import type { SortGroup } from "@/lib/utils/menuOrder";

/** 놓을 자리. index는 끄는 항목을 뺀 목록 기준이고, y는 화면에서의 세로 위치다. */
interface Slot {
    key: number | null;
    index: number;
    y: number;
}

/** 줄 사이 간격(gap-2)의 절반. */
const HALF_GAP = 4;

const rowId = (id: UniqueIdentifier) => `row-${id}`;
const emptyId = (key: number | null) => `empty-${key}`;

/** 화면에 있는 줄·빈 상자의 위치로 놓을 수 있는 자리를 위에서부터 만든다. */
function slotsOf<T extends UniqueIdentifier>(
    groups: SortGroup<T>[],
    activeId: T,
    rects: Map<UniqueIdentifier, ClientRect>,
): Slot[] {
    const center = (rect: ClientRect) => rect.top + rect.height / 2;
    return groups.flatMap(({ key, ids }) => {
        const activeIndex = ids.indexOf(activeId);
        const others = ids.filter((id) => id !== activeId);
        const slots: Slot[] = [];
        for (let index = 0; index <= others.length; index++) {
            let y: number | undefined;
            const next = rects.get(rowId(others[index]));
            const previous = rects.get(rowId(others[index - 1]));
            const origin = rects.get(rowId(activeId));
            const empty = rects.get(emptyId(key));
            if (index === activeIndex && origin) {
                y = center(origin);
            } else if (next) {
                y = next.top - HALF_GAP;
            } else if (previous) {
                y = previous.bottom + HALF_GAP;
            } else if (empty) {
                y = center(empty);
            }
            if (y !== undefined) {
                slots.push({ key, index, y });
            }
        }
        return slots;
    });
}

function nearestIndex(slots: Slot[], rect: ClientRect): number {
    const y = rect.top + rect.height / 2;
    let best = 0;
    slots.forEach((slot, i) => {
        if (Math.abs(slot.y - y) < Math.abs(slots[best].y - y)) {
            best = i;
        }
    });
    return best;
}

/** 손잡이 점 6개. */
function GripIcon() {
    return (
        <svg
            width="20"
            height="20"
            viewBox="0 0 24 24"
            fill="currentColor"
            aria-hidden="true"
        >
            {[6, 12, 18].map((y) => (
                <g key={y}>
                    <circle cx="9" cy={y} r="1.6" />
                    <circle cx="15" cy={y} r="1.6" />
                </g>
            ))}
        </svg>
    );
}

const HANDLE_CLASS =
    "-ml-2 flex h-11 w-8 shrink-0 cursor-grab touch-none items-center justify-center rounded-sm";

interface DragRowProps {
    id: UniqueIdentifier;
    name: string;
    /** 이 줄 위·아래에 놓을 자리 선을 그린다. */
    line: "above" | "below" | null;
    children: (handle: ReactNode) => ReactNode;
}

/** 끌 수 있는 한 줄. 끄는 동안 원래 자리는 같은 크기의 점선 상자가 된다. */
function DragRow({ id, name, line, children }: DragRowProps) {
    const {
        attributes,
        listeners,
        isDragging,
        setNodeRef,
        setActivatorNodeRef,
    } = useDraggable({
        id,
        attributes: { roleDescription: "순서를 바꿀 수 있는 항목" },
    });
    const { setNodeRef: setRowRef } = useDroppable({ id: rowId(id) });
    const handle = (
        <button
            ref={setActivatorNodeRef}
            type="button"
            {...attributes}
            {...listeners}
            aria-label={`${name} 순서 바꾸기`}
            className={`${HANDLE_CLASS} text-text-placeholder`}
        >
            <GripIcon />
        </button>
    );
    return (
        <li ref={setRowRef} className="relative">
            {/* 끄는 카드가 선을 덮어도 자리가 보이게 양끝 점을 목록 밖으로 낸다 */}
            {line && (
                <span
                    aria-hidden="true"
                    className={`absolute inset-x-0 h-1 rounded-full bg-primary before:absolute before:-top-1 before:-left-3 before:size-3 before:rounded-full before:bg-primary after:absolute after:-top-1 after:-right-3 after:size-3 after:rounded-full after:bg-primary ${line === "above" ? "-top-1.5" : "-bottom-1.5"}`}
                />
            )}
            <div
                ref={setNodeRef}
                className={
                    isDragging
                        ? "rounded-lg border border-dashed border-border-strong bg-bg-subtle"
                        : ""
                }
            >
                <div className={isDragging ? "invisible" : ""}>
                    {children(handle)}
                </div>
            </div>
        </li>
    );
}

/** 메뉴가 없는 묶음의 점선 상자. 여기에도 놓을 수 있다. */
function EmptyBox({
    groupKey,
    over,
    children,
}: {
    groupKey: number | null;
    over: boolean;
    children: ReactNode;
}) {
    const { setNodeRef } = useDroppable({ id: emptyId(groupKey) });
    return (
        <div
            ref={setNodeRef}
            className={`flex min-h-20 items-center justify-center rounded-lg border border-dashed text-label text-text-tertiary ${over ? "border-primary bg-primary-surface" : "border-border-strong"}`}
        >
            {children}
        </div>
    );
}

interface DragSortListProps<T extends UniqueIdentifier> {
    groups: SortGroup<T>[];
    /** 줄 사이를 띄우지 않고 구분선을 긋는다. */
    divided?: boolean;
    /** 스크린리더 안내와 손잡이 이름에 쓰는 항목 이름. */
    nameOf: (id: T) => string;
    /** 한 줄의 모양. 끄는 카드도 이 모양이다. */
    renderRow: (id: T, handle: ReactNode) => ReactNode;
    /** 묶음의 제목 등 바깥 모양. 없으면 목록만 그린다. */
    renderGroup?: (group: SortGroup<T>, list: ReactNode) => ReactNode;
    /** 빈 묶음의 점선 상자에 넣을 문구. */
    emptyText?: string;
    /** 다른 자리에 놓았을 때만 부른다. */
    onMove: (id: T, toKey: number | null, index: number) => void;
    /** 끄는 중인지 알린다(대화상자가 Esc로 닫히지 않게 할 때 쓴다). */
    onDraggingChange?: (dragging: boolean) => void;
}

/**
 * 손잡이를 끌거나 키보드(Space·위·아래·Esc)로 순서를 바꾸는 목록. 끄는 동안 다른 줄은 움직이지 않고
 * 놓을 자리에 파란 선을 보여준다. 묶음이 여러 개면 묶음 사이로도 옮긴다.
 */
export function DragSortList<T extends UniqueIdentifier>({
    groups,
    nameOf,
    renderRow,
    renderGroup,
    emptyText,
    onMove,
    onDraggingChange,
    divided = false,
}: DragSortListProps<T>) {
    const contextId = useId();
    const [activeId, setActiveId] = useState<T | null>(null);
    const [target, setTarget] = useState<Slot | null>(null);
    // 스크린리더 안내는 다시 그려지기 전에 읽으므로 ref로도 들고 있는다
    const targetRef = useRef<Slot | null>(null);

    const coordinateGetter: KeyboardCoordinateGetter = (
        event,
        {
            context: { active, collisionRect, droppableRects },
            currentCoordinates,
        },
    ) => {
        const step =
            event.code === "ArrowDown" ? 1 : event.code === "ArrowUp" ? -1 : 0;
        if (!step || !active || !collisionRect) {
            return undefined;
        }
        event.preventDefault();
        const slots = slotsOf(groups, active.id as T, droppableRects);
        const next = slots[nearestIndex(slots, collisionRect) + step];
        if (!next) {
            return currentCoordinates;
        }
        const centerY = collisionRect.top + collisionRect.height / 2;
        return {
            x: currentCoordinates.x,
            y: currentCoordinates.y + next.y - centerY,
        };
    };

    const collisionDetection: CollisionDetection = ({
        active,
        collisionRect,
        droppableRects,
    }) => {
        const slots = slotsOf(groups, active.id as T, droppableRects);
        const slot = slots[nearestIndex(slots, collisionRect)];
        return slot
            ? [{ id: `${slot.key}:${slot.index}`, data: { slot } }]
            : [];
    };

    const sensors = useSensors(
        useSensor(PointerSensor, { activationConstraint: { distance: 4 } }),
        useSensor(KeyboardSensor, {
            coordinateGetter,
            scrollBehavior: "auto",
        }),
    );

    function place(slot: Slot | null) {
        targetRef.current = slot;
        setTarget(slot);
    }

    function finish() {
        // ref는 남긴다 — 놓은 뒤의 안내가 마지막 자리를 읽는다
        setActiveId(null);
        setTarget(null);
        onDraggingChange?.(false);
    }

    /** 지금 놓을 자리를 "묶음 n번째" 문구로 만든다. */
    function placeText(): string {
        const slot = targetRef.current;
        if (!slot) {
            return "";
        }
        const group = groups.find((g) => g.key === slot.key)?.name;
        return `${group ? `${group} ` : ""}${slot.index + 1}번째`;
    }

    const activeGroup = groups.find(
        (g) => activeId !== null && g.ids.includes(activeId),
    );
    const activeIndex = activeGroup?.ids.indexOf(activeId as T);
    // 원래 자리에 놓는 경우에는 선을 그리지 않는다
    const moved =
        target !== null &&
        (target.key !== activeGroup?.key || target.index !== activeIndex);

    return (
        <DndContext
            id={contextId}
            sensors={sensors}
            collisionDetection={collisionDetection}
            onDragStart={({ active }) => {
                targetRef.current = null;
                setActiveId(active.id as T);
                onDraggingChange?.(true);
            }}
            onDragMove={({ collisions }) =>
                place((collisions?.[0]?.data?.slot as Slot) ?? null)
            }
            onDragEnd={({ active }) => {
                const slot = targetRef.current;
                if (slot && moved) {
                    onMove(active.id as T, slot.key, slot.index);
                }
                finish();
            }}
            onDragCancel={finish}
            accessibility={{
                screenReaderInstructions: {
                    draggable:
                        "순서를 바꾸려면 스페이스로 잡고, 위·아래 화살표로 옮긴 다음 스페이스로 놓으세요. Esc를 누르면 취소해요.",
                },
                announcements: {
                    onDragStart: ({ active }) => {
                        const name = nameOf(active.id as T);
                        return `${name}${objectParticle(name)} 잡았어요.`;
                    },
                    onDragMove: () => placeText(),
                    onDragOver: () => placeText(),
                    onDragEnd: ({ active }) =>
                        `${nameOf(active.id as T)}, ${placeText() || "원래 자리"}에 놓았어요.`,
                    onDragCancel: ({ active }) =>
                        `옮기기를 취소했어요. ${nameOf(active.id as T)}, 원래 자리로 돌아갔어요.`,
                },
            }}
        >
            {groups.map((group) => {
                const others = group.ids.filter((id) => id !== activeId);
                const here = moved && target.key === group.key;
                const list =
                    group.ids.length === 0 ? (
                        <EmptyBox groupKey={group.key} over={here}>
                            {emptyText}
                        </EmptyBox>
                    ) : (
                        <ul
                            className={`flex flex-col ${divided ? "divide-y divide-bg-muted" : "gap-2"}`}
                        >
                            {group.ids.map((id) => {
                                const index = others.indexOf(id);
                                const line =
                                    !here || index < 0
                                        ? null
                                        : target.index === index
                                          ? "above"
                                          : target.index === others.length &&
                                              index === others.length - 1
                                            ? "below"
                                            : null;
                                return (
                                    <DragRow
                                        key={id}
                                        id={id}
                                        name={nameOf(id)}
                                        line={line}
                                    >
                                        {(handle) => renderRow(id, handle)}
                                    </DragRow>
                                );
                            })}
                        </ul>
                    );
                return (
                    <div key={String(group.key)}>
                        {renderGroup ? renderGroup(group, list) : list}
                    </div>
                );
            })}
            <DragOverlay dropAnimation={null}>
                {activeId !== null && (
                    <div className="rounded-lg bg-white opacity-80 shadow-lg motion-safe:-rotate-1">
                        {renderRow(
                            activeId,
                            <span
                                className={`${HANDLE_CLASS} bg-primary-subtle text-primary`}
                            >
                                <GripIcon />
                            </span>,
                        )}
                    </div>
                )}
            </DragOverlay>
        </DndContext>
    );
}
