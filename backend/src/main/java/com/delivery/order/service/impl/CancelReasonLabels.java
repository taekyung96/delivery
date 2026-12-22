package com.delivery.order.service.impl;

import com.delivery.code.service.CodeService;
import com.delivery.code.vo.CodeResponseVo;
import com.delivery.order.entity.CanceledBy;
import com.delivery.order.entity.OrderEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 주문의 취소 사유 문구를 코드 그룹에서 찾는다.
 */
@Component
@RequiredArgsConstructor
public class CancelReasonLabels {

    static final String REJECT_REASON_GROUP = "REJECT_REASON";
    private static final String CANCEL_REASON_GROUP = "CANCEL_REASON";

    private final CodeService codeService;

    /** 취소 주체에 맞는 코드 그룹에서 사유 문구를 찾는다. 취소되지 않았으면 null. */
    public String find(OrderEntity order) {
        if (order.getCancelReasonCode() == null) {
            return null;
        }
        String group = order.getCanceledBy() == CanceledBy.OWNER ? REJECT_REASON_GROUP : CANCEL_REASON_GROUP;
        return codeService.findCodes(group).stream()
                .filter(code -> code.code().equals(order.getCancelReasonCode()))
                .map(CodeResponseVo::codeName)
                .findFirst()
                .orElse(null);
    }
}
