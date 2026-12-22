package com.delivery.code.service.impl;

import com.delivery.code.repository.CodeRepository;
import com.delivery.code.service.CodeService;
import com.delivery.code.vo.CodeResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 표시용 코드 조회 구현.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CodeServiceImpl implements CodeService {

    private final CodeRepository codeRepository;

    @Override
    public List<CodeResponseVo> findCodes(String groupCode) {
        return codeRepository.findByGroupCodeOrderBySortOrderAscCodeAsc(groupCode).stream()
                .map(CodeResponseVo::from)
                .toList();
    }

    @Override
    public boolean isActiveCode(String groupCode, String code) {
        return codeRepository.existsActiveByGroupCodeAndCode(groupCode, code);
    }
}
