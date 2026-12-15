/**
 * PreToolUse(Bash) 훅. git commit 메시지에 AI·도구 서명이 들어가면 차단한다.
 * 대상: Co-Authored-By: Claude, Generated with Claude Code 등
 * 종료 코드 2 = 차단, 0 = 통과
 */
let raw = "";
process.stdin.on("data", (chunk) => (raw += chunk));
process.stdin.on("end", () => {
    let input;
    try {
        input = JSON.parse(raw);
    } catch {
        process.exit(0);
    }

    const command = input?.tool_input?.command ?? "";
    if (!/\bgit\b[\s\S]*\bcommit\b/.test(command)) process.exit(0);

    const patterns = [
        /co-authored-by:\s*claude/i,
        /co-authored-by:[^\n]*anthropic/i,
        /generated with \[?claude/i,
    ];
    if (!patterns.some((p) => p.test(command))) process.exit(0);

    process.stderr.write(
        "차단: 커밋 메시지에 AI·도구 서명(Co-Authored-By: Claude, Generated with Claude Code 등)을 넣지 않습니다. " +
            "변경 내용 요약만 남기고 다시 커밋하세요. (CLAUDE.md 5. Git 커밋 규칙)\n"
    );
    process.exit(2);
});
