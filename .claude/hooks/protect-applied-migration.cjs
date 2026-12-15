/**
 * PreToolUse(Edit|Write) 훅. git에 커밋된 Flyway 마이그레이션 파일(V*.sql) 수정을 차단한다.
 * 적용된 마이그레이션을 고치면 체크섬 불일치로 서버 기동이 실패하기 때문.
 * 종료 코드 2 = 차단, 0 = 통과
 */
const { execFileSync } = require("child_process");
const path = require("path");

let raw = "";
process.stdin.on("data", (chunk) => (raw += chunk));
process.stdin.on("end", () => {
    let input;
    try {
        input = JSON.parse(raw);
    } catch {
        process.exit(0);
    }

    const filePath = input?.tool_input?.file_path;
    if (!filePath) process.exit(0);

    // Windows에서는 경로가 역슬래시로 들어오므로 슬래시로 통일한 뒤 비교
    const normalized = filePath.replace(/\\/g, "/");
    if (!/\/db\/migration\/V[^/]*\.sql$/i.test(normalized)) process.exit(0);

    const projectDir = process.env.CLAUDE_PROJECT_DIR || input.cwd || process.cwd();
    const relative = path.relative(projectDir, filePath).replace(/\\/g, "/");

    try {
        // HEAD에 커밋된 파일이면 성공, 새 파일·스테이징만 된 파일이면 예외
        execFileSync("git", ["cat-file", "-e", `HEAD:${relative}`], {
            cwd: projectDir,
            stdio: "ignore",
        });
    } catch {
        process.exit(0);
    }

    process.stderr.write(
        `차단: ${relative} 는 이미 커밋된 마이그레이션입니다. ` +
            "수정하지 말고 다음 번호의 새 V<n>__설명.sql 파일로 변경 내용을 추가하세요.\n"
    );
    process.exit(2);
});
