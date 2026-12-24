package com.delivery.store.service.impl;

import com.delivery.code.service.CodeService;
import com.delivery.code.vo.CodeResponseVo;
import com.delivery.file.service.FileService;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.store.entity.StoreEntity;
import com.delivery.store.repository.StoreRepository;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreDetailResponseVo;
import com.delivery.store.vo.StoreSaveRequestVo;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 가게 조회·저장·영업 상태·대표 사진 구현.
 */
@Service
@RequiredArgsConstructor
public class StoreServiceImpl implements StoreService {

    private static final String STORE_CATEGORY_GROUP = "STORE_CATEGORY";
    /** 대표 사진 저장 하위 폴더(ADR 0008). */
    private static final String IMAGE_PURPOSE = "store";
    private static final int STORE_NAME_MAX_LENGTH = 50;

    private final StoreRepository storeRepository;
    private final CodeService codeService;
    private final FileService fileService;
    private final StoreCreateExecutor storeCreateExecutor;

    @Override
    @Transactional(readOnly = true)
    public Optional<StoreDetailResponseVo> findMyStore(Long ownerUserId) {
        return storeRepository.findByOwnerUserId(ownerUserId).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StoreDetailResponseVo> findCustomerStores() {
        List<StoreEntity> stores = storeRepository.findAllForCustomer();
        Map<Long, Long> activeFileIds = fileService.findActiveFileIds(stores.stream()
                .map(StoreEntity::getImageAttachFileGroupId)
                .filter(Objects::nonNull)
                .toList());
        return stores.stream()
                .map(store -> StoreDetailResponseVo.of(store, store.getImageAttachFileGroupId() == null
                        ? null
                        : activeFileIds.get(store.getImageAttachFileGroupId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public StoreDetailResponseVo requireCustomerStore(Long storeId) {
        return storeRepository.findForCustomer(storeId)
                .map(this::toResponse)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "가게를 찾을 수 없어요"));
    }

    @Override
    @Transactional(readOnly = true)
    public String findStoreName(Long storeId) {
        return storeRepository.findById(storeId)
                .map(StoreEntity::getStoreName)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "가게를 찾을 수 없어요"));
    }

    @Override
    @Transactional
    public StoreDetailResponseVo saveMyStore(Long ownerUserId, StoreSaveRequestVo request) {
        String storeName = validateStoreName(request.storeName());

        StoreEntity store;
        Optional<StoreEntity> existing = storeRepository.findWithLockByOwnerUserId(ownerUserId);
        validateCategories(request.categoryCodes(), existing.map(StoreEntity::getCategoryCodes).orElse(Set.of()));
        if (existing.isPresent()) {
            store = existing.get();
            store.updateInfo(storeName, request.categoryCodes(), request.minOrderAmount(), request.deliveryFee());
        } else {
            try {
                store = storeCreateExecutor.tryCreate(ownerUserId, storeName, request.categoryCodes(),
                        request.minOrderAmount(), request.deliveryFee());
            } catch (DataIntegrityViolationException e) {
                // 동시 저장 경합(D2, owner_user_id UK) — 먼저 생성된 가게를 찾아 수정으로 처리한다.
                // tryCreate는 별도 트랜잭션(REQUIRES_NEW)이라 실패해도 지금 트랜잭션은 영향받지 않는다
                store = storeRepository.findWithLockByOwnerUserId(ownerUserId).orElseThrow(() -> e);
                store.updateInfo(storeName, request.categoryCodes(), request.minOrderAmount(), request.deliveryFee());
            }
        }
        return toResponse(store);
    }

    @Override
    @Transactional
    public StoreDetailResponseVo changeOpen(Long ownerUserId, boolean open) {
        StoreEntity store = requireStore(ownerUserId);
        store.changeOpen(open);
        return toResponse(store);
    }

    @Override
    public StoreDetailResponseVo changeImage(Long ownerUserId, MultipartFile file) {
        // 이미지 검증·리사이즈·저장(FileService)은 느릴 수 있어 DB 트랜잭션 밖에서 한다 — 가게 조회만
        // 짧게 끝내고(각 저장소 호출이 자기 트랜잭션), 그룹 연결이 처음이면 별도로 짧게 저장한다
        StoreEntity store = requireStore(ownerUserId);
        Long groupId = fileService.replaceImage(store.getImageAttachFileGroupId(), IMAGE_PURPOSE, file);
        if (store.getImageAttachFileGroupId() == null) {
            linkImageGroup(store.getStoreId(), groupId);
        }
        Long activeFileId = fileService.findActiveFileId(groupId).orElse(null);
        return StoreDetailResponseVo.of(store, activeFileId);
    }

    private void linkImageGroup(Long storeId, Long groupId) {
        StoreEntity store = storeRepository.findById(storeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STORE_NOT_FOUND));
        store.linkImageGroup(groupId);
        storeRepository.save(store);
    }

    private StoreEntity requireStore(Long ownerUserId) {
        return storeRepository.findByOwnerUserId(ownerUserId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STORE_NOT_FOUND));
    }

    private StoreDetailResponseVo toResponse(StoreEntity store) {
        Long activeFileId = store.getImageAttachFileGroupId() == null
                ? null
                : fileService.findActiveFileId(store.getImageAttachFileGroupId()).orElse(null);
        return StoreDetailResponseVo.of(store, activeFileId);
    }

    /** 앞뒤 공백을 지우고 1~50자인지 확인한다 (D9). */
    private String validateStoreName(String rawName) {
        String trimmed = rawName == null ? "" : rawName.trim();
        if (trimmed.isEmpty() || trimmed.length() > STORE_NAME_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "가게 이름은 1~50자로 입력해 주세요");
        }
        return trimmed;
    }

    /** 고른 분류가 STORE_CATEGORY에 있고, 새로 더한 것은 사용 중인지 확인한다. 이미 가진 분류는 꺼져 있어도 둔다. */
    private void validateCategories(Set<String> categoryCodes, Set<String> currentCodes) {
        Map<String, Boolean> useByCode = codeService.findCodes(STORE_CATEGORY_GROUP).stream()
                .collect(Collectors.toMap(CodeResponseVo::code, CodeResponseVo::use));
        if (!categoryCodes.stream().allMatch(code -> useByCode.containsKey(code)
                && (useByCode.get(code) || currentCodes.contains(code)))) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "가게 분류를 다시 선택해 주세요");
        }
    }
}
