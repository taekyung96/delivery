package com.delivery.store.service;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.store.vo.StoreDetailResponseVo;
import com.delivery.store.vo.StoreSaveRequestVo;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

/**
 * 가게 조회·저장·영업 상태·대표 사진. 사장님 기능은 로그인한 사장님의 owner_user_id로만 가게를 찾는다 — 경로에
 * storeId를 받지 않아 남의 가게를 고칠 수 없다.
 */
public interface StoreService {

    /** 로그인한 사장님의 가게. 아직 만들지 않았으면 빈 값 — 컨트롤러는 data:null로 응답한다 (D1). */
    Optional<StoreDetailResponseVo> findMyStore(Long ownerUserId);

    /** 로그인한 사장님의 가게 ID. 가게가 없으면 STORE_NOT_FOUND. */
    default Long requireMyStoreId(Long ownerUserId) {
        return findMyStore(ownerUserId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STORE_NOT_FOUND))
                .storeId();
    }

    /** 손님에게 보이는 가게 목록. 영업 중인 가게가 먼저다. 삭제했거나 사장님 계정이 정지된 가게는 뺀다. */
    List<StoreDetailResponseVo> findCustomerStores();

    /** 손님에게 보이는 가게 1곳. 없으면 NOT_FOUND. */
    StoreDetailResponseVo requireCustomerStore(Long storeId);

    /** 가게 이름. 지금은 손님에게 보이지 않는 가게도 지난 주문에 표시하려고 찾는다. */
    String findStoreName(Long storeId);

    /** 가게가 없으면 생성하고 있으면 수정한다 (D1). 분류·금액·이름을 검증한다. */
    StoreDetailResponseVo saveMyStore(Long ownerUserId, StoreSaveRequestVo request);

    /** 영업 상태를 즉시 전환한다. 가게가 없으면 STORE_NOT_FOUND. */
    StoreDetailResponseVo changeOpen(Long ownerUserId, boolean open);

    /** 대표 사진을 올려 즉시 교체한다. 가게가 없으면 STORE_NOT_FOUND, 파일 검증은 FileService가 한다. */
    StoreDetailResponseVo changeImage(Long ownerUserId, MultipartFile file);
}
