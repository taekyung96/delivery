package com.delivery.store.service.impl;

import com.delivery.file.service.FileService;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.response.PageResponseVo;
import com.delivery.global.util.SqlUtils;
import com.delivery.store.entity.StoreEntity;
import com.delivery.store.mapper.StoreMapper;
import com.delivery.store.repository.StoreRepository;
import com.delivery.store.service.StoreAdminService;
import com.delivery.store.vo.StoreAdminCountsVo;
import com.delivery.store.vo.StoreAdminInfoVo;
import com.delivery.store.vo.StoreAdminListItemResponseVo;
import com.delivery.store.vo.StoreAdminListRowVo;
import com.delivery.store.vo.StoreDetailResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 운영자 가게 조회 구현.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StoreAdminServiceImpl implements StoreAdminService {

    private final StoreMapper storeMapper;
    private final StoreRepository storeRepository;
    private final FileService fileService;

    @Override
    public PageResponseVo<StoreAdminListItemResponseVo, StoreAdminCountsVo> listStores(String status, String q,
            int page) {
        String filter = status == null || status.isBlank() ? null : status;
        String nameLike = q == null || q.isBlank() ? null : SqlUtils.containsPattern(q.trim());
        StoreAdminCountsVo counts = storeMapper.countStores(nameLike);
        long totalCount = filter == null ? counts.all() : switch (filter) {
            case "OPEN" -> counts.open();
            case "CLOSED" -> counts.closed();
            default -> throw new BusinessException(ErrorCode.INVALID_INPUT, "상태 값이 올바르지 않아요");
        };
        int safePage = Math.max(page, 0);
        List<StoreAdminListItemResponseVo> items = storeMapper
                .findStores(filter, nameLike, (long) safePage * PageResponseVo.PAGE_SIZE, PageResponseVo.PAGE_SIZE)
                .stream()
                .map(StoreAdminServiceImpl::toItem)
                .toList();
        return PageResponseVo.of(items, safePage, totalCount, counts);
    }

    @Override
    public StoreAdminInfoVo getStore(Long storeId) {
        StoreEntity store = storeRepository.findById(storeId)
                .filter(StoreEntity::isUse)
                .orElseThrow(() -> new BusinessException(ErrorCode.STORE_NOT_FOUND));
        Long activeFileId = store.getImageAttachFileGroupId() == null
                ? null
                : fileService.findActiveFileId(store.getImageAttachFileGroupId()).orElse(null);
        return new StoreAdminInfoVo(StoreDetailResponseVo.of(store, activeFileId), store.getOwnerUserId(),
                store.getCreatedAt());
    }

    private static StoreAdminListItemResponseVo toItem(StoreAdminListRowVo row) {
        List<String> categoryCodes = row.categoryCodes() == null ? List.of() : List.of(row.categoryCodes().split(","));
        return new StoreAdminListItemResponseVo(row.storeId(), row.storeName(), categoryCodes, row.ownerUserId(),
                row.ownerName(), row.open(), row.menuCount(), row.createdAt());
    }
}
