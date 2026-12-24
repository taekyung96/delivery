package com.delivery.code.service.impl;

import com.delivery.audit.entity.AuditAction;
import com.delivery.audit.service.AdminAuditService;
import com.delivery.code.entity.CodeEntity;
import com.delivery.code.entity.CodeGroupEntity;
import com.delivery.code.repository.CodeGroupRepository;
import com.delivery.code.repository.CodeRepository;
import com.delivery.code.service.CodeAdminService;
import com.delivery.code.service.ManagedCodeGroups;
import com.delivery.code.vo.CodeCreateRequestVo;
import com.delivery.code.vo.CodeGroupResponseVo;
import com.delivery.code.vo.CodeResponseVo;
import com.delivery.code.vo.CodeUpdateRequestVo;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 공통 코드 관리 구현. 쓰기는 모두 묶음 행을 잠근 뒤 항목을 읽는다.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class CodeAdminServiceImpl implements CodeAdminService {

    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z][A-Z0-9_]{0,29}$");
    private static final int NAME_MAX_LENGTH = 50;

    private final CodeRepository codeRepository;
    private final CodeGroupRepository codeGroupRepository;
    private final ManagedCodeGroups managedCodeGroups;
    private final AdminAuditService adminAuditService;

    @Override
    @Transactional(readOnly = true)
    public List<CodeGroupResponseVo> findGroups() {
        return managedCodeGroups.all().stream()
                .map(groupCode -> codeGroupRepository.findById(groupCode).orElseThrow())
                .map(group -> new CodeGroupResponseVo(group.getGroupCode(), group.getGroupName(),
                        codeRepository.countByGroupCode(group.getGroupCode())))
                .toList();
    }

    @Override
    public CodeResponseVo createCode(String groupCode, CodeCreateRequestVo request) {
        CodeGroupEntity group = lockGroup(groupCode);
        if (!CODE_PATTERN.matcher(request.code()).matches()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT,
                    "코드 값은 영문 대문자로 시작하고 대문자·숫자·밑줄(_)만 30자까지 쓸 수 있어요");
        }
        String name = validateName(request.codeName());
        List<CodeEntity> codes = findAll(groupCode);
        if (codes.stream().anyMatch(code -> code.getCode().equals(request.code()))) {
            throw new BusinessException(ErrorCode.CODE_DUPLICATED);
        }
        int sortOrder = codes.stream().mapToInt(CodeEntity::getSortOrder).max().orElse(0) + 1;
        CodeEntity created = codeRepository.save(CodeEntity.create(groupCode, request.code(), name, sortOrder));
        record(AuditAction.CODE_CREATE, group, name, "코드 값 " + request.code());
        return CodeResponseVo.from(created);
    }

    @Override
    public CodeResponseVo updateCode(String groupCode, String code, CodeUpdateRequestVo request) {
        CodeGroupEntity group = lockGroup(groupCode);
        List<CodeEntity> codes = findAll(groupCode);
        CodeEntity target = codes.stream()
                .filter(entity -> entity.getCode().equals(code))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        List<String> changes = new ArrayList<>();
        if (request.codeName() != null) {
            String name = validateName(request.codeName());
            if (!name.equals(target.getCodeName())) {
                changes.add("이름: " + target.getCodeName() + " → " + name);
                target.rename(name);
            }
        }
        if (request.use() != null && request.use() != target.isUse()) {
            if (!request.use() && codes.stream().filter(CodeEntity::isUse).count() <= 1) {
                throw new BusinessException(ErrorCode.CODE_LAST_ACTIVE);
            }
            changes.add(request.use() ? "사용 안 함 → 사용" : "사용 → 사용 안 함");
            target.changeUse(request.use());
        }
        if (!changes.isEmpty()) {
            record(AuditAction.CODE_UPDATE, group, target.getCodeName(), String.join(", ", changes));
        }
        return CodeResponseVo.from(target);
    }

    @Override
    public List<CodeResponseVo> reorderCodes(String groupCode, List<String> codes) {
        CodeGroupEntity group = lockGroup(groupCode);
        Map<String, CodeEntity> current = findAll(groupCode).stream()
                .collect(Collectors.toMap(CodeEntity::getCode, Function.identity()));
        if (codes.size() != current.size() || !new HashSet<>(codes).equals(current.keySet())) {
            throw new BusinessException(ErrorCode.CODE_LIST_CHANGED);
        }
        for (int i = 0; i < codes.size(); i++) {
            current.get(codes.get(i)).changeSortOrder(i + 1);
        }
        adminAuditService.record(AuditAction.CODE_UPDATE, group.getGroupName(), "순서 변경");
        return codes.stream().map(current::get).map(CodeResponseVo::from).toList();
    }

    private CodeGroupEntity lockGroup(String groupCode) {
        if (!managedCodeGroups.all().contains(groupCode)) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return codeGroupRepository.findWithLock(groupCode)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private List<CodeEntity> findAll(String groupCode) {
        return codeRepository.findByGroupCodeOrderBySortOrderAscCodeAsc(groupCode);
    }

    private void record(AuditAction action, CodeGroupEntity group, String codeName, String detail) {
        adminAuditService.record(action, group.getGroupName() + " · " + codeName, detail);
    }

    private static String validateName(String rawName) {
        String name = rawName.strip();
        if (name.isEmpty() || name.length() > NAME_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "이름은 1~50자로 입력해 주세요");
        }
        return name;
    }
}
